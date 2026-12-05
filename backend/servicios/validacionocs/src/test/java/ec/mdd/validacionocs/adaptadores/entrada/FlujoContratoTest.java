package ec.mdd.validacionocs.adaptadores.entrada;

import static ec.mdd.validacionocs.adaptadores.entrada.FlujoEnMemoria.CERRADO;
import static ec.mdd.validacionocs.adaptadores.entrada.FlujoEnMemoria.CON_UNIDADES;
import static ec.mdd.validacionocs.adaptadores.entrada.FlujoEnMemoria.DS;
import static ec.mdd.validacionocs.adaptadores.entrada.FlujoEnMemoria.PERIODO;
import static ec.mdd.validacionocs.adaptadores.entrada.FlujoEnMemoria.SIN_DISTRIBUTIVO;
import static ec.mdd.validacionocs.adaptadores.entrada.FlujoEnMemoria.TDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import ec.mdd.validacionocs.aplicacion.FlujoDelDistributivoServicio;
import ec.mdd.validacionocs.dominio.CondicionesDeRevision;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * El flujo del distributivo cumple {@code contratos/validacionocs/openapi.yaml} (F12-H02,
 * contracts/validacionocs.md): las tres operaciones con el servicio real y sus puertos en memoria,
 * sus errores, y el 403 de los roles de la matriz D-16 que no son el de la etapa (SC-002).
 */
