package ec.mdd.dashboard.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelDocumento;
import ec.mdd.dashboard.dominio.EstadoDelParcial;
import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.EstadoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.FirmasDelPeriodo;
import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import ec.mdd.dashboard.dominio.ParcialDeCarrera;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.dominio.Plazo;
import ec.mdd.dashboard.dominio.Publicacion;
import ec.mdd.dashboard.dominio.RechazoEnFirma;
import ec.mdd.dashboard.dominio.Reforma;
import ec.mdd.dashboard.dominio.Seccion;
import ec.mdd.dashboard.puertos.entrada.ConsultarEstadoDelPeriodo;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * El estado del periodo cumple {@code contratos/dashboard/openapi.yaml} (F02-H03, D-17, D-130):
 * siempre 200 a quien lee el distributivo sobre toda la institución, con las secciones que no se
 * pudieron cargar; 403 a quien lo lee solo sobre lo propio o no lo lee.
 */
@WebMvcTest(EstadoDelPeriodoControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import(EstadoDelPeriodoContratoTest.Dobles.class)
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class EstadoDelPeriodoContratoTest {

    private static final String RUTA = "/api/dashboard/periodos/%s/estado";
    private static final Instant AHORA = Instant.parse("2026-12-05T14:00:00Z");
    private static final Instant EN = Instant.parse("2026-12-03T15:00:00Z");
    private static final Map<String, List<String>> MATRIZ = matrizD16();
    private static final AtomicReference<EstadoDelPeriodo> ESTADO = new AtomicReference<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("dashboard");

    @Autowired private MockMvc mvc;
    @Autowired private JwtAuthenticationConverter conversor;

    @BeforeEach
    void completo() {
        ESTADO.set(
                new EstadoDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        Optional.of(distributivo()),
                        Optional.of(firmas()),
                        Optional.of(new InconsistenciasAbiertas(2, 1, 3)),
                        Set.of()));
    }

    @Test
    void dadoElEscenarioDelIssue_cuandoElVicerrectorConsulta_entoncesEtapaParcialesYFirmas()
            throws Exception {
        MvcResult resultado = pedir("2026-I", "VICERRECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-I\",\"consultadoEn\":\"2026-12-05T14:00:00Z\","
                                + "\"creado\":true,\"seccionesSinCargar\":[],"
                                + "\"distributivo\":{\"etapa\":\"CONGELADO_EN_FIRMA\","
                                + "\"nombreDeEtapa\":\"En firma\",\"version\":2,"
                                + "\"parciales\":["
                                + "{\"carrera\":\"CON\",\"nombre\":\"Contabilidad\","
                                + "\"estado\":\"DEVUELTO\"},"
                                + "{\"carrera\":\"DSW\",\"nombre\":\"Desarrollo de Software\","
                                + "\"estado\":\"ENVIADO\"},"
                                + "{\"carrera\":\"RED\",\"nombre\":\"Redes\","
                                + "\"estado\":\"EN_ELABORACION\"}],"
                                + "\"plazo\":{\"fechaLimite\":\"2026-12-08\","
                                + "\"estado\":\"A_TIEMPO\"},"
                                + "\"publicacion\":{\"version\":1,"
                                + "\"en\":\"2026-12-03T15:00:00Z\"},"
                                + "\"rechazoEnFirma\":{\"orden\":2,\"rol\":\"RECTOR\","
                                + "\"por\":\"rectorado.demo\",\"en\":\"2026-12-03T15:00:00Z\","
                                + "\"versionAnulada\":1,\"versionNueva\":2},"
                                + "\"reforma\":{\"versionPublicada\":1,\"version\":2,"
                                + "\"iniciadaEn\":\"2026-12-03T15:00:00Z\"}},"
                                + "\"firmas\":{\"documento\":\"GENERADO\",\"anulado\":false,"
                                + "\"pendientes\":2,\"cadena\":["
                                + "{\"orden\":1,\"rotulo\":\"Elaborado por\","
                                + "\"estado\":\"FIRMADO\",\"firmadoEn\":\"2026-12-03T15:00:00Z\","
                                + "\"firmante\":\"PEREZ ANA\"},"
                                + "{\"orden\":2,\"rotulo\":\"Revisado por\","
                                + "\"estado\":\"EN_TURNO\"},"
                                + "{\"orden\":3,\"rotulo\":\"Aprobado por\","
                                + "\"estado\":\"PENDIENTE\"}],\"version\":2},"
                                + "\"inconsistencias\":{\"version\":2,\"duras\":1,"
                                + "\"blandas\":3,\"total\":4}}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoConsulta_entoncesCreadoFalsoSinSecciones()
            throws Exception {
        ESTADO.set(EstadoDelPeriodo.sinDistributivo("2026-II", AHORA));

        MvcResult resultado = pedir("2026-II", "VICERRECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-II\",\"consultadoEn\":\"2026-12-05T14:00:00Z\","
                                + "\"creado\":false,\"seccionesSinCargar\":[]}");
        contrato.validar(resultado);
    }

    @Test
    void dadasTresSeccionesSinCargar_cuandoConsulta_entonces200ConLasTresMarcadas()
            throws Exception {
        ESTADO.set(
                new EstadoDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Set.of(Seccion.INCONSISTENCIAS, Seccion.FLUJO, Seccion.FIRMAS)));

        MvcResult resultado = pedir("2026-I", "RECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"seccionesSinCargar\":[\"FLUJO\",\"FIRMAS\",\"INCONSISTENCIAS\"]")
                .doesNotContain("\"distributivo\"", "\"firmas\"", "\"inconsistencias\"");
        contrato.validar(resultado);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "VICERRECTOR",
                "RECTOR",
                "SECRETARIA_GENERAL",
                "MIEMBRO_OCS",
                "RESPONSABLE_CONSOLIDACION",
                "ADMINISTRADOR"
            })
    void dadoUnRolConLecturaSobreTodo_cuandoConsulta_entonces200(String rol) throws Exception {
        MvcResult resultado = pedir("2026-I", rol);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        contrato.validar(resultado);
    }

    @ParameterizedTest
    @ValueSource(strings = {"COORDINADOR_CARRERA", "GESTOR_UNIDAD", "OPERADOR_DATOS", "DOCENTE"})
    void dadoUnRolSinLecturaSobreTodo_cuandoConsulta_entonces403(String rol) throws Exception {
        MvcResult resultado = pedir("2026-I", rol);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("SEGURIDAD_ACCESO_NO_AUTORIZADO");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoInvalido_cuandoConsulta_entonces400() throws Exception {
        MvcResult resultado = pedir("2026 I con espacios y más de veinte", "VICERRECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(400);
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaPeticionSinToken_cuandoConsulta_entonces401() throws Exception {
        MvcResult resultado = mvc.perform(get(RUTA.formatted("2026-I"))).andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(401);
        contrato.validar(resultado);
    }

    private MvcResult pedir(String periodo, String rol) throws Exception {
        return mvc.perform(get(RUTA.formatted(periodo)).with(token(rol))).andReturn();
    }

    // El token como lo arma Usuarios: su rol, sus permisos de la matriz y, al coordinador, su
    // carrera.
    private RequestPostProcessor token(String rol) {
        return jwt().jwt(
                        jwt -> {
                            jwt.subject(rol.toLowerCase() + ".demo")
                                    .claim("roles", List.of(rol))
                                    .claim("permisos", MATRIZ.getOrDefault(rol, List.of()));
                            if (rol.equals("COORDINADOR_CARRERA")) {
                                jwt.claim("carrera", "DSW");
                            }
                        })
                .authorities(
                        (Jwt jwt) ->
                                Objects.requireNonNull(conversor.convert(jwt)).getAuthorities());
    }

    private static DistributivoDelPeriodo distributivo() {
        return new DistributivoDelPeriodo(
                "CONGELADO_EN_FIRMA",
                "En firma",
                2,
                Optional.of(new Plazo(LocalDate.parse("2026-12-08"), EstadoDelPlazo.A_TIEMPO)),
                List.of(
                        new ParcialDeCarrera(
                                "DSW", "Desarrollo de Software", EstadoDelParcial.ENVIADO),
                        new ParcialDeCarrera("RED", "Redes", EstadoDelParcial.EN_ELABORACION),
                        new ParcialDeCarrera("CON", "Contabilidad", EstadoDelParcial.DEVUELTO)),
                Optional.of(
                        new RechazoEnFirma(2, "RECTOR", "rectorado.demo", EN, 1, Optional.of(2))),
                Optional.of(new Publicacion(1, EN)),
                Optional.of(new Reforma(1, 2, EN)));
    }

    private static FirmasDelPeriodo firmas() {
        return new FirmasDelPeriodo(
                EstadoDelDocumento.GENERADO,
                Optional.of(2),
                false,
                List.of(
                        new PasoDeFirma(
                                1,
                                "Elaborado por",
                                Optional.of("PEREZ ANA"),
                                EstadoDelPaso.FIRMADO,
                                Optional.of(EN)),
                        new PasoDeFirma(
                                2,
                                "Revisado por",
                                Optional.empty(),
                                EstadoDelPaso.EN_TURNO,
                                Optional.empty()),
                        new PasoDeFirma(
                                3,
                                "Aprobado por",
                                Optional.empty(),
                                EstadoDelPaso.PENDIENTE,
                                Optional.empty())));
    }

    // El Dashboard no depende de Roles: se lee la matriz D-16 del repositorio, desde el módulo.
    private static Map<String, List<String>> matrizD16() {
        String sql;
        try {
            String todo =
                    Files.readString(
                            Path.of(
                                    "../roles/src/main/resources/db/migration/roles/"
                                            + "V2__matriz_d16.sql"));
            sql = todo.substring(todo.indexOf("insert into rol_permiso"));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer la matriz D-16 de Roles", e);
        }
        Matcher fila =
                Pattern.compile("\\('([A-Z_]+)', '([A-Z_]+)', '([A-Z]+)', '([A-Z]+)'\\)")
                        .matcher(sql);
        Map<String, List<String>> matriz = new TreeMap<>();
        while (fila.find()) {
            String permiso =
                    fila.group(2)
                            + ":"
                            + fila.group(3)
                            + ("PROPIO".equals(fila.group(4)) ? ":PROPIO" : "");
            matriz.computeIfAbsent(fila.group(1), rol -> new ArrayList<>()).add(permiso);
        }
        return matriz;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarEstadoDelPeriodo consultarEstadoDelPeriodo() {
            return periodo -> ESTADO.get();
        }
    }
}
