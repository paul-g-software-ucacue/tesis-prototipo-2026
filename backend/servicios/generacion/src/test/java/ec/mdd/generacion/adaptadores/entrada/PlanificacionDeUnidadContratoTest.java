package ec.mdd.generacion.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.HorasDelProyectoExcedidas;
import ec.mdd.generacion.dominio.ProyectoNoValido;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.ActividadNoEncontrada;
import ec.mdd.generacion.puertos.entrada.ConfirmacionQuitada;
import ec.mdd.generacion.puertos.entrada.ConfirmarHorasDeUnidad;
import ec.mdd.generacion.puertos.entrada.ConsultarPlanificacionDeUnidad;
import ec.mdd.generacion.puertos.entrada.FueraDeLaEtapaDeUnidades;
import ec.mdd.generacion.puertos.entrada.HorasExcedidas;
import ec.mdd.generacion.puertos.entrada.OtraUnidad;
import ec.mdd.generacion.puertos.entrada.SolicitudDeConfirmacion;
import ec.mdd.generacion.puertos.entrada.TopeDeClase;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.AutoridadesDelToken;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * La planificación de la unidad cumple su contrato (F08-H02, D-125), con tokens con reclamos
 * reales: el Gestor solo toca su unidad (D-124).
 */
@WebMvcTest(PlanificacionDeUnidadControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({
    PlanificacionDeUnidadContratoTest.Dobles.class,
    ErroresGeneracion.class,
    ErroresEntreProcesos.class
})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class PlanificacionDeUnidadContratoTest {

    private static final String RUTA =
            "/api/generacion/periodos/%s/unidades/%s/docentes/0109990234/actividades/141-a";
    private static final String PLANIFICACION =
            "/api/generacion/periodos/%s/unidades/%s/planificacion";
    private static final String CUERPO = "{\"horas\":4,\"proyecto\":\"INV-2026-02\"}";
    private static final String ESCRIBE = "PROYECTOS:ESCRITURA:PROPIO";
    private static final String LEE = "PROYECTOS:LECTURA:PROPIO";

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("generacion");

    @Autowired private MockMvc mvc;

    // --- US1 ---

    @Test
    void dadoElGestorDeSuUnidad_cuandoConfirma_entonces200ConLaConfirmacion() throws Exception {
        MvcResult resultado = confirmar("2026-I", "G-INV", CUERPO, "G-INV", ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains(
                        "\"actividad\":\"141-a\"",
                        "\"horas\":4",
                        "\"proyecto\":\"INV-2026-02\"",
                        "\"nombreProyecto\":\"Eficiencia energética\"");
        contrato.validar(resultado);
    }

    @Test
    void dadaOtraUnidad_cuandoConfirma_entonces403Comun() throws Exception {
        assertError(
                confirmar("2026-I", "G-VIN", CUERPO, "G-INV", ESCRIBE),
                403,
                "SEGURIDAD_ACCESO_NO_AUTORIZADO");
    }

    @Test
    void dadoUnGestorSinUnidad_cuandoConfirma_entoncesUnidadSinIndicar() throws Exception {
        assertError(
                confirmar("2026-I", "G-INV", CUERPO, null, ESCRIBE),
                403,
                "COMUN_UNIDAD_SIN_INDICAR");
    }

    @Test
    void dadoUnCoordinador_cuandoConfirma_entonces403() throws Exception {
        assertThat(
                        confirmar("2026-I", "G-INV", CUERPO, "G-INV", "OFERTA:ESCRITURA:PROPIO")
                                .getResponse()
                                .getStatus())
                .isEqualTo(403);
    }

    @Test
    void dadaUnaConfirmacionSinProyecto_cuandoConfirma_entonces400() throws Exception {
        MvcResult resultado = confirmar("2026-I", "G-INV", "{\"horas\":4}", "G-INV", ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(400);
        assertThat(resultado.getResponse().getContentAsString()).contains("\"campo\":\"proyecto\"");
        contrato.validar(resultado);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "2.555", "40.01"})
    void dadasHorasFueraDeLosLimites_cuandoConfirma_entonces400(String horas) throws Exception {
        MvcResult resultado =
                confirmar(
                        "2026-I",
                        "G-INV",
                        "{\"horas\":" + horas + ",\"proyecto\":\"INV-2026-02\"}",
                        "G-INV",
                        ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(400);
        contrato.validar(resultado);
    }

    @ParameterizedTest
    @ValueSource(strings = {"40", "0.01"})
    void dadasHorasEnLosLimites_cuandoConfirma_entonces200(String horas) throws Exception {
        assertThat(
                        confirmar(
                                        "2026-I",
                                        "G-INV",
                                        "{\"horas\":" + horas + ",\"proyecto\":\"INV-2026-02\"}",
                                        "G-INV",
                                        ESCRIBE)
                                .getResponse()
                                .getStatus())
                .isEqualTo(200);
    }

    @Test
    void dadaUnaConfirmacion_cuandoSeQuita_entonces204() throws Exception {
        MvcResult resultado = quitar("2026-I", "G-INV", "G-INV");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(204);
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaConfirmacionQueNoExiste_cuandoSeQuita_entonces404() throws Exception {
        assertError(
                quitar("SIN-ACTIVIDAD", "G-INV", "G-INV"),
                404,
                "GENERACION_ACTIVIDAD_NO_ENCONTRADA");
    }

    @Test
    void dadoUnProyectoDeOtraUnidad_cuandoConfirma_entoncesProyectoNoValido() throws Exception {
        assertError(
                confirmar("PROYECTO", "G-INV", CUERPO, "G-INV", ESCRIBE),
                409,
                "GENERACION_PROYECTO_NO_VALIDO");
    }

    // --- US2 ---

    @Test
    void dadasMasHorasQueLasAprobadas_cuandoConfirma_entonces409ConAprobadasYAsignadas()
            throws Exception {
        MvcResult resultado = confirmar("TOPE", "G-INV", CUERPO, "G-INV", ESCRIBE);

        assertError(resultado, 409, "GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS");
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"campo\":\"aprobadas\"", "10 h.", "\"campo\":\"asignadas\"", "4 h.");
    }

    // --- US3 ---

    @Test
    void dadaUnaReglaDura_cuandoConfirma_entonces409ConLasHoras() throws Exception {
        assertError(
                confirmar("EXCEDIDAS", "G-INV", CUERPO, "G-INV", ESCRIBE),
                409,
                "GENERACION_HORAS_EXCEDIDAS");
        assertError(
                confirmar("CLASE", "G-INV", CUERPO, "G-INV", ESCRIBE),
                409,
                "GENERACION_TOPE_DE_CLASE");
    }

    // --- US4 ---

    @Test
    void dadoElDistributivoEnOtraEtapa_cuandoConfirmaOQuita_entonces409ConLaEtapa()
            throws Exception {
        MvcResult resultado = confirmar("OTRA-ETAPA", "G-INV", CUERPO, "G-INV", ESCRIBE);

        assertError(resultado, 409, "GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES");
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"campo\":\"etapa\"", "EN_CONSOLIDACION");
        assertError(
                quitar("OTRA-ETAPA", "G-INV", "G-INV"),
                409,
                "GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES");
    }

    // --- US5 ---

    @Test
    void dadaLaPlanificacion_cuandoSeConsulta_entoncesTraeLaEtapaLasConfirmacionesYLasCarreras()
            throws Exception {
        MvcResult resultado = planificacion("2026-I", "G-INV", "G-INV");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains(
                        "\"creado\":true",
                        "\"etapaAbierta\":true",
                        "\"nombreDocente\":\"DOCENTE FICTICIO\"",
                        "{\"docente\":\"0109990234\",\"proyecto\":\"INV-2026-02\","
                                + "\"carrera\":\"TDS\",\"horas\":4}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeConsulta_entoncesNoCreado() throws Exception {
        MvcResult resultado = planificacion("SIN", "G-INV", "G-INV");

        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"creado\":false,\"etapaAbierta\":false,\"confirmaciones\":[],"
                                + "\"deLasCarreras\":[]}");
        contrato.validar(resultado);
    }

    @Test
    void dadaOtraUnidad_cuandoSeConsulta_entonces403Comun() throws Exception {
        assertError(
                planificacion("2026-I", "G-VIN", "G-INV"), 403, "SEGURIDAD_ACCESO_NO_AUTORIZADO");
    }

    // --- Ayudas ---

    private MvcResult confirmar(
            String periodo, String unidad, String cuerpo, String suUnidad, String... permisos)
            throws Exception {
        return mvc.perform(
                        put(RUTA.formatted(periodo, unidad))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(cuerpo)
                                .with(token(suUnidad, permisos)))
                .andReturn();
    }

    private MvcResult quitar(String periodo, String unidad, String suUnidad) throws Exception {
        return mvc.perform(
                        delete(RUTA.formatted(periodo, unidad))
                                .param("proyecto", "INV-2026-02")
                                .with(token(suUnidad, ESCRIBE)))
                .andReturn();
    }

    private MvcResult planificacion(String periodo, String unidad, String suUnidad)
            throws Exception {
        return mvc.perform(get(PLANIFICACION.formatted(periodo, unidad)).with(token(suUnidad, LEE)))
                .andReturn();
    }

    private static RequestPostProcessor token(String unidad, String... permisos) {
        return jwt().jwt(
                        token -> {
                            token.subject("gestion.demo");
                            token.claim("permisos", List.of(permisos));
                            if (unidad != null) {
                                token.claim("unidad", unidad);
                            }
                        })
                .authorities(new AutoridadesDelToken());
    }

    private void assertError(MvcResult resultado, int estado, String codigo) throws Exception {
        assertThat(resultado.getResponse().getStatus()).isEqualTo(estado);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"codigo\":\"" + codigo + "\"");
        contrato.validar(resultado);
    }

    /** Los casos de uso de la planificación: el periodo de la ruta elige la respuesta. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        private static void fallar(String periodo) {
            switch (periodo) {
                case "SIN-ACTIVIDAD" -> throw new ActividadNoEncontrada();
                case "PROYECTO" -> throw new ProyectoNoValido();
                case "TOPE" ->
                        throw new HorasDelProyectoExcedidas(
                                new BigDecimal("10"), new BigDecimal("4"));
                case "EXCEDIDAS" -> throw new HorasExcedidas(new BigDecimal("2"));
                case "CLASE" -> throw new TopeDeClase(new BigDecimal("1"));
                case "OTRA-ETAPA" -> throw new FueraDeLaEtapaDeUnidades("EN_CONSOLIDACION");
                default -> {
                    // Los demás responden.
                }
            }
        }

        private static void exigirUnidad(String unidad, Optional<String> propia) {
            if (propia.isPresent() && !propia.get().equals(unidad)) {
                throw new OtraUnidad();
            }
        }

        private static ActividadNoLectiva confirmada(String unidad, BigDecimal horas) {
            return ActividadNoLectiva.deUnidad(
                    unidad,
                    "0109990234",
                    "DOCENTE FICTICIO",
                    "141-a",
                    "Investigar",
                    Componente.INVESTIGACION,
                    "INV-2026-02",
                    "Eficiencia energética",
                    horas,
                    Instant.parse("2026-12-03T15:00:00Z"),
                    "gestion.demo");
        }

        @Bean
        ConfirmarHorasDeUnidad confirmarHorasDeUnidad() {
            return new ConfirmarHorasDeUnidad() {
                @Override
                public ActividadGuardada confirmar(SolicitudDeConfirmacion solicitud) {
                    exigirUnidad(solicitud.unidad(), solicitud.unidadPropia());
                    fallar(solicitud.periodo());
                    return new ActividadGuardada(confirmada(solicitud.unidad(), solicitud.horas()));
                }

                @Override
                public void quitar(ConfirmacionQuitada quitada) {
                    exigirUnidad(quitada.unidad(), quitada.unidadPropia());
                    fallar(quitada.periodo());
                }
            };
        }

        @Bean
        ConsultarPlanificacionDeUnidad consultarPlanificacionDeUnidad() {
            return (periodo, unidad, propia) -> {
                exigirUnidad(unidad, propia);
                if ("SIN".equals(periodo)) {
                    return new ConsultarPlanificacionDeUnidad.Planificacion(
                            false, false, List.of(), List.of());
                }
                return new ConsultarPlanificacionDeUnidad.Planificacion(
                        true,
                        true,
                        List.of(confirmada(unidad, new BigDecimal("3"))),
                        List.of(
                                new ConsultarPlanificacionDeUnidad.HorasDeCarrera(
                                        "0109990234", "INV-2026-02", "TDS", new BigDecimal("4"))));
            };
        }
    }
}
