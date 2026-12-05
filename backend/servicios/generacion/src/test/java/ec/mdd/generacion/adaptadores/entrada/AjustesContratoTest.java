package ec.mdd.generacion.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.DatosDeLaInconsistencia;
import ec.mdd.generacion.dominio.EntradaDelPanel;
import ec.mdd.generacion.dominio.InconsistenciaGlobal;
import ec.mdd.generacion.dominio.Justificacion;
import ec.mdd.generacion.dominio.JustificacionDeInconsistencia;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.ObjetoAfectado;
import ec.mdd.generacion.dominio.Propuesta;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.dominio.TipoDeAjuste;
import ec.mdd.generacion.dominio.TipoDeInconsistencia;
import ec.mdd.generacion.dominio.TipoDeJustificacion;
import ec.mdd.generacion.dominio.VersionCongelada;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.Ajustado;
import ec.mdd.generacion.puertos.entrada.AjustarDistributivo;
import ec.mdd.generacion.puertos.entrada.AjusteDeOtroRol;
import ec.mdd.generacion.puertos.entrada.AjusteHecho;
import ec.mdd.generacion.puertos.entrada.AjustesDeLaVersion;
import ec.mdd.generacion.puertos.entrada.FueraDeLaRevision;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import ec.mdd.generacion.puertos.entrada.PeriodoCerrado;
import ec.mdd.generacion.puertos.entrada.PropuestaVista;
import ec.mdd.generacion.puertos.entrada.ResultadoDePropuesta;
import ec.mdd.generacion.puertos.entrada.SolicitudDeAjuste;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.AutoridadesDelToken;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * El ajuste del Vicerrector cumple su contrato (F11-H01, D-127), con tokens con reclamos reales. El
 * permiso es DISTRIBUTIVO:ESCRITURA; el rol de la etapa lo decide Aprobación, y sin él responde el
 * mismo 403 común.
 */
