package ec.mdd.generacion.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.jayway.jsonpath.JsonPath;
import ec.mdd.generacion.dominio.ActividadCongelada;
import ec.mdd.generacion.dominio.AsignaturaCongelada;
import ec.mdd.generacion.dominio.CargaCongelada;
import ec.mdd.generacion.dominio.CargaDeDocente;
import ec.mdd.generacion.dominio.CargaDocenteDelPeriodo;
import ec.mdd.generacion.dominio.CargaHoraria;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.DatosDeLaInconsistencia;
import ec.mdd.generacion.dominio.Dedicacion;
import ec.mdd.generacion.dominio.DocenteDeLaVersion;
import ec.mdd.generacion.dominio.EntradaDelPanel;
import ec.mdd.generacion.dominio.HorasEnCarrera;
import ec.mdd.generacion.dominio.InconsistenciaGlobal;
import ec.mdd.generacion.dominio.InconsistenciasAlCongelar;
import ec.mdd.generacion.dominio.InconsistenciasPorCarrera;
import ec.mdd.generacion.dominio.JustificacionDeInconsistencia;
import ec.mdd.generacion.dominio.ObjetoAfectado;
import ec.mdd.generacion.dominio.PanelDeInconsistencias;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.dominio.TipoDeIdentificacion;
import ec.mdd.generacion.dominio.TipoDeInconsistencia;
import ec.mdd.generacion.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.generacion.puertos.entrada.ConsultarContenidoCongelado;
import ec.mdd.generacion.puertos.entrada.ConsultarInconsistenciasPorCarrera;
import ec.mdd.generacion.puertos.entrada.ConsultarPanel;
import ec.mdd.generacion.puertos.entrada.PeriodoNoEncontrado;
import ec.mdd.generacion.puertos.entrada.PeriodoSinAbrir;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** Las consultas internas del contenido congelado cumplen su contrato (F20-H01, ADR-023). */
@WebMvcTest(InternoGeneracionControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({InternoGeneracionContratoTest.Dobles.class, ErroresGeneracion.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class InternoGeneracionContratoTest {

    private static final String CARGAS = "/interno/generacion/periodos/%s/versiones/%s/cargas";
    private static final String CONTENIDO =
            "/interno/generacion/periodos/%s/versiones/%s/contenido";
    private static final String HASH = "a".repeat(64);
    private static final String ABIERTAS =
            "/interno/generacion/periodos/%s/inconsistencias/abiertas";
    private static final String POR_CARRERA =
            "/interno/generacion/periodos/%s/inconsistencias/por-carrera";
    private static final String CARGA = "/interno/generacion/periodos/%s/carga-docente";
    private static final String ANA = "0109990010";

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("generacion");

    @Autowired private MockMvc mvc;

    @Test
    void dadaUnaVersionCongelada_cuandoUnProcesoPideSusCargas_entonces200ConLosDocentesYSusHoras()
            throws Exception {
        MvcResult resultado = pedir(CARGAS.formatted("2026-I", 1), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"hash\":\""
                                + HASH
                                + "\",\"docentes\":[{\"identificacion\":\"0109990010\","
                                + "\"nombre\":\"PEREZ ANA\",\"horas\":"
                                + "{\"clase\":8.00,\"otrasDocencia\":0,\"investigacion\":2.50,"
                                + "\"vinculacion\":0,\"gestion\":0},\"dedicacion\":\"TC\"},"
                                + "{\"identificacion\":\"0109990020\",\"nombre\":\"VEGA LUIS\","
                                + "\"horas\":{\"clase\":0,\"otrasDocencia\":0,"
                                + "\"investigacion\":0,\"vinculacion\":0,\"gestion\":3}}]}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnDocente_cuandoUnProcesoPideSuCarga_entonces200ConSusAsignacionesYSuCarga()
            throws Exception {
        MvcResult resultado = pedir(CARGAS.formatted("2026-I", 1) + "/" + ANA, deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"hash\":\""
                                + HASH
                                + "\",\"docente\":{\"identificacion\":\"0109990010\","
                                + "\"nombre\":\"PEREZ ANA\",\"dedicacion\":\"TC\","
                                + "\"horasContratadas\":40,\"tipoIdentificacion\":\"CEDULA\"},\"asignaturas\":[{\"codigo\":"
                                + "\"BD-301\",\"nombre\":\"Bases de datos\",\"paralelo\":\"A\","
                                + "\"carrera\":\"TDS\",\"nombreCarrera\":\"Software\","
                                + "\"horas\":8.00}],\"actividades\":[{\"codigo\":\"141-a\","
                                + "\"nombre\":\"Proyecto\",\"componente\":\"INVESTIGACION\","
                                + "\"horas\":2.50,\"carrera\":\"TDS\","
                                + "\"nombreProyecto\":\"Suelos\",\"proyecto\":\"INV-01\"}],"
                                + "\"horas\":"
                                + "{\"clase\":8.00,\"otrasDocencia\":0,\"investigacion\":2.50,"
                                + "\"vinculacion\":0,\"gestion\":0}}");
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaVersionCongelada_cuandoUnProcesoPideSuContenido_entonces200ConCadaCargaCompleta()
            throws Exception {
        MvcResult resultado = pedir(CONTENIDO.formatted("2026-I", 1), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        String cuerpo = resultado.getResponse().getContentAsString();
        assertThat(cuerpo)
                .startsWith("{\"hash\":\"" + HASH + "\",\"cargas\":[{\"hash\":\"" + HASH + "\"")
                .contains("\"identificacion\":\"0109990010\"", "\"codigo\":\"BD-301\"")
                .contains("\"identificacion\":\"0109990020\",\"nombre\":\"VEGA LUIS\"}");
        // Sin tipo de identificación: no estaba activo al congelar (D-119).
        assertThat(cuerpo.split("tipoIdentificacion", -1)).hasSize(2);
        // F19-H02 (D-120): las inconsistencias abiertas fijadas al congelar.
        assertThat(cuerpo).endsWith(",\"inconsistenciasAbiertas\":{\"duras\":1,\"blandas\":2}}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnContenidoSinInconsistenciasRegistradas_cuandoUnProcesoLoPide_entoncesSinElCampo()
            throws Exception {
        MvcResult resultado = pedir(CONTENIDO.formatted("2026-I", 3), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .doesNotContain("inconsistenciasAbiertas");
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaVersionSinCongelar_cuandoUnProcesoPideSuContenido_entonces404() throws Exception {
        MvcResult resultado = pedir(CONTENIDO.formatted("2026-I", 2), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(404);
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaVersionSinCongelarOUnDocenteAusente_cuandoUnProcesoPide_entonces404()
            throws Exception {
        MvcResult sinVersion = pedir(CARGAS.formatted("2026-I", 2), deProceso());
        MvcResult sinDocente = pedir(CARGAS.formatted("2026-I", 1) + "/0109990099", deProceso());

        assertThat(sinVersion.getResponse().getStatus()).isEqualTo(404);
        assertThat(sinDocente.getResponse().getStatus()).isEqualTo(404);
        contrato.validar(sinVersion);
        contrato.validar(sinDocente);
    }

    @Test
    void dadosUnaRutaInvalidaOUnTokenDeUsuario_cuandoSePide_entonces400O403() throws Exception {
        MvcResult invalida = pedir(CARGAS.formatted("2026-I", 0), deProceso());
        MvcResult deUsuario = pedir(CARGAS.formatted("2026-I", 1), jwt());

        assertThat(invalida.getResponse().getStatus()).isEqualTo(400);
        assertThat(deUsuario.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(invalida);
        contrato.validar(deUsuario);
    }

    @Test
    void dadoUnPanelConDurasYBlandas_cuandoUnProcesoPideLasAbiertas_entoncesDaSoloLaCuenta()
            throws Exception {
        MvcResult resultado = pedir(ABIERTAS.formatted("2026-I"), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-I\",\"creado\":true,"
                                + "\"abiertas\":{\"duras\":1,\"blandas\":1},\"version\":3}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoUnProcesoPideLasAbiertas_entoncesCreadoFalso()
            throws Exception {
        MvcResult resultado = pedir(ABIERTAS.formatted("2026-II"), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo("{\"periodo\":\"2026-II\",\"creado\":false}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoQueNoExiste_cuandoUnProcesoPideLasAbiertas_entonces404() throws Exception {
        MvcResult resultado = pedir(ABIERTAS.formatted("2030-I"), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(404);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("GENERACION_PERIODO_NO_ENCONTRADO");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnTokenDeUsuario_cuandoPideLasAbiertas_entonces403() throws Exception {
        MvcResult resultado =
                pedir(
                        ABIERTAS.formatted("2026-I"),
                        jwt().authorities(
                                        new SimpleGrantedAuthority(
                                                "PERMISO_CONSOLIDACION:LECTURA")));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPanelRepartido_cuandoUnProcesoPideLasDeCadaCarrera_entoncesSinCarreraSinElCampo()
            throws Exception {
        MvcResult resultado = pedir(POR_CARRERA.formatted("2026-I"), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-I\",\"creado\":true,\"carreras\":["
                                + "{\"duras\":2,\"blandas\":1,\"justificadas\":0,\"carrera\":\"TDS\"},"
                                + "{\"duras\":0,\"blandas\":1,\"justificadas\":1}],\"version\":3}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoUnProcesoPideLasDeCadaCarrera_entoncesCreadoFalso()
            throws Exception {
        MvcResult resultado = pedir(POR_CARRERA.formatted("2026-II"), deProceso());

        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo("{\"periodo\":\"2026-II\",\"creado\":false}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoQueNoExisteOUnTokenDeUsuario_cuandoPideLasDeCadaCarrera_entonces404O403()
            throws Exception {
        MvcResult noExiste = pedir(POR_CARRERA.formatted("2030-I"), deProceso());
        MvcResult deUsuario =
                pedir(
                        POR_CARRERA.formatted("2026-I"),
                        jwt().authorities(
                                        new SimpleGrantedAuthority(
                                                "PERMISO_CONSOLIDACION:LECTURA")));

        assertThat(noExiste.getResponse().getStatus()).isEqualTo(404);
        assertThat(deUsuario.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(noExiste);
        contrato.validar(deUsuario);
    }

    @Test
    void dadaUnaVersion_cuandoUnProcesoPideLaCargaDocente_entoncesCadaDocenteSinIdentificacion()
            throws Exception {
        MvcResult resultado = pedir(CARGA.formatted("2026-I"), deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        String cuerpo = resultado.getResponse().getContentAsString();
        assertThat(JsonPath.<Integer>read(cuerpo, "$.version")).isEqualTo(2);
        assertThat(JsonPath.<List<String>>read(cuerpo, "$.docentes[*].nombre"))
                .containsExactly("PEREZ ANA", "VEGA LUIS");
        // Ana está activa: su contrato, su límite y lo que le falta.
        assertThat(JsonPath.<String>read(cuerpo, "$.docentes[0].dedicacion")).isEqualTo("TC");
        assertThat(JsonPath.<String>read(cuerpo, "$.docentes[0].carreraBase")).isEqualTo("TDS");
        assertThat(JsonPath.<Double>read(cuerpo, "$.docentes[0].asignadas")).isEqualTo(30.5);
        assertThat(JsonPath.<Double>read(cuerpo, "$.docentes[0].faltan")).isEqualTo(9.5);
        assertThat(JsonPath.<List<String>>read(cuerpo, "$.docentes[0].clase[*].carrera"))
                .containsExactly("CON", "TDS");
        // Luis ya no está activo: sin contrato, ni lo que falta o sobra.
        assertThat(JsonPath.<Map<String, Object>>read(cuerpo, "$.docentes[1]"))
                .containsOnlyKeys("nombre", "asignadas", "clase", "noLectivas");
        assertThat(cuerpo).doesNotContain(ANA, "identificacion");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoUnProcesoPideLaCargaDocente_entoncesCreadoFalso()
            throws Exception {
        MvcResult resultado = pedir(CARGA.formatted("2026-II"), deProceso());

        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo("{\"periodo\":\"2026-II\",\"creado\":false}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoQueNoExisteOSinNormativa_cuandoSePideLaCargaDocente_entonces404O409()
            throws Exception {
        MvcResult noExiste = pedir(CARGA.formatted("2030-I"), deProceso());
        MvcResult sinNormativa = pedir(CARGA.formatted("2027-I"), deProceso());

        assertThat(noExiste.getResponse().getStatus()).isEqualTo(404);
        assertThat(noExiste.getResponse().getContentAsString())
                .contains("GENERACION_PERIODO_NO_ENCONTRADO");
        assertThat(sinNormativa.getResponse().getStatus()).isEqualTo(409);
        assertThat(sinNormativa.getResponse().getContentAsString())
                .contains("GENERACION_PERIODO_SIN_ABRIR");
        contrato.validar(noExiste);
        contrato.validar(sinNormativa);
    }

    @Test
    void dadoUnTokenDeUsuario_cuandoPideLaCargaDocente_entonces403() throws Exception {
        MvcResult resultado =
                pedir(
                        CARGA.formatted("2026-I"),
                        jwt().authorities(
                                        new SimpleGrantedAuthority(
                                                "PERMISO_DISTRIBUTIVO:LECTURA")));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
    }

    private MvcResult pedir(String ruta, JwtRequestPostProcessor token) throws Exception {
        return mvc.perform(get(ruta).with(token)).andReturn();
    }

    private static JwtRequestPostProcessor deProceso() {
        return jwt().jwt(token -> token.subject("proceso:salida"))
                .authorities(new SimpleGrantedAuthority("ROLE_PROCESO"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarCargaDocente consultarCargaDocente() {
            return periodo ->
                    switch (periodo) {
                        case "2026-I" ->
                                Optional.of(
                                        new CargaDocenteDelPeriodo(
                                                2,
                                                List.of(
                                                        new CargaDeDocente(
                                                                "PEREZ ANA",
                                                                Optional.of(
                                                                        new CargaDeDocente.Contrato(
                                                                                Dedicacion.TC,
                                                                                40,
                                                                                new BigDecimal(
                                                                                        "40"),
                                                                                "TDS")),
                                                                List.of(
                                                                        new HorasEnCarrera(
                                                                                "CON",
                                                                                new BigDecimal(
                                                                                        "4.5")),
                                                                        new HorasEnCarrera(
                                                                                "TDS",
                                                                                new BigDecimal(
                                                                                        "16"))),
                                                                new BigDecimal("10")),
                                                        new CargaDeDocente(
                                                                "VEGA LUIS",
                                                                Optional.empty(),
                                                                List.of(),
                                                                new BigDecimal("3")))));
                        case "2026-II" -> Optional.empty();
                        case "2027-I" -> throw new PeriodoSinAbrir();
                        default -> throw new PeriodoNoEncontrado();
                    };
        }

        @Bean
        ConsultarInconsistenciasPorCarrera consultarInconsistenciasPorCarrera() {
            return periodo ->
                    switch (periodo) {
                        case "2026-I" ->
                                Optional.of(
                                        new InconsistenciasPorCarrera(
                                                3,
                                                List.of(
                                                        new InconsistenciasPorCarrera.DeCarrera(
                                                                Optional.of("TDS"), 2, 1, 0),
                                                        new InconsistenciasPorCarrera.DeCarrera(
                                                                Optional.empty(), 0, 1, 1))));
                        case "2026-II" -> Optional.empty();
                        default -> throw new PeriodoNoEncontrado();
                    };
        }

        // Una dura, una blanda abierta y una blanda justificada: la justificada no cuenta.
        @Bean
        ConsultarPanel consultarPanel() {
            ObjetoAfectado objeto =
                    new ObjetoAfectado(ObjetoAfectado.Clase.DOCENTE, ANA, "PEREZ ANA");
            return periodo ->
                    switch (periodo) {
                        case "2026-I" ->
                                new PanelDeInconsistencias(
                                        periodo,
                                        true,
                                        Optional.of(UUID.randomUUID()),
                                        3,
                                        List.of(
                                                abierta(
                                                        TipoDeInconsistencia.SOBRECARGA,
                                                        Severidad.DURA,
                                                        objeto),
                                                abierta(
                                                        TipoDeInconsistencia.PROPORCION,
                                                        Severidad.BLANDA,
                                                        objeto),
                                                new EntradaDelPanel(
                                                        new InconsistenciaGlobal(
                                                                TipoDeInconsistencia.PROPORCION,
                                                                Severidad.BLANDA,
                                                                new ObjetoAfectado(
                                                                        ObjetoAfectado.Clase
                                                                                .DOCENTE,
                                                                        "0109990020",
                                                                        "VEGA LUIS"),
                                                                DatosDeLaInconsistencia.ninguno()),
                                                        Optional.of(
                                                                new JustificacionDeInconsistencia(
                                                                        TipoDeInconsistencia
                                                                                .PROPORCION,
                                                                        "0109990020",
                                                                        "Comisión de servicios",
                                                                        "consolidacion.demo",
                                                                        Instant.parse(
                                                                                "2026-12-03T15:00:00Z"))))));
                        case "2026-II" -> PanelDeInconsistencias.sinDistributivo(periodo, true);
                        default -> throw new PeriodoNoEncontrado();
                    };
        }

        private static EntradaDelPanel abierta(
                TipoDeInconsistencia tipo, Severidad severidad, ObjetoAfectado objeto) {
            return new EntradaDelPanel(
                    new InconsistenciaGlobal(
                            tipo, severidad, objeto, DatosDeLaInconsistencia.ninguno()),
                    Optional.empty());
        }

        @Bean
        ConsultarContenidoCongelado consultarContenidoCongelado() {
            CargaCongelada ana =
                    new CargaCongelada(
                            ANA,
                            "PEREZ ANA",
                            TipoDeIdentificacion.CEDULA,
                            Dedicacion.TC,
                            40,
                            List.of(
                                    new AsignaturaCongelada(
                                            "BD-301",
                                            "Bases de datos",
                                            "A",
                                            "TDS",
                                            "Software",
                                            new BigDecimal("8.00"))),
                            List.of(
                                    new ActividadCongelada(
                                            "141-a",
                                            "Proyecto",
                                            Componente.INVESTIGACION,
                                            "TDS",
                                            "INV-01",
                                            "Suelos",
                                            new BigDecimal("2.50"))),
                            new CargaHoraria(
                                    new BigDecimal("8.00"),
                                    BigDecimal.ZERO,
                                    new BigDecimal("2.50"),
                                    BigDecimal.ZERO,
                                    BigDecimal.ZERO));
            return new ConsultarContenidoCongelado() {
                @Override
                public Optional<CargasCongeladas> cargas(String periodo, int version) {
                    return version == 1
                            ? Optional.of(
                                    new CargasCongeladas(
                                            HASH,
                                            List.of(
                                                    DocenteDeLaVersion.de(ana),
                                                    // Sin dedicación: no estaba activo al congelar.
                                                    new DocenteDeLaVersion(
                                                            "0109990020",
                                                            "VEGA LUIS",
                                                            null,
                                                            new CargaHoraria(
                                                                    BigDecimal.ZERO,
                                                                    BigDecimal.ZERO,
                                                                    BigDecimal.ZERO,
                                                                    BigDecimal.ZERO,
                                                                    new BigDecimal("3"))))))
                            : Optional.empty();
                }

                @Override
                public Optional<ContenidoCompleto> contenido(String periodo, int version) {
                    CargaCongelada luis =
                            new CargaCongelada(
                                    "0109990020",
                                    "VEGA LUIS",
                                    null,
                                    null,
                                    null,
                                    List.of(),
                                    List.of(),
                                    new CargaHoraria(
                                            BigDecimal.ZERO,
                                            BigDecimal.ZERO,
                                            BigDecimal.ZERO,
                                            BigDecimal.ZERO,
                                            BigDecimal.ZERO));
                    return switch (version) {
                        case 1 ->
                                Optional.of(
                                        new ContenidoCompleto(
                                                HASH,
                                                List.of(ana, luis),
                                                Optional.of(new InconsistenciasAlCongelar(1, 2))));
                        case 3 -> Optional.of(new ContenidoCompleto(HASH, List.of(ana)));
                        default -> Optional.empty();
                    };
                }

                @Override
                public Optional<CargaDeLaVersion> carga(
                        String periodo, int version, String docente) {
                    return version == 1 && ANA.equals(docente)
                            ? Optional.of(new CargaDeLaVersion(HASH, ana))
                            : Optional.empty();
                }
            };
        }
    }
}
