package ec.mdd.reporting.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.eventos.ProcesoConError;
import ec.mdd.plataforma.eventos.ProcesoSinRespuesta;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.dominio.Dedicacion;
import ec.mdd.reporting.dominio.DocentesDeLaVersion;
import ec.mdd.reporting.dominio.EstadoDelAcuse;
import ec.mdd.reporting.dominio.HorasPorComponente;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.SeguimientoDeAcuses;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.entrada.ConsultarAcuses;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * El seguimiento de los acuses cumple su contrato (F21-H02, RF-51, D-123): solo con ACUSES:LECTURA,
 * con el resumen de toda la versión y sin dejar entrada en la bitácora.
 */
@WebMvcTest(AcusesControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({AcusesContratoTest.Dobles.class, ErroresReporting.class, ErroresEntreProcesos.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class AcusesContratoTest {

    private static final String LECTURA = "ACUSES:LECTURA";
    private static final String HASH = "a".repeat(64);
    private static final Publicacion VERSION_2 =
            new Publicacion(
                    "2026-I", 2, HASH, Instant.parse("2026-11-18T15:00:00Z"), "secretaria", false);
    private static final List<String> PEDIDOS = new ArrayList<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("reporting");

    @Autowired private MockMvc mvc;

    @BeforeEach
    void limpiar() {
        PEDIDOS.clear();
    }

    private static String acuses(String periodo) {
        return "/api/reporting/periodos/" + periodo + "/acuses";
    }

    @Test
    void conAcusesLectura_cuandoPideLosPeriodosYElSeguimiento_entonces200SinCache()
            throws Exception {
        MvcResult periodos = pedir("/api/reporting/acuses/publicaciones", "datos.demo", LECTURA);
        MvcResult seguimiento = pedir(acuses("2026-I"), "vicerrectorado.demo", LECTURA);

        assertThat(periodos.getResponse().getStatus()).isEqualTo(200);
        assertThat(periodos.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(seguimiento.getResponse().getStatus()).isEqualTo(200);
        assertThat(seguimiento.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(seguimiento.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains(
                        "\"resumen\":{\"acusados\":1,\"pendientes\":1,\"total\":2}",
                        "\"identificacion\":\"0109990341\"",
                        "\"anterior\":{\"version\":1");
        assertThat(PEDIDOS).containsExactly("periodos", "seguimiento/2026-I");
        contrato.validar(periodos);
        contrato.validar(seguimiento);
    }

    @Test
    void dadosLosErrores_cuandoPideElSeguimiento_entoncesSuCodigoDelCatalogo() throws Exception {
        MvcResult sinPublicacion = pedir(acuses("2026-II"), "vicerrectorado.demo", LECTURA);
        MvcResult caido = pedir(acuses("2026-Y"), "vicerrectorado.demo", LECTURA);
        MvcResult lento = pedir(acuses("2026-Z"), "vicerrectorado.demo", LECTURA);
        MvcResult invalido = pedir(acuses("p".repeat(21)), "vicerrectorado.demo", LECTURA);

        assertThat(sinPublicacion.getResponse().getStatus()).isEqualTo(409);
        assertThat(sinPublicacion.getResponse().getContentAsString())
                .contains("REPORTING_SIN_PUBLICACION");
        assertThat(caido.getResponse().getStatus()).isEqualTo(502);
        assertThat(lento.getResponse().getStatus()).isEqualTo(504);
        assertThat(invalido.getResponse().getStatus()).isEqualTo(400);
        for (MvcResult uno : List.of(sinPublicacion, caido, lento, invalido)) {
            contrato.validar(uno);
        }
    }

    @Test
    void sinAcusesLectura_lasDosOperaciones_dan403() throws Exception {
        for (String permiso : List.of("REPORTES:LECTURA", "MI_DISTRIBUTIVO:LECTURA", "NINGUNO")) {
            for (String ruta : List.of("/api/reporting/acuses/publicaciones", acuses("2026-I"))) {
                MvcResult sinPermiso = pedir(ruta, "rectorado.demo", permiso);
                assertThat(sinPermiso.getResponse().getStatus()).isEqualTo(403);
                contrato.validar(sinPermiso);
            }
        }
        assertThat(PEDIDOS).isEmpty();
    }

    private MvcResult pedir(String ruta, String usuario, String permiso) throws Exception {
        return mvc.perform(
                        get(ruta)
                                .with(
                                        jwt().jwt(token -> token.subject(usuario))
                                                .authorities(
                                                        new SimpleGrantedAuthority(
                                                                "PERMISO_" + permiso))))
                .andReturn();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarAcuses consultarAcuses() {
            return new ConsultarAcuses() {
                @Override
                public EstadoDelAcuse mio(String periodo, String usuario) {
                    throw new UnsupportedOperationException();
                }

                @Override
                public List<Publicacion> publicaciones() {
                    PEDIDOS.add("periodos");
                    return List.of(VERSION_2);
                }

                @Override
                public SeguimientoDeAcuses seguimiento(String periodo) {
                    switch (periodo) {
                        case "2026-I" -> {}
                        case "2026-Y" -> throw new ProcesoConError("distributivo caído");
                        case "2026-Z" -> throw new ProcesoSinRespuesta();
                        default -> throw new SinPublicacion(periodo);
                    }
                    PEDIDOS.add("seguimiento/" + periodo);
                    Instant momento = Instant.parse("2026-12-01T15:00:00Z");
                    return SeguimientoDeAcuses.de(
                            VERSION_2,
                            new DocentesDeLaVersion(
                                    HASH,
                                    List.of(
                                            docente("0109990341", "AGUIRRE TAPIA ANDREA VERONICA"),
                                            docente("0109990010", "BRAVO LEON ANA"))),
                            List.of(
                                    Acuse.de(VERSION_2, "0109990341", "docente.demo", momento),
                                    Acuse.de(
                                            new Publicacion(
                                                    "2026-I",
                                                    1,
                                                    HASH,
                                                    momento,
                                                    "secretaria",
                                                    false),
                                            "0109990010",
                                            "otra.cuenta",
                                            momento)));
                }
            };
        }

        private static DocentesDeLaVersion.Docente docente(String identificacion, String nombre) {
            return new DocentesDeLaVersion.Docente(
                    identificacion, nombre, Dedicacion.TC, HorasPorComponente.NINGUNA);
        }
    }
}