@WebMvcTest(FlujoControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({FlujoContratoTest.Dobles.class, ErroresValidacionocs.class, ErroresEntreProcesos.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class FlujoContratoTest {

    private static final String FLUJO = "/api/validacionocs/periodos/%s/flujo";
    private static final String ENVIO = "/api/validacionocs/periodos/%s/parciales/%s/envio";
    private static final String AVANCE = "/api/validacionocs/periodos/%s/avance";
    private static final String REVISION = "/api/validacionocs/periodos/%s/revision";
    private static final String DEVOLUCION = "/api/validacionocs/periodos/%s/devolucion";
    private static final String APROBACION = "/api/validacionocs/periodos/%s/aprobacion";
    private static final String DEVOLUCION_DE_REVISION =
            "/api/validacionocs/periodos/%s/devolucion-de-revision";
    private static final String OBSERVACION_DE_REVISION = "Rehaz la justificación de Software.";
    private static final String OBSERVACION = "Faltan docentes en primer nivel.";
    private static final String RESPONSABLE = "RESPONSABLE_CONSOLIDACION";
    private static final String HUELLA = "c".repeat(64);
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Map<String, List<String>> MATRIZ = matrizD16();
    private static final FlujoEnMemoria MEMORIA = new FlujoEnMemoria();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("validacionocs");

    @Autowired private MockMvc mvc;
    @Autowired private JwtAuthenticationConverter conversor;

    @BeforeEach
    void reiniciar() {
        MEMORIA.reiniciar();
    }

    @Test
    void dadoElVicerrector_cuandoConsulta_entonces200EnBorradorCarreraSegunElContrato()
            throws Exception {
        MvcResult resultado = pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("etapa").asString()).isEqualTo("BORRADOR_CARRERA");
        assertThat(cuerpo.get("nombreDeEtapa").asString()).isEqualTo("Propuesta de carrera");
        assertThat(cuerpo.get("parciales")).hasSize(2);
        assertThat(cuerpo.get("acciones")).isEmpty();
        contrato.validar(resultado);
    }

    // F12-H03, D-114: el plazo de la etapa actual y las etapas activas, según el contrato.
    @Test
    void dadoElDistributivoEnBorradorCarrera_cuandoSeConsulta_entoncesTraeSuPlazoYSusEtapas()
            throws Exception {
        MvcResult resultado = pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null);

        JsonNode cuerpo = cuerpo(resultado);
        JsonNode plazo = cuerpo.get("plazo");
        assertThat(plazo.get("etapa").asString()).isEqualTo("BORRADOR_CARRERA");
        assertThat(plazo.get("dias").asInt()).isEqualTo(15);
        assertThat(plazo.get("fechaLimite").asString()).isEqualTo("2026-11-16");
        assertThat(plazo.get("estado").asString()).isEqualTo("A_TIEMPO");
        assertThat(plazo.get("diasRestantes").asInt()).isPositive();
        JsonNode etapas = cuerpo.get("etapas");
        assertThat(etapas).hasSize(7);
        assertThat(etapas.get(0).get("etapa").asString()).isEqualTo("BORRADOR_CARRERA");
        assertThat(etapas.get(0).get("actual").asBoolean()).isTrue();
        assertThat(etapas.get(0).get("plazoDias").asInt()).isEqualTo(15);
        assertThat(etapas.get(6).get("etapa").asString()).isEqualTo("PUBLICADO");
        assertThat(etapas.get(6).has("plazoDias")).isFalse();
        contrato.validar(resultado);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "PERMISO_DISTRIBUTIVO:LECTURA",
                "PERMISO_OFERTA:LECTURA",
                "PERMISO_PROYECTOS:LECTURA"
            })
    void dadoCadaPermisoDeLectura_cuandoConsulta_entonces200(String permiso) throws Exception {
        MvcResult resultado =
                mvc.perform(
                                get(FLUJO.formatted(PERIODO))
                                        .with(
                                                jwt().authorities(
                                                                new SimpleGrantedAuthority(
                                                                        permiso))))
                        .andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void dadoSinNingunoDeLosTresPermisos_cuandoConsulta_entonces403() throws Exception {
        MvcResult resultado =
                mvc.perform(
                                get(FLUJO.formatted(PERIODO))
                                        .with(
                                                jwt().authorities(
                                                                new SimpleGrantedAuthority(
                                                                        "PERMISO_CARGAS:LECTURA"))))
                        .andReturn();

        assertCodigo(resultado, 403, "SEGURIDAD_ACCESO_NO_AUTORIZADO");
    }

    @Test
    void dadoElCoordinador_cuandoEnviaSuParcial_entonces200EnviadoConSuTransicion()
            throws Exception {
        MvcResult resultado = enviar(PERIODO, DS, DS);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("parciales").get(0).get("carrera").asString()).isEqualTo(DS);
        assertThat(cuerpo.get("parciales").get(0).get("enviado").asBoolean()).isTrue();
        assertThat(cuerpo.get("parciales").get(0).get("enviadoPor").asString())
                .isEqualTo("coordinacion.demo");
        // F09-H01, D-126: el id del último envío, el de su PDF en Firma.
        JsonNode ultimo = cuerpo.get("parciales").get(0).get("ultimoEnvio");
        assertThat(ultimo.get("id").asString()).matches("^[0-9a-f-]{36}$");
        assertThat(ultimo.get("conPdf").asBoolean()).isTrue();
        assertThat(cuerpo.get("parciales").get(1).has("ultimoEnvio")).isFalse();
        JsonNode transicion = cuerpo.get("transiciones").get(0);
        assertThat(transicion.get("tipo").asString()).isEqualTo("ENVIO_PARCIAL");
        assertThat(transicion.get("hash").asString()).matches("^[0-9a-f]{64}$");
        contrato.validar(resultado);
    }

    @Test
    void dadoElUltimoParcial_cuandoSeEnvia_entoncesLaRespuestaYaEstaEnLaSiguienteEtapa()
            throws Exception {
        enviar(PERIODO, DS, DS);

        MvcResult resultado = enviar(PERIODO, TDS, TDS);

        assertThat(cuerpo(resultado).get("etapa").asString()).isEqualTo("EN_CONSOLIDACION");
        assertThat(cuerpo(resultado).get("transiciones")).hasSize(3);
        contrato.validar(resultado);
    }

    @Test
    void dadoUnParcialYaEnviado_cuandoSeEnviaOtraVez_entonces409() throws Exception {
        enviar(PERIODO, DS, DS);

        assertCodigo(enviar(PERIODO, DS, DS), 409, "VALIDACIONOCS_PARCIAL_YA_ENVIADO");
    }

    @Test
    void dadoElParcialDeOtraCarrera_cuandoSeEnvia_entonces403ComoSinPermiso() throws Exception {
        MvcResult resultado = enviar(PERIODO, TDS, DS);

        assertCodigo(resultado, 403, "SEGURIDAD_ACCESO_NO_AUTORIZADO");
        assertThat(resultado.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .doesNotContain(TDS)
                .doesNotContain("COORDINADOR");
    }

    @Test
    void dadoUnCoordinadorSinCarrera_cuandoEnvia_entonces403CarreraSinIndicar() throws Exception {
        assertCodigo(enviar(PERIODO, DS, null), 403, "COMUN_CARRERA_SIN_INDICAR");
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeEnviaOConsulta_entonces404() throws Exception {
        assertCodigo(enviar(SIN_DISTRIBUTIVO, DS, DS), 404, "VALIDACIONOCS_SIN_DISTRIBUTIVO");
        assertCodigo(
                pedir(get(FLUJO.formatted(SIN_DISTRIBUTIVO)), "VICERRECTOR", null),
                404,
                "VALIDACIONOCS_SIN_DISTRIBUTIVO");
    }

    @Test
    void dadaUnaCarreraSinParcial_cuandoSeEnvia_entonces404ParcialNoEncontrado() throws Exception {
        assertCodigo(
                enviar(PERIODO, "550732E01-D-0301", "550732E01-D-0301"),
                404,
                "VALIDACIONOCS_PARCIAL_NO_ENCONTRADO");
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeEnvia_entonces409PeriodoCerrado() throws Exception {
        assertCodigo(enviar(CERRADO, DS, DS), 409, "VALIDACIONOCS_PERIODO_CERRADO");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ds-minusculas", "CON ESPACIO", "123456789012345678901"})
    void dadaUnaCarreraInvalida_cuandoSeEnvia_entonces400(String carrera) throws Exception {
        assertCodigo(enviar(PERIODO, carrera, DS), 400, "COMUN_SOLICITUD_INVALIDA");
    }

    @Test
    void dadoBorradorCarrera_cuandoSeUsaElAvanceGenerico_entonces409OperacionPropia()
            throws Exception {
        assertCodigo(
                pedir(post(AVANCE.formatted(PERIODO)), "COORDINADOR_CARRERA", DS),
                409,
                "VALIDACIONOCS_ETAPA_CON_OPERACION_PROPIA");
    }

    @Test
    void dadoBorradorUnidades_cuandoElGestorAvanza_entonces200EnConsolidacion() throws Exception {
        enviar(CON_UNIDADES, DS, DS);

        MvcResult resultado = pedir(post(AVANCE.formatted(CON_UNIDADES)), "GESTOR_UNIDAD", null);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(cuerpo(resultado).get("etapa").asString()).isEqualTo("EN_CONSOLIDACION");
        contrato.validar(resultado);
    }

    // Enviar a revisión (F10-H03, contracts/validacionocs.md).

    @Test
    void dadoUnConsolidadoListo_cuandoElResponsableLoEnvia_entonces200EnRevisionSegunElContrato()
            throws Exception {
        enConsolidacion(PERIODO);

        MvcResult resultado = revisar(PERIODO, RESPONSABLE);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("etapa").asString()).isEqualTo("EN_REVISION_VRA");
        JsonNode paso = cuerpo.get("transiciones").get(3);
        assertThat(paso.get("desde").asString()).isEqualTo("EN_CONSOLIDACION");
        assertThat(paso.get("hacia").asString()).isEqualTo("EN_REVISION_VRA");
        assertThat(paso.get("quien").asString()).isEqualTo("responsable_consolidacion.demo");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoInvalido_cuandoSeEnviaARevision_entonces400ConSuDetalle() throws Exception {
        MvcResult resultado = revisar("2026 I!", RESPONSABLE);

        assertCodigo(resultado, 400, "COMUN_SOLICITUD_INVALIDA");
        assertThat(cuerpo(resultado).get("detalles")).isNotEmpty();
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeEnviaARevision_entonces404() throws Exception {
        assertCodigo(revisar(SIN_DISTRIBUTIVO, RESPONSABLE), 404, "VALIDACIONOCS_SIN_DISTRIBUTIVO");
    }

    // US2 (T010): el número de abiertas en el detalle.
    @Test
    void dadasInconsistenciasAbiertas_cuandoSeEnviaARevision_entonces409ConCuantasQuedan()
            throws Exception {
        enConsolidacion(PERIODO);
        MEMORIA.condiciones(new CondicionesDeRevision(true, false, Optional.of(HUELLA), 2, 1));

        MvcResult resultado = revisar(PERIODO, RESPONSABLE);

        assertCodigo(resultado, 409, "VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS");
        JsonNode detalle = cuerpo(resultado).get("detalles").get(0);
        assertThat(detalle.get("campo").asString()).isEqualTo("inconsistencias");
        assertThat(detalle.get("descripcion").asString())
                .isEqualTo("Quedan 3: 2 duras y 1 blanda sin justificar.");
        contrato.validar(resultado);

        MEMORIA.condiciones(new CondicionesDeRevision(true, false, Optional.of(HUELLA), 1, 0));
        assertThat(
                        cuerpo(revisar(PERIODO, RESPONSABLE))
                                .get("detalles")
                                .get(0)
                                .get("descripcion")
                                .asString())
                .isEqualTo("Queda 1: 1 dura y 0 blandas sin justificar.");
    }

    // US3 (T012): cada falta con su código.
    @Test
    void dadaCadaFalta_cuandoSeEnviaARevision_entonces409ConSuCodigo() throws Exception {
        enConsolidacion(PERIODO);
        MEMORIA.condiciones(new CondicionesDeRevision(false, false, Optional.empty(), 0, 0));
        assertCodigo(revisar(PERIODO, RESPONSABLE), 409, "VALIDACIONOCS_SIN_CONSOLIDAR");
        MEMORIA.condiciones(new CondicionesDeRevision(true, true, Optional.of(HUELLA), 0, 0));
        assertCodigo(
                revisar(PERIODO, RESPONSABLE), 409, "VALIDACIONOCS_CONSOLIDADO_DESACTUALIZADO");
        MEMORIA.condiciones(new CondicionesDeRevision(true, false, Optional.empty(), 0, 0));
        assertCodigo(revisar(PERIODO, RESPONSABLE), 409, "VALIDACIONOCS_SIN_INFORME");
        assertThat(
                        cuerpo(pedir(get(FLUJO.formatted(PERIODO)), RESPONSABLE, null))
                                .get("etapa")
                                .asString())
                .isEqualTo("EN_CONSOLIDACION");
    }

    @Test
    void dadoElDistributivoFueraDeConsolidacion_cuandoSeEnviaARevision_entonces409Etapa()
            throws Exception {
        assertCodigo(revisar(PERIODO, RESPONSABLE), 409, "VALIDACIONOCS_ETAPA_NO_ADMITE_REVISION");
        enConsolidacion(PERIODO);
        revisar(PERIODO, RESPONSABLE);
        assertCodigo(revisar(PERIODO, RESPONSABLE), 409, "VALIDACIONOCS_ETAPA_NO_ADMITE_REVISION");
    }

    @Test
    void dadoUnParcialPendienteEnConsolidacion_cuandoSeEnviaARevision_entonces409Pendientes()
            throws Exception {
        enConsolidacion(PERIODO);
        MEMORIA.agregarParcial(PERIODO, "550732E01-D-0301");

        assertCodigo(revisar(PERIODO, RESPONSABLE), 409, "VALIDACIONOCS_PARCIALES_PENDIENTES");
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeEnviaARevision_entonces409PeriodoCerrado() throws Exception {
        assertCodigo(revisar(CERRADO, RESPONSABLE), 409, "VALIDACIONOCS_PERIODO_CERRADO");
    }

    // US4 (T014): los 9 roles que no son el Responsable reciben 403; él, 200; y la acción.
    @Test
    void dadosLosRolesQueNoSonElDeConsolidacion_cuandoEnvianARevision_entonces403YElSuyo200()
            throws Exception {
        List<String> fallas = new ArrayList<>();
        String cuerpoDel403 = null;
        for (String rol : MATRIZ.keySet()) {
            MEMORIA.reiniciar();
            enConsolidacion(PERIODO);
            MvcResult resultado = revisar(PERIODO, rol);
            int esperado = rol.equals(RESPONSABLE) ? 200 : 403;
            if (resultado.getResponse().getStatus() != esperado) {
                fallas.add(rol + ": " + resultado.getResponse().getStatus());
            } else if (esperado == 403) {
                String cuerpo = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
                assertThat(cuerpo).doesNotContain("RESPONSABLE_CONSOLIDACION");
                assertThat(cuerpo(resultado).get("codigo").asString())
                        .isEqualTo("SEGURIDAD_ACCESO_NO_AUTORIZADO");
                if (cuerpoDel403 == null) {
                    cuerpoDel403 = cuerpo;
                }
                assertThat(cuerpo).isEqualTo(cuerpoDel403);
            }
        }
        assertThat(fallas).isEmpty();
    }

    @Test
    void dadoEnConsolidacion_cuandoConsultan_entoncesSoloElResponsableVeEnviarARevision()
            throws Exception {
        enConsolidacion(PERIODO);

        assertThat(cuerpo(pedir(get(FLUJO.formatted(PERIODO)), RESPONSABLE, null)).get("acciones"))
                .extracting(JsonNode::asString)
                .containsExactly("ENVIAR_A_REVISION", "DEVOLVER_PARCIALES");
        assertThat(
                        cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null))
                                .get("acciones"))
                .isEmpty();
    }

    private void enConsolidacion(String periodo) throws Exception {
        enviar(periodo, DS, DS);
        enviar(periodo, TDS, TDS);
    }

    private MvcResult revisar(String periodo, String rol) throws Exception {
        return pedir(post(REVISION.formatted(periodo)), rol, null);
    }

    // Aprobar el contenido (F13-H01, contracts/validacionocs.md).

    @Test
    void
            dadoElDistributivoEnRevision_cuandoElVicerrectorAprueba_entonces200CongeladoSegunElContrato()
                    throws Exception {
        enRevision(PERIODO);

        MvcResult resultado = aprobar(PERIODO, "VICERRECTOR");

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("etapa").asString()).isEqualTo("CONGELADO_EN_FIRMA");
        JsonNode congelacion = cuerpo.get("congelacion");
        assertThat(congelacion.get("version").asInt()).isEqualTo(1);
        assertThat(congelacion.get("hash").asString()).isEqualTo("b".repeat(64));
        assertThat(congelacion.get("quien").asString()).isEqualTo("vicerrector.demo");
        assertThat(cuerpo.get("acciones")).isEmpty();
        contrato.validar(resultado);
    }

    @Test
    void dadoElDistributivoEnRevision_cuandoConsultan_entoncesSoloElVicerrectorVeAprobar()
            throws Exception {
        enRevision(PERIODO);

        MvcResult vicerrector = pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null);
        assertThat(cuerpo(vicerrector).get("acciones"))
                .extracting(JsonNode::asString)
                .containsExactly("APROBAR_CONTENIDO", "AJUSTAR", "DEVOLVER_CONSOLIDADO");
        assertThat(cuerpo(vicerrector).has("congelacion")).isFalse();
        contrato.validar(vicerrector);
        assertThat(cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "RECTOR", null)).get("acciones"))
                .isEmpty();
    }

    // F11-H01, D-127: MD-07 otra vez al aprobar, con cuántas quedan.
    @Test
    void dadasInconsistenciasAbiertas_cuandoSeAprueba_entonces409ConCuantasQuedan()
            throws Exception {
        enRevision(PERIODO);
        MEMORIA.condiciones(new CondicionesDeRevision(true, false, Optional.of(HUELLA), 0, 2));

        MvcResult resultado = aprobar(PERIODO, "VICERRECTOR");

        assertCodigo(resultado, 409, "VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS");
        JsonNode detalle = cuerpo(resultado).get("detalles").get(0);
        assertThat(detalle.get("campo").asString()).isEqualTo("inconsistencias");
        contrato.validar(resultado);
        MEMORIA.condiciones(new CondicionesDeRevision(true, false, Optional.of(HUELLA), 0, 0));
    }

    @Test
    void dadoElDistributivoFueraDeRevision_cuandoSeAprueba_entonces409Etapa() throws Exception {
        enConsolidacion(PERIODO);
        assertCodigo(
                aprobar(PERIODO, "VICERRECTOR"), 409, "VALIDACIONOCS_ETAPA_NO_ADMITE_APROBACION");
        revisar(PERIODO, RESPONSABLE);
        aprobar(PERIODO, "VICERRECTOR");
        assertCodigo(
                aprobar(PERIODO, "VICERRECTOR"), 409, "VALIDACIONOCS_ETAPA_NO_ADMITE_APROBACION");
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeAprueba_entonces404() throws Exception {
        assertCodigo(aprobar("2027-I", "VICERRECTOR"), 404, "VALIDACIONOCS_SIN_DISTRIBUTIVO");
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeAprueba_entonces409PeriodoCerrado() throws Exception {
        assertCodigo(aprobar(CERRADO, "VICERRECTOR"), 409, "VALIDACIONOCS_PERIODO_CERRADO");
    }

    @Test
    void dadoUnPeriodoInvalido_cuandoSeAprueba_entonces400() throws Exception {
        assertCodigo(aprobar("2026 I!", "VICERRECTOR"), 400, "COMUN_SOLICITUD_INVALIDA");
    }

    // FR-005: el Rector tiene el permiso pero no el rol de la etapa; los demás, ni el permiso.
    @Test
    void dadosLosRolesQueNoSonElDeRevision_cuandoAprueban_entonces403YElVicerrector200()
            throws Exception {
        List<String> fallas = new ArrayList<>();
        for (String rol : MATRIZ.keySet()) {
            MEMORIA.reiniciar();
            enRevision(PERIODO);
            MvcResult resultado = aprobar(PERIODO, rol);
            int esperado = rol.equals("VICERRECTOR") ? 200 : 403;
            if (resultado.getResponse().getStatus() != esperado) {
                fallas.add(rol + ": " + resultado.getResponse().getStatus());
            } else if (esperado == 403) {
                assertThat(cuerpo(resultado).get("codigo").asString())
                        .isEqualTo("SEGURIDAD_ACCESO_NO_AUTORIZADO");
                assertThat(etapa(PERIODO)).isEqualTo("EN_REVISION_VRA");
            }
        }
        assertThat(fallas).isEmpty();
    }

    // El rechazo en firma (F14-H04, contracts/validacionocs.md).

    @Test
    void dadoUnRechazoEnFirma_cuandoElVicerrectorConsulta_entoncesVeElRechazoYNoAprobar()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.rechazarEnFirma(PERIODO);

        MvcResult resultado = pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null);

        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("etapa").asString()).isEqualTo("EN_REVISION_VRA");
        JsonNode rechazo = cuerpo.get("rechazoEnFirma");
        assertThat(rechazo.get("orden").asInt()).isEqualTo(3);
        assertThat(rechazo.get("rol").asString()).isEqualTo("RECTOR");
        assertThat(rechazo.get("por").asString()).isEqualTo("rectorado.demo");
        assertThat(rechazo.get("observacion").asString())
                .isEqualTo("Falta la carga de un docente de Software.");
        assertThat(rechazo.get("versionAnulada").asInt()).isEqualTo(1);
        assertThat(rechazo.has("versionNueva")).isFalse();
        assertThat(cuerpo.get("acciones")).isEmpty();
        JsonNode transiciones = cuerpo.get("transiciones");
        JsonNode ultima = transiciones.get(transiciones.size() - 1);
        assertThat(ultima.get("tipo").asString()).isEqualTo("RECHAZO_EN_FIRMA");
        assertThat(ultima.get("quien").asString()).isEqualTo("sistema");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnRechazoEnFirma_cuandoElVicerrectorApruebaOtraVez_entonces409VersionNueva()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.rechazarEnFirma(PERIODO);

        MvcResult resultado = aprobar(PERIODO, "VICERRECTOR");

        assertCodigo(resultado, 409, "VALIDACIONOCS_REQUIERE_VERSION_NUEVA");
        assertThat(etapa(PERIODO)).isEqualTo("EN_REVISION_VRA");
        contrato.validar(resultado);
    }

    // La versión nueva tras el rechazo (F12-H04, contracts/validacionocs.md).

    @Test
    void dadaLaVersionNueva_cuandoElVicerrectorConsulta_entoncesVeLasDosVersionesYPuedeAprobar()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.rechazarEnFirma(PERIODO);
        MEMORIA.versionNueva(PERIODO);

        MvcResult resultado = pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null);

        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("etapa").asString()).isEqualTo("EN_REVISION_VRA");
        JsonNode rechazo = cuerpo.get("rechazoEnFirma");
        assertThat(rechazo.get("versionAnulada").asInt()).isEqualTo(1);
        assertThat(rechazo.get("versionNueva").asInt()).isEqualTo(2);
        assertThat(rechazo.get("observacion").asString())
                .isEqualTo("Falta la carga de un docente de Software.");
        assertThat(cuerpo.get("acciones"))
                .extracting(JsonNode::asString)
                .containsExactly("APROBAR_CONTENIDO", "AJUSTAR", "DEVOLVER_CONSOLIDADO");
        JsonNode transiciones = cuerpo.get("transiciones");
        JsonNode ultima = transiciones.get(transiciones.size() - 1);
        assertThat(ultima.get("tipo").asString()).isEqualTo("VERSION_NUEVA");
        assertThat(ultima.get("version").asInt()).isEqualTo(2);
        assertThat(ultima.get("quien").asString()).isEqualTo("sistema");
        contrato.validar(resultado);
    }

    @Test
    void dadaLaVersionNuevaAprobada_cuandoSeConsulta_entoncesYaNoTraeElRechazo() throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.rechazarEnFirma(PERIODO);
        MEMORIA.versionNueva(PERIODO);

        MvcResult aprobada = aprobar(PERIODO, "VICERRECTOR");

        assertThat(aprobada.getResponse().getStatus()).isEqualTo(200);
        assertThat(etapa(PERIODO)).isEqualTo("CONGELADO_EN_FIRMA");
        assertThat(
                        cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null))
                                .has("rechazoEnFirma"))
                .isFalse();
    }

    // La resolución del OCS (F15-H01): a APROBADO solo se pasa registrándola.

    private static final String RESOLUCION = "/api/validacionocs/periodos/%s/resolucion";
    private static final byte[] PDF =
            "%PDF-1.7\nresolucion\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    private MvcResult registrar(String periodo) throws Exception {
        return mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .multipart(RESOLUCION.formatted(periodo))
                                .file(
                                        new org.springframework.mock.web.MockMultipartFile(
                                                "archivo",
                                                "resolucion 123.pdf",
                                                "application/pdf",
                                                PDF))
                                .param("numero", "RPC-SO-12-No.123-2026")
                                .param("fecha", "2026-11-07")
                                .with(token("SECRETARIA_GENERAL", null)))
                .andReturn();
    }

    @Test
    void dadoElDistributivoEnOcs_cuandoLaSecretariaConsulta_entoncesPuedeRegistrarLaResolucion()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);

        JsonNode secretaria =
                cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "SECRETARIA_GENERAL", null));
        JsonNode vicerrector = cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null));

        assertThat(secretaria.get("acciones").get(0).asString()).isEqualTo("REGISTRAR_RESOLUCION");
        assertThat(secretaria.has("resolucion")).isFalse();
        assertThat(vicerrector.get("acciones")).isEmpty();
    }

    @Test
    void dadaLaResolucionRegistrada_cuandoConsultaQuienPuedeLeerla_entoncesLaVeYLaDescarga()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);

        MvcResult registrada = registrar(PERIODO);

        assertThat(registrada.getResponse().getStatus()).isEqualTo(200);
        assertThat(cuerpo(registrada).get("etapa").asString()).isEqualTo("APROBADO");
        contrato.validar(registrada);
        for (String rol : List.of("SECRETARIA_GENERAL", "VICERRECTOR", "RECTOR", "MIEMBRO_OCS")) {
            MvcResult flujo = pedir(get(FLUJO.formatted(PERIODO)), rol, null);
            JsonNode resolucion = cuerpo(flujo).get("resolucion");
            assertThat(resolucion).as(rol).isNotNull();
            assertThat(resolucion.get("numero").asString()).isEqualTo("RPC-SO-12-No.123-2026");
            assertThat(resolucion.get("fecha").asString()).isEqualTo("2026-11-07");
            assertThat(resolucion.get("registradaPor").asString())
                    .isEqualTo("secretaria_general.demo");
            assertThat(resolucion.get("nombre").asString()).isEqualTo("resolucion 123.pdf");
            assertThat(resolucion.get("tamano").asInt()).isEqualTo(PDF.length);
            contrato.validar(flujo);

            MvcResult descarga = pedir(get(RESOLUCION.formatted(PERIODO) + "/archivo"), rol, null);
            assertThat(descarga.getResponse().getStatus()).as(rol).isEqualTo(200);
            assertThat(descarga.getResponse().getContentType()).isEqualTo("application/pdf");
            assertThat(descarga.getResponse().getContentAsByteArray()).isEqualTo(PDF);
            assertThat(descarga.getResponse().getHeader("Content-Disposition"))
                    .contains("attachment")
                    .contains("resolucion 123.pdf");
            contrato.validar(descarga);
        }
    }

    @Test
    void dadaLaResolucionRegistrada_cuandoConsultaQuienNoPuedeLeerla_entoncesNoLaVeNiLaDescarga()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);
        registrar(PERIODO);

        MvcResult flujo = pedir(get(FLUJO.formatted(PERIODO)), RESPONSABLE, null);
        MvcResult descarga =
                pedir(get(RESOLUCION.formatted(PERIODO) + "/archivo"), RESPONSABLE, null);

        assertThat(cuerpo(flujo).has("resolucion")).isFalse();
        assertCodigo(descarga, 403, "SEGURIDAD_ACCESO_NO_AUTORIZADO");
    }

    // Publicar (F18-H01, D-111): desde APROBADO, la Secretaría; publicado, nadie hace nada.

    private static final String PUBLICACION = "/api/validacionocs/periodos/%s/publicacion";

    @Test
    void dadoElDistributivoAprobado_cuandoLaSecretariaConsulta_entoncesPuedePublicar()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);
        registrar(PERIODO);

        JsonNode secretaria =
                cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "SECRETARIA_GENERAL", null));
        JsonNode vicerrector = cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null));

        assertThat(secretaria.get("acciones").get(0).asString()).isEqualTo("PUBLICAR");
        assertThat(secretaria.has("publicacion")).isFalse();
        assertThat(vicerrector.get("acciones")).isEmpty();
    }

    @Test
    void dadoElDistributivoPublicado_cuandoCualquieraConsulta_entoncesVeLaConstanciaSinAcciones()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);
        registrar(PERIODO);

        MvcResult publicado =
                pedir(post(PUBLICACION.formatted(PERIODO)), "SECRETARIA_GENERAL", null);

        assertThat(publicado.getResponse().getStatus()).isEqualTo(200);
        assertThat(cuerpo(publicado).get("etapa").asString()).isEqualTo("PUBLICADO");
        contrato.validar(publicado);
        for (String rol : List.of("SECRETARIA_GENERAL", "VICERRECTOR", RESPONSABLE)) {
            MvcResult flujo = pedir(get(FLUJO.formatted(PERIODO)), rol, null);
            JsonNode publicacion = cuerpo(flujo).get("publicacion");
            assertThat(publicacion).as(rol).isNotNull();
            assertThat(publicacion.get("version").asInt())
                    .isEqualTo(cuerpo(flujo).get("version").asInt());
            assertThat(publicacion.get("publicadaPor").asString())
                    .isEqualTo("secretaria_general.demo");
            // F18-H02, D-113: solo el Vicerrector, para iniciar una reforma.
            if (rol.equals("VICERRECTOR")) {
                assertThat(cuerpo(flujo).get("acciones").toString())
                        .isEqualTo("[\"INICIAR_REFORMA\"]");
            } else {
                assertThat(cuerpo(flujo).get("acciones")).as(rol).isEmpty();
            }
            contrato.validar(flujo);
        }
        assertCodigo(
                pedir(post(PUBLICACION.formatted(PERIODO)), "SECRETARIA_GENERAL", null),
                409,
                "VALIDACIONOCS_ETAPA_NO_ADMITE_PUBLICACION");
    }

    // La reforma (F18-H02, D-113): desde PUBLICADO, el Vicerrector; la publicada sigue vigente.

    private static final String REFORMA = "/api/validacionocs/periodos/%s/reforma";
    private static final String MOTIVO = "Cambia el docente de Software por una licencia.";

    private void publicado() throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);
        registrar(PERIODO);
        pedir(post(PUBLICACION.formatted(PERIODO)), "SECRETARIA_GENERAL", null);
    }

    private MvcResult reformar(String rol, String motivo) throws Exception {
        return pedir(
                post(REFORMA.formatted(PERIODO))
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + motivo + "\"}"),
                rol,
                null);
    }

    @Test
    void
            dadoElDistributivoPublicado_cuandoElVicerrectorIniciaLaReforma_entoncesVuelveAConsolidacion()
                    throws Exception {
        publicado();

        MvcResult reforma = reformar("VICERRECTOR", MOTIVO);

        assertThat(reforma.getResponse().getStatus()).isEqualTo(200);
        assertThat(cuerpo(reforma).get("etapa").asString()).isEqualTo("EN_CONSOLIDACION");
        assertThat(cuerpo(reforma).get("version").asInt()).isEqualTo(2);
        contrato.validar(reforma);
        for (String rol : List.of("SECRETARIA_GENERAL", "VICERRECTOR", RESPONSABLE)) {
            MvcResult flujo = pedir(get(FLUJO.formatted(PERIODO)), rol, null);
            JsonNode cuerpo = cuerpo(flujo);
            assertThat(cuerpo.get("publicacion").get("version").asInt()).as(rol).isEqualTo(1);
            assertThat(cuerpo.get("reforma").get("versionPublicada").asInt()).isEqualTo(1);
            assertThat(cuerpo.get("reforma").get("version").asInt()).isEqualTo(2);
            assertThat(cuerpo.get("reforma").get("motivo").asString()).isEqualTo(MOTIVO);
            assertThat(cuerpo.get("reforma").get("iniciadaPor").asString())
                    .isEqualTo("vicerrector.demo");
            contrato.validar(flujo);
        }
        assertCodigo(reformar("VICERRECTOR", MOTIVO), 409, "VALIDACIONOCS_ETAPA_NO_ADMITE_REFORMA");
    }

    @Test
    void dadoElDistributivoPublicado_cuandoOtroRolOUnMotivoCorto_entoncesSeRechaza()
            throws Exception {
        publicado();

        assertCodigo(reformar("SECRETARIA_GENERAL", MOTIVO), 403, "SEGURIDAD_ACCESO_NO_AUTORIZADO");
        assertCodigo(
                reformar("VICERRECTOR", "corta"), 400, "VALIDACIONOCS_MOTIVO_DE_REFORMA_INVALIDO");
        assertThat(etapa(PERIODO)).isEqualTo("PUBLICADO");
    }

    @Test
    void dadoUnPeriodoSinResolucionOConElArchivoPerdido_cuandoSeDescarga_entonces404O500()
            throws Exception {
        MvcResult sin =
                pedir(get(RESOLUCION.formatted(PERIODO) + "/archivo"), "SECRETARIA_GENERAL", null);
        assertCodigo(sin, 404, "VALIDACIONOCS_RESOLUCION_NO_ENCONTRADA");
        contrato.validar(sin);

        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);
        registrar(PERIODO);
        MEMORIA.resoluciones.clear();

        MvcResult perdido =
                pedir(get(RESOLUCION.formatted(PERIODO) + "/archivo"), "SECRETARIA_GENERAL", null);
        assertCodigo(perdido, 500, "VALIDACIONOCS_RESOLUCION_ILEGIBLE");
        contrato.validar(perdido);
    }

    @Test
    void dadoElDistributivoEnOcs_cuandoSeUsaElAvanceGenerico_entonces409RequiereResolucion()
            throws Exception {
        enRevision(PERIODO);
        aprobar(PERIODO, "VICERRECTOR");
        MEMORIA.enOcs(PERIODO);

        MvcResult resultado = pedir(post(AVANCE.formatted(PERIODO)), "SECRETARIA_GENERAL", null);

        assertCodigo(resultado, 409, "VALIDACIONOCS_REQUIERE_RESOLUCION");
        assertThat(etapa(PERIODO)).isEqualTo("EN_OCS");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnDistributivoSinRechazo_cuandoSeConsulta_entoncesNoTraeRechazoEnFirma()
            throws Exception {
        enRevision(PERIODO);

        assertThat(
                        cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null))
                                .has("rechazoEnFirma"))
                .isFalse();
    }

    private void enRevision(String periodo) throws Exception {
        enConsolidacion(periodo);
        revisar(periodo, RESPONSABLE);
    }

    private MvcResult aprobar(String periodo, String rol) throws Exception {
        return pedir(post(APROBACION.formatted(periodo)), rol, null);
    }

    // Devolver desde la revisión (F11-H02, D-129, contracts/validacionocs.md).

    @Test
    void dadoElDistributivoEnRevision_cuandoElVicerrectorDevuelve_entonces200EnConsolidacion()
            throws Exception {
        enRevision(PERIODO);

        MvcResult resultado =
                devolverDeRevision(PERIODO, "VICERRECTOR", observacion(OBSERVACION_DE_REVISION));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        contrato.validar(resultado);
        JsonNode flujo = cuerpo(resultado);
        assertThat(flujo.get("etapa").asString()).isEqualTo("EN_CONSOLIDACION");
        JsonNode devolucion = flujo.get("devolucionDeRevision");
        assertThat(devolucion.get("por").asString()).isEqualTo("vicerrector.demo");
        assertThat(devolucion.get("observacion").asString()).isEqualTo(OBSERVACION_DE_REVISION);
        JsonNode ultima = flujo.get("transiciones").get(flujo.get("transiciones").size() - 1);
        assertThat(ultima.get("tipo").asString()).isEqualTo("DEVOLUCION_DE_REVISION");
        assertThat(ultima.get("observacion").asString()).isEqualTo(OBSERVACION_DE_REVISION);
        for (JsonNode parcial : flujo.get("parciales")) {
            assertThat(parcial.get("enviado").asBoolean()).isTrue();
        }
        // El Responsable ve la observación y puede enviar otra vez a revisión.
        JsonNode responsable = cuerpo(pedir(get(FLUJO.formatted(PERIODO)), RESPONSABLE, null));
        assertThat(responsable.get("devolucionDeRevision").get("observacion").asString())
                .isEqualTo(OBSERVACION_DE_REVISION);
        assertThat(responsable.get("acciones"))
                .extracting(JsonNode::asString)
                .contains("ENVIAR_A_REVISION");
    }

    @Test
    void dadoElReenvioARevision_cuandoSeConsulta_entoncesYaNoTraeLaDevolucionDeRevision()
            throws Exception {
        enRevision(PERIODO);
        devolverDeRevision(PERIODO, "VICERRECTOR", observacion(OBSERVACION_DE_REVISION));
        revisar(PERIODO, RESPONSABLE);

        JsonNode flujo = cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null));

        assertThat(flujo.get("etapa").asString()).isEqualTo("EN_REVISION_VRA");
        assertThat(flujo.has("devolucionDeRevision")).isFalse();
    }

    @Test
    void dadaUnaObservacionInvalida_cuandoSeDevuelveDesdeLaRevision_entonces400SinCambiar()
            throws Exception {
        enRevision(PERIODO);

        for (String cuerpo :
                List.of(
                        observacion("   corta    "),
                        observacion(""),
                        observacion("123456789"),
                        observacion("x".repeat(501)),
                        "{}",
                        "{\"observacion\":null}")) {
            MvcResult resultado = devolverDeRevision(PERIODO, "VICERRECTOR", cuerpo);
            assertThat(resultado.getResponse().getStatus()).as(cuerpo).isEqualTo(400);
            contrato.validar(resultado);
        }
        MvcResult corta = devolverDeRevision(PERIODO, "VICERRECTOR", observacion("   corta    "));
        assertCodigo(corta, 400, "VALIDACIONOCS_OBSERVACION_INVALIDA");
        assertThat(cuerpo(corta).get("detalles").get(0).get("campo").asString())
                .isEqualTo("observacion");
        assertThat(etapa(PERIODO)).isEqualTo("EN_REVISION_VRA");
        assertThat(
                        devolverDeRevision(PERIODO, "VICERRECTOR", observacion("   Revisa DS.   "))
                                .getResponse()
                                .getStatus())
                .isEqualTo(200);
    }

    @Test
    void dadoElDistributivoFueraDeLaRevision_cuandoSeDevuelveDesdeLaRevision_entonces409()
            throws Exception {
        enConsolidacion(PERIODO);

        MvcResult resultado =
                devolverDeRevision(PERIODO, "VICERRECTOR", observacion(OBSERVACION_DE_REVISION));

        assertCodigo(resultado, 409, "VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION");
        contrato.validar(resultado);
        assertThat(etapa(PERIODO)).isEqualTo("EN_CONSOLIDACION");
    }

    @Test
    void dadaLaRevisionSinDevolucion_cuandoSeDevuelve_entonces409YSinLaAccion() throws Exception {
        MEMORIA.sinDevolucionEnRevision();
        enRevision(PERIODO);

        MvcResult resultado =
                devolverDeRevision(PERIODO, "VICERRECTOR", observacion(OBSERVACION_DE_REVISION));

        assertCodigo(resultado, 409, "VALIDACIONOCS_REVISION_SIN_DEVOLUCION");
        contrato.validar(resultado);
        assertThat(
                        cuerpo(pedir(get(FLUJO.formatted(PERIODO)), "VICERRECTOR", null))
                                .get("acciones"))
                .extracting(JsonNode::asString)
                .containsExactly("APROBAR_CONTENIDO", "AJUSTAR");
    }

    @Test
    void dadoUnPeriodoSinDistributivoOCerrado_cuandoSeDevuelveDesdeLaRevision_entonces404O409()
            throws Exception {
        String cuerpo = observacion(OBSERVACION_DE_REVISION);
        assertCodigo(
                devolverDeRevision("2027-I", "VICERRECTOR", cuerpo),
                404,
                "VALIDACIONOCS_SIN_DISTRIBUTIVO");
        assertCodigo(
                devolverDeRevision(CERRADO, "VICERRECTOR", cuerpo),
                409,
                "VALIDACIONOCS_PERIODO_CERRADO");
        assertCodigo(
                devolverDeRevision("2026 I!", "VICERRECTOR", cuerpo),
                400,
                "COMUN_SOLICITUD_INVALIDA");
    }

    // FR-007: el Rector tiene el permiso pero no el rol de la etapa; los demás, ni el permiso.
    @Test
    void dadosLosRolesQueNoSonElDeRevision_cuandoDevuelven_entonces403YElVicerrector200()
            throws Exception {
        List<String> fallas = new ArrayList<>();
        for (String rol : MATRIZ.keySet()) {
            MEMORIA.reiniciar();
            enRevision(PERIODO);
            MvcResult resultado =
                    devolverDeRevision(PERIODO, rol, observacion(OBSERVACION_DE_REVISION));
            int esperado = rol.equals("VICERRECTOR") ? 200 : 403;
            if (resultado.getResponse().getStatus() != esperado) {
                fallas.add(rol + ": " + resultado.getResponse().getStatus());
            } else if (esperado == 403) {
                assertThat(cuerpo(resultado).get("codigo").asString())
                        .isEqualTo("SEGURIDAD_ACCESO_NO_AUTORIZADO");
                assertThat(etapa(PERIODO)).isEqualTo("EN_REVISION_VRA");
            }
        }
        assertThat(fallas).isEmpty();
    }

    private MvcResult devolverDeRevision(String periodo, String rol, String cuerpo)
            throws Exception {
        return pedir(
                post(DEVOLUCION_DE_REVISION.formatted(periodo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo),
                rol,
                null);
    }

    private static String observacion(String texto) {
        return JSON.writeValueAsString(Map.of("observacion", texto));
    }

    // Devolver (F12-H05, contracts/validacionocs.md).

    @Test
    void dadoEnConsolidacion_cuandoElResponsableDevuelve_entonces200EnBorradorSegunElContrato()
            throws Exception {
        enConsolidacion(PERIODO);

        MvcResult resultado = devolver(PERIODO, RESPONSABLE, DS, OBSERVACION);

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        JsonNode cuerpo = cuerpo(resultado);
        assertThat(cuerpo.get("etapa").asString()).isEqualTo("BORRADOR_CARRERA");
        JsonNode ds = parcial(cuerpo, DS);
        assertThat(ds.get("enviado").asBoolean()).isFalse();
        assertThat(ds.get("devolucion").get("por").asString())
                .isEqualTo("responsable_consolidacion.demo");
        assertThat(ds.get("devolucion").get("observacion").asString()).isEqualTo(OBSERVACION);
        assertThat(parcial(cuerpo, TDS).has("devolucion")).isFalse();
        JsonNode devolucion = cuerpo.get("transiciones").get(3);
        assertThat(devolucion.get("tipo").asString()).isEqualTo("DEVOLUCION");
        assertThat(devolucion.get("hacia").asString()).isEqualTo("BORRADOR_CARRERA");
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaCarreraSinParcial_cuandoSeDevuelve_entonces404SinDevolverNinguna()
            throws Exception {
        enConsolidacion(PERIODO);

        MvcResult resultado =
                pedir(
                        post(DEVOLUCION.formatted(PERIODO))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(solicitud(Map.of(DS, OBSERVACION, "OTRA", OBSERVACION))),
                        RESPONSABLE,
                        null);

        assertCodigo(resultado, 404, "VALIDACIONOCS_PARCIAL_NO_ENCONTRADO");
        assertThat(etapa(PERIODO)).isEqualTo("EN_CONSOLIDACION");
    }

    @Test
    void dadoUnParcialPendienteEnConsolidacion_cuandoSeDevuelve_entonces409NoEnviado()
            throws Exception {
        enConsolidacion(PERIODO);
        MEMORIA.agregarParcial(PERIODO, "550732E01-D-0301");

        MvcResult resultado = devolver(PERIODO, RESPONSABLE, "550732E01-D-0301", OBSERVACION);

        assertCodigo(resultado, 409, "VALIDACIONOCS_PARCIAL_NO_ENVIADO");
        assertThat(cuerpo(resultado).get("detalles").get(0).get("descripcion").asString())
                .contains("550732E01-D-0301");
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeDevuelve_entonces404() throws Exception {
        assertCodigo(
                devolver(SIN_DISTRIBUTIVO, RESPONSABLE, DS, OBSERVACION),
                404,
                "VALIDACIONOCS_SIN_DISTRIBUTIVO");
    }

    // US3 (T015): sin una observación válida no se devuelve ninguna (RF-36).
    @Test
    void dadaUnaSolicitudFueraDelContrato_cuandoSeDevuelve_entonces400ConSuCampo()
            throws Exception {
        enConsolidacion(PERIODO);
        List<String> malas =
                List.of(
                        "{\"devoluciones\":[]}",
                        cuerpoCon(DS, "a".repeat(9)),
                        cuerpoCon(DS, "a".repeat(501)),
                        cuerpoCon(DS, " ".repeat(12)),
                        cuerpoCon("ds minúscula", OBSERVACION));

        for (String mala : malas) {
            MvcResult resultado = devolverCuerpo(PERIODO, mala);
            assertCodigo(resultado, 400, "COMUN_SOLICITUD_INVALIDA");
            assertThat(cuerpo(resultado).get("detalles")).as(mala).isNotEmpty();
        }
        assertThat(etapa(PERIODO)).isEqualTo("EN_CONSOLIDACION");
    }

    @Test
    void dadaUnaObservacionCortaSinSusEspacios_cuandoSeDevuelve_entonces400ConLaCarrera()
            throws Exception {
        enConsolidacion(PERIODO);

        MvcResult resultado = devolver(PERIODO, RESPONSABLE, DS, "   corta    ");

        assertCodigo(resultado, 400, "VALIDACIONOCS_OBSERVACION_INVALIDA");
        assertThat(cuerpo(resultado).get("detalles").get(0).get("descripcion").asString())
                .contains(DS);
        contrato.validar(resultado);
    }

    @Test
    void dadaUnaCarreraRepetida_cuandoSeDevuelve_entonces400SinDevolverNinguna() throws Exception {
        enConsolidacion(PERIODO);
        String repetida =
                "{\"devoluciones\":[{\"carrera\":\""
                        + DS
                        + "\",\"observacion\":\""
                        + OBSERVACION
                        + "\"},{\"carrera\":\""
                        + DS
                        + "\",\"observacion\":\""
                        + OBSERVACION
                        + "\"}]}";

        assertCodigo(devolverCuerpo(PERIODO, repetida), 400, "VALIDACIONOCS_CARRERA_REPETIDA");
        assertThat(etapa(PERIODO)).isEqualTo("EN_CONSOLIDACION");
    }

    @Test
    void dadasTresCarrerasConUnaObservacionInvalida_cuandoSeDevuelven_entoncesNingunaSeDevuelve()
            throws Exception {
        enConsolidacion(PERIODO);
        Map<String, String> tres = new java.util.LinkedHashMap<>();
        tres.put(DS, OBSERVACION);
        tres.put(TDS, "   corta    ");

        MvcResult resultado = devolverCuerpo(PERIODO, solicitud(tres));

        assertCodigo(resultado, 400, "VALIDACIONOCS_OBSERVACION_INVALIDA");
        assertThat(etapa(PERIODO)).isEqualTo("EN_CONSOLIDACION");
        assertThat(
                        parcial(cuerpo(pedir(get(FLUJO.formatted(PERIODO)), RESPONSABLE, null)), DS)
                                .get("enviado")
                                .asBoolean())
                .isTrue();
    }

    @Test
    void dadasObservacionesNormalesDe10Y500ConSaltos_cuandoSeDevuelven_entoncesPasanElContrato()
            throws Exception {
        enConsolidacion(PERIODO);
        Map<String, String> dos = new java.util.LinkedHashMap<>();
        dos.put(DS, "Revisa DS.");
        dos.put(TDS, "Línea uno.\n" + "b".repeat(489));

        MvcResult resultado = devolverCuerpo(PERIODO, solicitud(dos));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        contrato.validar(resultado);
    }

    private MvcResult devolverCuerpo(String periodo, String cuerpo) throws Exception {
        return pedir(
                post(DEVOLUCION.formatted(periodo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo),
                RESPONSABLE,
                null);
    }

    private static String cuerpoCon(String carrera, String observacion) {
        Map<String, String> una = new java.util.LinkedHashMap<>();
        una.put(carrera, observacion);
        return solicitud(una);
    }

    private MvcResult devolver(String periodo, String rol, String carrera, String observacion)
            throws Exception {
        Map<String, String> una = new java.util.LinkedHashMap<>();
        una.put(carrera, observacion);
        return pedir(
                post(DEVOLUCION.formatted(periodo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(solicitud(una)),
                rol,
                null);
    }

    private static String solicitud(Map<String, String> devoluciones) {
        List<Map<String, String>> lista = new ArrayList<>();
        devoluciones.forEach(
                (carrera, observacion) ->
                        lista.add(Map.of("carrera", carrera, "observacion", observacion)));
        return JSON.writeValueAsString(Map.of("devoluciones", lista));
    }

    private static JsonNode parcial(JsonNode flujo, String carrera) {
        for (JsonNode uno : flujo.get("parciales")) {
            if (uno.get("carrera").asString().equals(carrera)) {
                return uno;
            }
        }
        throw new AssertionError("Sin el parcial " + carrera);
    }

    private String etapa(String periodo) throws Exception {
        return cuerpo(pedir(get(FLUJO.formatted(periodo)), RESPONSABLE, null))
                .get("etapa")
                .asString();
    }

    // US4 (T017): los 9 roles que no son el Responsable reciben 403 al devolver; él, 200.
    @Test
    void dadosLosRolesQueNoSonElDeConsolidacion_cuandoDevuelven_entonces403YElSuyo200()
            throws Exception {
        List<String> fallas = new ArrayList<>();
        String cuerpoDel403 = null;
        for (String rol : MATRIZ.keySet()) {
            MEMORIA.reiniciar();
            enConsolidacion(PERIODO);
            MvcResult resultado = devolver(PERIODO, rol, DS, OBSERVACION);
            int esperado = rol.equals(RESPONSABLE) ? 200 : 403;
            if (resultado.getResponse().getStatus() != esperado) {
                fallas.add(rol + ": " + resultado.getResponse().getStatus());
            } else if (esperado == 403) {
                String cuerpo = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
                assertThat(cuerpo).doesNotContain("RESPONSABLE_CONSOLIDACION");
                assertThat(cuerpo(resultado).get("codigo").asString())
                        .isEqualTo("SEGURIDAD_ACCESO_NO_AUTORIZADO");
                if (cuerpoDel403 == null) {
                    cuerpoDel403 = cuerpo;
                }
                assertThat(cuerpo).isEqualTo(cuerpoDel403);
            }
        }
        assertThat(fallas).isEmpty();
    }

    @Test
    void dadoElDistributivoFueraDeConsolidacion_cuandoSeDevuelve_entonces409Etapa()
            throws Exception {
        assertCodigo(
                devolver(PERIODO, RESPONSABLE, DS, OBSERVACION),
                409,
                "VALIDACIONOCS_ETAPA_NO_ADMITE_DEVOLUCION");
        enConsolidacion(PERIODO);
        devolver(PERIODO, RESPONSABLE, DS, OBSERVACION);
        assertCodigo(
                devolver(PERIODO, RESPONSABLE, TDS, OBSERVACION),
                409,
                "VALIDACIONOCS_ETAPA_NO_ADMITE_DEVOLUCION");
    }

    @Test
    void dadaConsolidacionSinDevolucion_cuandoSeDevuelve_entonces409YSinLaAccion()
            throws Exception {
        MEMORIA.sinDevolucion();
        enConsolidacion(PERIODO);

        assertCodigo(
                devolver(PERIODO, RESPONSABLE, DS, OBSERVACION),
                409,
                "VALIDACIONOCS_DEVOLUCION_DESACTIVADA");
        assertThat(cuerpo(pedir(get(FLUJO.formatted(PERIODO)), RESPONSABLE, null)).get("acciones"))
                .extracting(JsonNode::asString)
                .containsExactly("ENVIAR_A_REVISION");
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeDevuelve_entonces409PeriodoCerrado() throws Exception {
        assertCodigo(
                devolver(CERRADO, RESPONSABLE, DS, OBSERVACION),
                409,
                "VALIDACIONOCS_PERIODO_CERRADO");
    }

    // SC-002 y T016: los 9 roles que no son el de la etapa reciben 403, en las dos operaciones.
    @Test
    void dadosLosRolesQueNoSonElDeLaEtapa_cuandoEnvianOAvanzan_entonces403YElDeLaEtapa200()
            throws Exception {
        assertThat(MATRIZ).hasSize(10);
        List<String> fallas = new ArrayList<>();
        for (String rol : MATRIZ.keySet()) {
            MEMORIA.reiniciar();
            int envio = enviarComo(rol).getResponse().getStatus();
            if (envio != (rol.equals("COORDINADOR_CARRERA") ? 200 : 403)) {
                fallas.add(rol + " al enviar: " + envio);
            }
            MEMORIA.reiniciar();
            enviar(CON_UNIDADES, DS, DS);
            MvcResult avance = pedir(post(AVANCE.formatted(CON_UNIDADES)), rol, null);
            int esperado = rol.equals("GESTOR_UNIDAD") ? 200 : 403;
            if (avance.getResponse().getStatus() != esperado) {
                fallas.add(rol + " al avanzar: " + avance.getResponse().getStatus());
            } else if (esperado == 403) {
                assertThat(cuerpo(avance).get("codigo").asString())
                        .isEqualTo("SEGURIDAD_ACCESO_NO_AUTORIZADO");
            }
        }
        assertThat(fallas).isEmpty();
    }

    private MvcResult enviarComo(String rol) throws Exception {
        return pedir(
                post(ENVIO.formatted(PERIODO, DS)),
                rol,
                rol.equals("COORDINADOR_CARRERA") ? DS : null);
    }

    private MvcResult enviar(String periodo, String carrera, String carreraDelCoordinador)
            throws Exception {
        return pedir(
                post(ENVIO.formatted(periodo, carrera)),
                "COORDINADOR_CARRERA",
                carreraDelCoordinador);
    }

    private MvcResult pedir(MockHttpServletRequestBuilder peticion, String rol, String carrera)
            throws Exception {
        return mvc.perform(peticion.with(token(rol, carrera))).andReturn();
    }

    // El token como lo arma Usuarios: sus roles, sus permisos de la matriz y su carrera.
    private RequestPostProcessor token(String rol, String carrera) {
        return jwt().jwt(
                        jwt -> {
                            jwt.subject(
                                            rol.equals("COORDINADOR_CARRERA")
                                                    ? "coordinacion.demo"
                                                    : rol.toLowerCase() + ".demo")
                                    .claim("roles", List.of(rol))
                                    .claim("permisos", MATRIZ.get(rol));
                            if (carrera != null) {
                                jwt.claim("carrera", carrera);
                            }
                        })
                .authorities(
                        (Jwt jwt) ->
                                java.util.Objects.requireNonNull(conversor.convert(jwt))
                                        .getAuthorities());
    }

    private static void assertCodigo(MvcResult resultado, int estado, String codigo)
            throws Exception {
        assertThat(resultado.getResponse().getStatus()).isEqualTo(estado);
        assertThat(cuerpo(resultado).get("codigo").asString()).isEqualTo(codigo);
    }

    private static JsonNode cuerpo(MvcResult resultado) throws Exception {
        return JSON.readTree(resultado.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    // Los permisos reales de cada rol, con su alcance, de la migración de Roles (V2).
    private static Map<String, List<String>> matrizD16() {
        // Validación OCS no depende de Roles: se lee el archivo del repositorio, desde el módulo.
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
        // V9 (F15-H01, D-107): la lectura de la resolución para quien aprueba.
        for (String rol : List.of("VICERRECTOR", "RECTOR", "MIEMBRO_OCS")) {
            matriz.computeIfAbsent(rol, otro -> new ArrayList<>()).add("RESOLUCION_OCS:LECTURA");
        }
        return matriz;
    }

    @TestConfiguration
    static class Dobles {

        @Bean
        FlujoDelDistributivoServicio flujoDelDistributivo() {
            return MEMORIA.servicio();
        }

        /** F15-H01: la resolución, con su caso de uso real sobre la memoria. */
        @Bean
        ec.mdd.validacionocs.puertos.entrada.IniciarReforma iniciarReforma() {
            return MEMORIA.iniciarReforma();
        }

        @Bean
        ec.mdd.validacionocs.puertos.entrada.PublicarDistributivo publicarDistributivo() {
            return MEMORIA.publicarDistributivo();
        }

        @Bean
        ec.mdd.validacionocs.puertos.entrada.RegistrarResolucion registrarResolucion() {
            return MEMORIA.registrarResolucion();
        }

        @Bean
        ec.mdd.validacionocs.puertos.entrada.DescargarResolucion descargarResolucion() {
            return MEMORIA.descargarResolucion();
        }
    }
}
