package ec.mdd.dashboard.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import ec.mdd.dashboard.dominio.AvanceDelPeriodo;
import ec.mdd.dashboard.dominio.CargaDocenteDelTablero;
import ec.mdd.dashboard.dominio.CarreraDelRecorrido;
import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.EtapaDelRecorrido;
import ec.mdd.dashboard.dominio.Evento;
import ec.mdd.dashboard.dominio.FirmasDeVersion;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.dominio.PlazoDelTramo;
import ec.mdd.dashboard.dominio.RecorridoDelPeriodo;
import ec.mdd.dashboard.dominio.SeccionDelRecorrido;
import ec.mdd.dashboard.dominio.TipoDeEvento;
import ec.mdd.dashboard.dominio.Tramo;
import ec.mdd.dashboard.puertos.entrada.ConsultarAvanceDelPeriodo;
import ec.mdd.dashboard.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.dashboard.puertos.entrada.ConsultarRecorridoDelPeriodo;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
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
 * El recorrido del periodo cumple su contrato (D-132): lo leen los seis roles con «Distributivo:
 * lectura» sobre toda la institución; los demás de la matriz D-16 reciben 403.
 */
@WebMvcTest(RecorridoDelPeriodoControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import(RecorridoDelPeriodoContratoTest.Dobles.class)
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class RecorridoDelPeriodoContratoTest {

    private static final String RUTA = "/api/dashboard/periodos/%s/recorrido";
    private static final Instant AHORA = Instant.parse("2026-12-05T21:00:00Z");
    private static final Instant LLEGADA = Instant.parse("2026-12-01T13:00:00Z");
    private static final Instant SALIDA = Instant.parse("2026-12-05T16:00:00Z");
    private static final Map<String, List<String>> MATRIZ =
            EstadoDelPeriodoContratoTest.matrizD16();
    private static final AtomicReference<RecorridoDelPeriodo> RECORRIDO = new AtomicReference<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("dashboard");

    @Autowired private MockMvc mvc;
    @Autowired private JwtAuthenticationConverter conversor;

    @BeforeEach
    void completo() {
        RECORRIDO.set(
                new RecorridoDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        List.of(
                                new CarreraDelRecorrido(
                                        "DSW",
                                        "Desarrollo de Software",
                                        Optional.of("S01"),
                                        Optional.of("Matriz"))),
                        List.of(
                                new EtapaDelRecorrido(
                                        "EN_REVISION_VRA", "Revisión", OptionalInt.of(2)),
                                new EtapaDelRecorrido(
                                        "PUBLICADO", "Publicado", OptionalInt.empty())),
                        List.of(
                                new Tramo(
                                        "EN_REVISION_VRA",
                                        "Revisión",
                                        1,
                                        LLEGADA,
                                        Optional.of(SALIDA),
                                        Optional.of(
                                                new PlazoDelTramo(
                                                        2,
                                                        LocalDate.parse("2026-12-03"),
                                                        EstadoDelPlazo.VENCIDO,
                                                        2))),
                                new Tramo(
                                        Tramo.EN_FIRMA,
                                        "En firma",
                                        1,
                                        SALIDA,
                                        Optional.empty(),
                                        Optional.of(
                                                new PlazoDelTramo(
                                                        5,
                                                        LocalDate.parse("2026-12-10"),
                                                        EstadoDelPlazo.A_TIEMPO,
                                                        0)))),
                        List.of(
                                new Evento(
                                        TipoDeEvento.ENVIO_PARCIAL,
                                        "BORRADOR_CARRERA",
                                        "BORRADOR_CARRERA",
                                        Optional.of("DSW"),
                                        1,
                                        "coordinacion.demo",
                                        "Coordinación (demo)",
                                        Optional.of("COORDINADOR_CARRERA"),
                                        LLEGADA,
                                        Optional.empty()),
                                new Evento(
                                        TipoDeEvento.PASO_DE_ETAPA,
                                        "EN_REVISION_VRA",
                                        Tramo.EN_FIRMA,
                                        Optional.empty(),
                                        1,
                                        Evento.SISTEMA,
                                        "Sistema",
                                        Optional.empty(),
                                        SALIDA,
                                        Optional.empty())),
                        List.of(
                                new FirmasDeVersion(
                                        1,
                                        false,
                                        false,
                                        List.of(
                                                new PasoDeFirma(
                                                        1,
                                                        "Elaborado por",
                                                        Optional.of("Docente Uno"),
                                                        EstadoDelPaso.FIRMADO,
                                                        Optional.of(SALIDA)),
                                                new PasoDeFirma(
                                                        2,
                                                        "Revisado por",
                                                        Optional.empty(),
                                                        EstadoDelPaso.EN_TURNO,
                                                        Optional.empty())))),
                        Set.of()));
    }

    @Test
    void dadoElEscenarioDelIssue_cuandoElVicerrectorConsulta_entoncesTramosEventosYFirmas()
            throws Exception {
        MvcResult resultado = pedir("2026-I", "VICERRECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains(
                        "\"periodo\":\"2026-I\"",
                        "\"creado\":true",
                        "\"seccionesSinCargar\":[]",
                        "\"sede\":\"S01\"",
                        "\"etapas\":[{\"etapa\":\"EN_REVISION_VRA\",\"nombre\":\"Revisión\","
                                + "\"plazoDias\":2},{\"etapa\":\"PUBLICADO\",\"nombre\":\"Publicado\"}]",
                        "\"estado\":\"VENCIDO\",\"diasVencidos\":2",
                        "\"nombre\":\"Coordinación (demo)\"",
                        "\"rol\":\"COORDINADOR_CARRERA\"",
                        "\"nombre\":\"Sistema\"",
                        "\"estado\":\"EN_TURNO\"",
                        "\"firmante\":\"Docente Uno\"");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoConsulta_entoncesCreadoFalsoSinNadaMas()
            throws Exception {
        RECORRIDO.set(RecorridoDelPeriodo.sinDistributivo("2026-II", AHORA));

        MvcResult resultado = pedir("2026-II", "VICERRECTOR");

        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-II\",\"consultadoEn\":\"2026-12-05T21:00:00Z\","
                                + "\"creado\":false,\"seccionesSinCargar\":[]}");
        contrato.validar(resultado);
    }

    @Test
    void dadoElRecorridoSinCargar_cuandoConsulta_entonces200ConLaSeccionMarcada() throws Exception {
        RECORRIDO.set(
                new RecorridoDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        List.of(CarreraDelRecorrido.soloCodigo("DSW")),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        Set.of(SeccionDelRecorrido.RECORRIDO)));

        MvcResult resultado = pedir("2026-I", "RECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"seccionesSinCargar\":[\"RECORRIDO\"]", "\"tramos\":[]");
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

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarCargaDocente consultarCargaDocente() {
            return periodo -> CargaDocenteDelTablero.sinDistributivo(periodo, AHORA);
        }

        @Bean
        ConsultarRecorridoDelPeriodo consultarRecorridoDelPeriodo() {
            return periodo -> RECORRIDO.get();
        }

        @Bean
        ConsultarAvanceDelPeriodo consultarAvanceDelPeriodo() {
            return periodo -> AvanceDelPeriodo.sinDistributivo(periodo, AHORA);
        }
    }
}