@WebMvcTest(AjustesControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({AjustesContratoTest.Dobles.class, ErroresGeneracion.class, ErroresEntreProcesos.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class AjustesContratoTest {

    private static final String BASE = "/api/generacion/periodos/%s/ajustes";
    private static final String PROPUESTA = BASE + "/oferta/POO-204/A/propuesta";
    private static final String ACTIVIDAD =
            BASE + "/parciales/TDS/docentes/0109990234/actividades/141-a";
    private static final String UNIDAD =
            BASE + "/unidades/G-INV/docentes/0109990234/actividades/141-a";
    private static final String JUSTIFICACION = BASE + "/inconsistencias/justificacion";
    private static final String MOTIVO = "Corrección pedida por el Consejo";
    private static final UUID ID = UUID.fromString("0f8b5a8e-3c43-4f39-9a3d-6c1f8b7a2e10");
    private static final String VICERRECTOR = "VICERRECTOR";
    private static final String ESCRIBE = "DISTRIBUTIVO:ESCRITURA";

    /** La última solicitud que recibió el doble. */
    static final AtomicReference<SolicitudDeAjuste> RECIBIDA = new AtomicReference<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("generacion");

    @Autowired private MockMvc mvc;

    // --- US1: las 8 operaciones ---

    @Test
    void dadoElVicerrector_cuandoAjustaElDocente_entonces200ConElAjuste() throws Exception {
        MvcResult resultado =
                pedir(
                        put(PROPUESTA.formatted("2026-I")),
                        "{\"docente\":\"0109990010\",\"motivo\":\"  " + MOTIVO + "  \"}",
                        VICERRECTOR,
                        ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains(
                        "\"guardada\":true",
                        "\"docente\":\"0109990010\"",
                        "\"ajuste\":{",
                        "\"version\":3",
                        "\"versionCreada\":true");
        contrato.validar(resultado);
        assertThat(RECIBIDA.get().roles()).containsExactly(VICERRECTOR);
        assertThat(RECIBIDA.get().quien()).isEqualTo("vicerrectorado.demo");
    }

    @Test
    void dadoElVicerrector_cuandoQuitaLaPropuesta_entonces200ConElAjuste() throws Exception {
        assertAjuste(
                pedir(
                        post(PROPUESTA.formatted("2026-I") + "/retiro"),
                        "{\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE));
    }

    @Test
    void dadoElVicerrector_cuandoAjustaUnaActividadDeCarrera_entonces200() throws Exception {
        MvcResult resultado =
                pedir(
                        put(ACTIVIDAD.formatted("2026-I")),
                        "{\"horas\":4,\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"actividad\":{", "\"horas\":4", "\"ajuste\":{");
        contrato.validar(resultado);
    }

    @Test
    void dadoElVicerrector_cuandoQuitaUnaActividadDeCarrera_entonces200() throws Exception {
        assertAjuste(
                pedir(
                        post(ACTIVIDAD.formatted("2026-I") + "/retiro"),
                        "{\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE));
    }

    @Test
    void dadoElVicerrector_cuandoAjustaUnaActividadDeUnidad_entonces200() throws Exception {
        MvcResult resultado =
                pedir(
                        put(UNIDAD.formatted("2026-I")),
                        "{\"horas\":4,\"proyecto\":\"INV-2026-02\",\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"proyecto\":\"INV-2026-02\"", "\"ajuste\":{");
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaActividadDeUnidadSinProyecto_cuandoSeAjusta_entonces400() throws Exception {
        MvcResult resultado =
                pedir(
                        put(UNIDAD.formatted("2026-I")),
                        "{\"horas\":4,\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE);

        assertError(resultado, 400, "COMUN_SOLICITUD_INVALIDA");
        assertThat(resultado.getResponse().getContentAsString()).contains("\"campo\":\"proyecto\"");
    }

    @Test
    void dadoElVicerrector_cuandoQuitaUnaActividadDeUnidad_entonces200() throws Exception {
        assertAjuste(
                pedir(
                        post(UNIDAD.formatted("2026-I") + "/retiro"),
                        "{\"proyecto\":\"INV-2026-02\",\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE));
    }

    @Test
    void dadoElVicerrector_cuandoJustificaUnaBlanda_entonces200ConElAjuste() throws Exception {
        MvcResult resultado =
                pedir(
                        put(JUSTIFICACION.formatted("2026-I")),
                        "{\"tipo\":\"EXCEPCION_DE_AFINIDAD\",\"objeto\":\"POO-204/A\",\"texto\":\""
                                + MOTIVO
                                + "\"}",
                        VICERRECTOR,
                        ESCRIBE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"inconsistencia\":{", "\"ajuste\":{");
        contrato.validar(resultado);
        assertThat(RECIBIDA.get().motivo()).isEqualTo(MOTIVO);
    }

    @Test
    void dadoUnLector_cuandoConsultaLosAjustes_entonces200ConLaVersion() throws Exception {
        MvcResult resultado =
                pedir(get(BASE.formatted("2026-I")), null, "RESPONSABLE", "CONSOLIDACION:LECTURA");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains(
                        "\"version\":3",
                        "\"motivo\":\"AJUSTE\"",
                        "\"tipo\":\"PROPUESTA_GUARDADA\"",
                        "\"carrera\":\"TDS\"",
                        "\"anterior\":{\"docente\":\"0109990234\"}");
        contrato.validar(resultado);
    }

    // --- El motivo ---

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{\"docente\":\"0109990010\"}",
                "{\"docente\":\"0109990010\",\"motivo\":\"corto\"}"
            })
    void dadoUnMotivoAusenteOCorto_cuandoSeAjusta_entonces400Comun(String cuerpo) throws Exception {
        assertError(
                pedir(put(PROPUESTA.formatted("2026-I")), cuerpo, VICERRECTOR, ESCRIBE),
                400,
                "COMUN_SOLICITUD_INVALIDA");
    }

    @Test
    void dadoUnMotivoLargo_cuandoSeAjusta_entonces400Comun() throws Exception {
        assertError(
                pedir(
                        put(PROPUESTA.formatted("2026-I")),
                        "{\"docente\":\"0109990010\",\"motivo\":\"" + "a".repeat(501) + "\"}",
                        VICERRECTOR,
                        ESCRIBE),
                400,
                "COMUN_SOLICITUD_INVALIDA");
    }

    @Test
    void dadoUnMotivoCortoUnaVezRecortado_cuandoSeAjusta_entoncesMotivoInvalido() throws Exception {
        assertError(
                pedir(
                        put(PROPUESTA.formatted("2026-I")),
                        "{\"docente\":\"0109990010\",\"motivo\":\"   corto        \"}",
                        VICERRECTOR,
                        ESCRIBE),
                400,
                "GENERACION_MOTIVO_INVALIDO");
    }

    // --- US4: quién y cuándo ---

    @Test
    void dadoElResponsableOElCoordinador_cuandoAjustan_entonces403Comun() throws Exception {
        assertError(
                pedir(
                        put(PROPUESTA.formatted("2026-I")),
                        "{\"docente\":\"0109990010\",\"motivo\":\"" + MOTIVO + "\"}",
                        "RESPONSABLE",
                        "CONSOLIDACION:ESCRITURA"),
                403,
                "SEGURIDAD_ACCESO_NO_AUTORIZADO");
        assertError(
                pedir(
                        put(ACTIVIDAD.formatted("2026-I")),
                        "{\"horas\":4,\"motivo\":\"" + MOTIVO + "\"}",
                        "COORDINADOR",
                        "OFERTA:ESCRITURA:PROPIO"),
                403,
                "SEGURIDAD_ACCESO_NO_AUTORIZADO");
    }

    @Test
    void dadoElPermisoSinElRolDeLaEtapa_cuandoAjusta_entonces403Comun() throws Exception {
        assertError(
                pedir(
                        put(PROPUESTA.formatted("OTRO-ROL")),
                        "{\"docente\":\"0109990010\",\"motivo\":\"" + MOTIVO + "\"}",
                        "ADMINISTRADOR",
                        ESCRIBE),
                403,
                "SEGURIDAD_ACCESO_NO_AUTORIZADO");
    }

    @Test
    void dadoElDistributivoFueraDeLaRevision_cuandoAjusta_entonces409ConLaEtapa() throws Exception {
        MvcResult resultado =
                pedir(
                        put(PROPUESTA.formatted("FUERA")),
                        "{\"docente\":\"0109990010\",\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE);

        assertError(resultado, 409, "GENERACION_FUERA_DE_LA_REVISION");
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"campo\":\"etapa\"", "EN_CONSOLIDACION");
    }

    @Test
    void dadaLaVersionCongeladaOElPeriodoCerrado_cuandoAjusta_entonces409() throws Exception {
        assertError(
                pedir(
                        post(PROPUESTA.formatted("CONGELADA") + "/retiro"),
                        "{\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE),
                409,
                "GENERACION_VERSION_CONGELADA");
        assertError(
                pedir(
                        post(PROPUESTA.formatted("CERRADO") + "/retiro"),
                        "{\"motivo\":\"" + MOTIVO + "\"}",
                        VICERRECTOR,
                        ESCRIBE),
                409,
                "GENERACION_PERIODO_CERRADO");
    }

    private void assertAjuste(MvcResult resultado) throws Exception {
        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"id\":\"" + ID + "\"", "\"version\":3", "\"versionCreada\":true");
        contrato.validar(resultado);
    }

    private MvcResult pedir(
            MockHttpServletRequestBuilder pedido, String cuerpo, String rol, String permiso)
            throws Exception {
        if (cuerpo != null) {
            pedido.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
        }
        return mvc.perform(pedido.with(token(rol, permiso))).andReturn();
    }

    private static RequestPostProcessor token(String rol, String permiso) {
        return jwt().jwt(
                        token -> {
                            token.subject("vicerrectorado.demo");
                            token.claim("roles", List.of(rol));
                            token.claim("permisos", List.of(permiso));
                            token.claim("carrera", "TDS");
                        })
                .authorities(new AutoridadesDelToken());
    }

    private void assertError(MvcResult resultado, int estado, String codigo) throws Exception {
        assertThat(resultado.getResponse().getStatus()).isEqualTo(estado);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"codigo\":\"" + codigo + "\"");
        contrato.validar(resultado);
    }

    /** El caso de uso del ajuste: el periodo de la ruta elige la respuesta. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        private static final Instant MOMENTO = Instant.parse("2026-12-03T15:00:00Z");
        private static final AjusteHecho HECHO = new AjusteHecho(ID, 3, true);

        // El motivo primero, como el servicio; después, lo que diga el periodo.
        private static void exigir(SolicitudDeAjuste ajuste) {
            RECIBIDA.set(ajuste);
            new MotivoDelAjuste(ajuste.motivo());
            switch (ajuste.periodo()) {
                case "CERRADO" -> throw new PeriodoCerrado();
                case "CONGELADA" -> throw new VersionCongelada(2);
                case "FUERA" -> throw new FueraDeLaRevision("EN_CONSOLIDACION");
                case "OTRO-ROL" -> throw new AjusteDeOtroRol();
                default -> {
                    // Los demás se ajustan.
                }
            }
        }

        private static ActividadGuardada actividad(
                String carrera, String unidad, BigDecimal horas) {
            return new ActividadGuardada(
                    new ActividadNoLectiva(
                            carrera,
                            unidad,
                            "0109990234",
                            "DOCENTE FICTICIO",
                            "141-a",
                            "Investigar",
                            Componente.INVESTIGACION,
                            unidad == null ? null : "INV-2026-02",
                            unidad == null ? null : "Eficiencia energética",
                            horas,
                            MOMENTO,
                            "vicerrectorado.demo"));
        }

        @Bean
        AjustarDistributivo ajustarDistributivo() {
            return new AjustarDistributivo() {
                @Override
                public Ajustado<ResultadoDePropuesta> proponer(
                        SolicitudDeAjuste ajuste,
                        String asignatura,
                        String paralelo,
                        String docente,
                        String texto) {
                    exigir(ajuste);
                    return new Ajustado<>(
                            ResultadoDePropuesta.guardada(
                                    new PropuestaVista(
                                            new Propuesta(
                                                    asignatura,
                                                    paralelo,
                                                    "TDS",
                                                    docente,
                                                    "PEREZ LUIS",
                                                    new Justificacion(
                                                            TipoDeJustificacion.AFINIDAD, null),
                                                    MOMENTO,
                                                    "vicerrectorado.demo"),
                                            false,
                                            true)),
                            Optional.of(HECHO));
                }

                @Override
                public AjusteHecho quitarPropuesta(
                        SolicitudDeAjuste ajuste, String asignatura, String paralelo) {
                    exigir(ajuste);
                    return HECHO;
                }

                @Override
                public Ajustado<ActividadGuardada> asignarActividad(
                        SolicitudDeAjuste ajuste,
                        String carrera,
                        String docente,
                        String actividad,
                        BigDecimal horas,
                        String proyecto) {
                    exigir(ajuste);
                    return new Ajustado<>(actividad(carrera, null, horas), Optional.of(HECHO));
                }

                @Override
                public AjusteHecho quitarActividad(
                        SolicitudDeAjuste ajuste,
                        String carrera,
                        String docente,
                        String actividad,
                        String proyecto) {
                    exigir(ajuste);
                    return HECHO;
                }

                @Override
                public Ajustado<ActividadGuardada> confirmarHorasDeUnidad(
                        SolicitudDeAjuste ajuste,
                        String unidad,
                        String docente,
                        String actividad,
                        BigDecimal horas,
                        String proyecto) {
                    exigir(ajuste);
                    return new Ajustado<>(actividad(null, unidad, horas), Optional.of(HECHO));
                }

                @Override
                public AjusteHecho quitarHorasDeUnidad(
                        SolicitudDeAjuste ajuste,
                        String unidad,
                        String docente,
                        String actividad,
                        String proyecto) {
                    exigir(ajuste);
                    return HECHO;
                }

                @Override
                public Ajustado<EntradaDelPanel> justificar(
                        SolicitudDeAjuste ajuste, TipoDeInconsistencia tipo, String objeto) {
                    exigir(ajuste);
                    return new Ajustado<>(
                            new EntradaDelPanel(
                                    new InconsistenciaGlobal(
                                            tipo,
                                            Severidad.BLANDA,
                                            new ObjetoAfectado(
                                                    ObjetoAfectado.Clase.PARALELO,
                                                    objeto,
                                                    "Programación · A"),
                                            DatosDeLaInconsistencia.lista(List.of("PEREZ LUIS"))),
                                    Optional.of(
                                            new JustificacionDeInconsistencia(
                                                    tipo,
                                                    objeto,
                                                    ajuste.motivo(),
                                                    ajuste.quien(),
                                                    MOMENTO))),
                            Optional.of(HECHO));
                }

                @Override
                public AjustesDeLaVersion ajustes(String periodo) {
                    return new AjustesDeLaVersion(
                            3,
                            Optional.of(MotivoDeVersion.AJUSTE),
                            List.of(
                                    new Ajuste(
                                            ID,
                                            TipoDeAjuste.PROPUESTA_GUARDADA,
                                            "TDS",
                                            null,
                                            "0109990010",
                                            Map.of("asignatura", "POO-204", "paralelo", "A"),
                                            Map.of("docente", "0109990234"),
                                            Map.of("docente", "0109990010"),
                                            new MotivoDelAjuste(MOTIVO),
                                            "vicerrectorado.demo",
                                            MOMENTO)));
                }
            };
        }
    }
}
