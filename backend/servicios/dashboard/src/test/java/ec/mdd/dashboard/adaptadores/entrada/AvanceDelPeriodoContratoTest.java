package ec.mdd.dashboard.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import ec.mdd.dashboard.dominio.AvanceDelPeriodo;
import ec.mdd.dashboard.dominio.CargaDocenteDelTablero;
import ec.mdd.dashboard.dominio.EstadoDelParcial;
import ec.mdd.dashboard.dominio.InconsistenciasPorCarrera;
import ec.mdd.dashboard.dominio.ParcialDeCarrera;
import ec.mdd.dashboard.dominio.RecorridoDelPeriodo;
import ec.mdd.dashboard.dominio.SeccionDelAvance;
import ec.mdd.dashboard.puertos.entrada.ConsultarAvanceDelPeriodo;
import ec.mdd.dashboard.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.dashboard.puertos.entrada.ConsultarRecorridoDelPeriodo;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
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
 * El avance por carrera cumple su contrato (D-133): lo leen los seis roles con «Distributivo:
 * lectura» sobre toda la institución; los demás de la matriz D-16 reciben 403.
 */
@WebMvcTest(RecorridoDelPeriodoControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import(AvanceDelPeriodoContratoTest.Dobles.class)
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class AvanceDelPeriodoContratoTest {

    private static final String RUTA = "/api/dashboard/periodos/%s/avance";
    private static final Instant AHORA = Instant.parse("2026-12-05T21:00:00Z");
    private static final Map<String, List<String>> MATRIZ =
            EstadoDelPeriodoContratoTest.matrizD16();
    private static final AtomicReference<AvanceDelPeriodo> AVANCE = new AtomicReference<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("dashboard");

    @Autowired private MockMvc mvc;
    @Autowired private JwtAuthenticationConverter conversor;

    @BeforeEach
    void completo() {
        AVANCE.set(
                new AvanceDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        List.of(
                                new ParcialDeCarrera("DSW", "DSW", EstadoDelParcial.ENVIADO),
                                new ParcialDeCarrera("RED", "RED", EstadoDelParcial.DEVUELTO)),
                        Optional.of(
                                new InconsistenciasPorCarrera(
                                        2,
                                        List.of(
                                                new InconsistenciasPorCarrera.DeCarrera(
                                                        Optional.of("DSW"), 1, 2, 0),
                                                new InconsistenciasPorCarrera.DeCarrera(
                                                        Optional.empty(), 0, 1, 1)))),
                        Set.of()));
    }

    @Test
    void dadoUnPeriodoEnCurso_cuandoElVicerrectorConsulta_entoncesParcialesEInconsistencias()
            throws Exception {
        MvcResult resultado = pedir("2026-I", "VICERRECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-I\",\"consultadoEn\":\"2026-12-05T21:00:00Z\","
                                + "\"creado\":true,\"seccionesSinCargar\":[],"
                                + "\"inconsistencias\":{\"version\":2,\"carreras\":["
                                + "{\"duras\":1,\"blandas\":2,\"justificadas\":0,\"carrera\":\"DSW\"},"
                                + "{\"duras\":0,\"blandas\":1,\"justificadas\":1}]},"
                                + "\"parciales\":["
                                + "{\"carrera\":\"DSW\",\"nombre\":\"DSW\",\"estado\":\"ENVIADO\"},"
                                + "{\"carrera\":\"RED\",\"nombre\":\"RED\",\"estado\":\"DEVUELTO\"}]}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoConsulta_entoncesCreadoFalsoSinNadaMas()
            throws Exception {
        AVANCE.set(AvanceDelPeriodo.sinDistributivo("2026-II", AHORA));

        MvcResult resultado = pedir("2026-II", "RECTOR");

        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-II\",\"consultadoEn\":\"2026-12-05T21:00:00Z\","
                                + "\"creado\":false,\"seccionesSinCargar\":[]}");
        contrato.validar(resultado);
    }

    @Test
    void dadasLasDosFuentesSinCargar_cuandoConsulta_entonces200ConLasSeccionesMarcadas()
            throws Exception {
        AVANCE.set(
                new AvanceDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        List.of(),
                        Optional.empty(),
                        Set.of(SeccionDelAvance.INCONSISTENCIAS, SeccionDelAvance.PARCIALES)));

        MvcResult resultado = pedir("2026-I", "VICERRECTOR");

        assertThat(resultado.getResponse().getContentAsString())
                .contains(
                        "\"seccionesSinCargar\":[\"PARCIALES\",\"INCONSISTENCIAS\"]",
                        "\"parciales\":[]")
                .doesNotContain("\"inconsistencias\"");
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
        contrato.validar(resultado);
    }

    @Test
    void dadosUnPeriodoInvalidoOUnaPeticionSinToken_cuandoConsulta_entonces400O401()
            throws Exception {
        MvcResult invalido = pedir("2026 I con espacios y más de veinte", "VICERRECTOR");
        MvcResult sinToken = mvc.perform(get(RUTA.formatted("2026-I"))).andReturn();

        assertThat(invalido.getResponse().getStatus()).isEqualTo(400);
        assertThat(sinToken.getResponse().getStatus()).isEqualTo(401);
        contrato.validar(invalido);
        contrato.validar(sinToken);
    }

    private MvcResult pedir(String periodo, String rol) throws Exception {
        return mvc.perform(get(RUTA.formatted(periodo)).with(token(rol))).andReturn();
    }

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

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarCargaDocente consultarCargaDocente() {
            return periodo -> CargaDocenteDelTablero.sinDistributivo(periodo, AHORA);
        }

        @Bean
        ConsultarAvanceDelPeriodo consultarAvanceDelPeriodo() {
            return periodo -> AVANCE.get();
        }

        @Bean
        ConsultarRecorridoDelPeriodo consultarRecorridoDelPeriodo() {
            return periodo -> RecorridoDelPeriodo.sinDistributivo(periodo, AHORA);
        }
    }
}
