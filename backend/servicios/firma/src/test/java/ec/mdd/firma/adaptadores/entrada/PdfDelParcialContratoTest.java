package ec.mdd.firma.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ec.mdd.firma.dominio.ArchivoNoDisponible;
import ec.mdd.firma.dominio.EnvioSinPdf;
import ec.mdd.firma.dominio.GeneracionFallida;
import ec.mdd.firma.dominio.ParcialCambiado;
import ec.mdd.firma.dominio.PdfDeOtraCarrera;
import ec.mdd.firma.puertos.entrada.ArchivoDelPdfDelParcial;
import ec.mdd.firma.puertos.entrada.EstadoDelPdfDelParcial;
import ec.mdd.firma.puertos.entrada.PdfsDeLosParciales;
import ec.mdd.firma.puertos.entrada.QuienPideElPdf;
import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * El PDF del parcial según {@code contratos/firma/openapi.yaml} (F09-H01, contracts/firma.md), con
 * el caso de uso simulado por envío. Comprueba también qué alcance de carrera llega del token.
 */
@WebMvcTest(PdfDelParcialControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({PdfDelParcialContratoTest.Dobles.class, ErroresFirma.class, ErroresEntreProcesos.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class PdfDelParcialContratoTest {

    private static final String RUTA = "/api/firma/periodos/2026-I/parciales/pdf";
    private static final String SHA = "b".repeat(64);
    private static final String HASH = "e".repeat(64);
    private static final byte[] PDF = "%PDF-1.7 parcial".getBytes(StandardCharsets.US_ASCII);
    static final UUID GENERADO = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
    static final UUID FALLIDO = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3302");
    static final UUID OTRA = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3303");
    static final UUID SIN_PDF = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3304");
    static final UUID CAMBIADO = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3305");
    static final UUID SIN_ARCHIVO = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3306");
    static final List<QuienPideElPdf> QUIENES = new ArrayList<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("firma");

    @Autowired private MockMvc mvc;

    @BeforeEach
    void limpiar() {
        QUIENES.clear();
    }

    @Test
    void dadosLosEnvios_cuandoSeConsultan_entonces200SegunElContrato() throws Exception {
        MvcResult resultado = pedir(get(RUTA), coordinador("OFERTA:LECTURA"));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        contrato.validar(resultado);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"periodo\":\"2026-I\"")
                .contains("\"estado\":\"GENERADA\"")
                .contains("\"sha256\":\"" + SHA + "\"")
                .contains("\"estado\":\"FALLIDA\"")
                .contains("\"acciones\":[\"GENERAR\"]")
                .contains("\"enviadoEn\":\"2026-12-04T15:32:10Z\"");
        assertThat(QUIENES)
                .containsExactly(
                        new QuienPideElPdf(
                                "coordinacion.demo", Optional.of("TDS"), true, Optional.of("TDS")));
    }

    @Test
    void dadoQuienLeeTodasLasCarreras_cuandoConsulta_entoncesSinCarreraYSinAprobar()
            throws Exception {
        MvcResult resultado = pedir(get(RUTA), lectorDeTodas());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(QUIENES)
                .containsExactly(
                        new QuienPideElPdf(
                                "consolidacion.demo", Optional.empty(), false, Optional.empty()));
    }

    @Test
    void dadoUnCoordinadorSinCarrera_cuandoConsulta_entonces403CarreraSinIndicar()
            throws Exception {
        MvcResult resultado =
                pedir(
                        get(RUTA),
                        List.of(
                                new SimpleGrantedAuthority("PERMISO_OFERTA:LECTURA"),
                                new SimpleGrantedAuthority("ALCANCE_PROPIO_OFERTA:LECTURA")));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"codigo\":\"COMUN_CARRERA_SIN_INDICAR\"");
    }

    @Test
    void dadoUnPdfGenerado_cuandoSeDescarga_entoncesElPdfConSuNombreSuHuellaYSinCache()
            throws Exception {
        MvcResult resultado = pedir(get(RUTA + "/" + GENERADO + "/archivo"), lectorDeTodas());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        contrato.validar(resultado);
        assertThat(resultado.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(resultado.getResponse().getHeader("ETag")).isEqualTo("\"" + SHA + "\"");
        assertThat(resultado.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(resultado.getResponse().getHeader("Content-Disposition"))
                .isEqualTo(
                        "attachment;" + " filename=\"parcial-2026-I-TDS-v1-20261204T153210Z.pdf\"");
        assertThat(resultado.getResponse().getContentAsByteArray()).isEqualTo(PDF);
    }

    @Test
    void dadoElPdfDeOtraCarrera_cuandoSeDescargaOSeGenera_entonces403Comun() throws Exception {
        for (MockHttpServletRequestBuilder peticion :
                List.of(
                        get(RUTA + "/" + OTRA + "/archivo"),
                        post(RUTA + "/" + OTRA + "/generacion"))) {
            MvcResult resultado = pedir(peticion, coordinador("OFERTA:LECTURA"));

            assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
            contrato.validar(resultado);
            assertThat(resultado.getResponse().getContentAsString())
                    .contains("\"codigo\":\"SEGURIDAD_ACCESO_NO_AUTORIZADO\"");
        }
    }

    @Test
    void dadoUnEnvioSinPdf_cuandoSeDescargaOSeGenera_entonces404Comun() throws Exception {
        for (MockHttpServletRequestBuilder peticion :
                List.of(
                        get(RUTA + "/" + SIN_PDF + "/archivo"),
                        post(RUTA + "/" + SIN_PDF + "/generacion"))) {
            MvcResult resultado = pedir(peticion, coordinador("OFERTA:LECTURA"));

            assertThat(resultado.getResponse().getStatus()).isEqualTo(404);
            contrato.validar(resultado);
            assertThat(resultado.getResponse().getContentAsString())
                    .contains("\"codigo\":\"COMUN_RECURSO_NO_ENCONTRADO\"");
        }
    }

    @Test
    void dadoUnArchivoQueFalta_cuandoSeDescarga_entonces500ArchivoNoDisponible() throws Exception {
        MvcResult resultado = pedir(get(RUTA + "/" + SIN_ARCHIVO + "/archivo"), lectorDeTodas());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(500);
        contrato.validar(resultado);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"codigo\":\"FIRMA_ARCHIVO_NO_DISPONIBLE\"");
    }

    @Test
    void dadoUnPdfFallido_cuandoSeGenera_entonces200Generada() throws Exception {
        MvcResult resultado =
                pedir(post(RUTA + "/" + GENERADO + "/generacion"), coordinador("OFERTA:LECTURA"));

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        contrato.validar(resultado);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"estado\":\"GENERADA\"");
    }

    @Test
    void dadoUnReintentoQueFalla_cuandoSeGenera_entonces409ConElMotivo() throws Exception {
        MvcResult fallo =
                pedir(post(RUTA + "/" + FALLIDO + "/generacion"), coordinador("OFERTA:LECTURA"));
        MvcResult cambiado =
                pedir(post(RUTA + "/" + CAMBIADO + "/generacion"), coordinador("OFERTA:LECTURA"));

        assertThat(fallo.getResponse().getStatus()).isEqualTo(409);
        contrato.validar(fallo);
        assertThat(fallo.getResponse().getContentAsString())
                .contains("\"codigo\":\"FIRMA_GENERACION_FALLIDA\"")
                .contains("Datos no respondió");
        assertThat(cambiado.getResponse().getStatus()).isEqualTo(409);
        contrato.validar(cambiado);
        assertThat(cambiado.getResponse().getContentAsString())
                .contains("\"codigo\":\"FIRMA_PARCIAL_CAMBIADO\"");
    }

    @Test
    void dadoQuienSoloLee_cuandoGenera_entonces403() throws Exception {
        MvcResult resultado = pedir(post(RUTA + "/" + FALLIDO + "/generacion"), lectorDeTodas());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoInvalido_cuandoSeConsulta_entonces400() throws Exception {
        MvcResult resultado =
                pedir(get("/api/firma/periodos/no valido!/parciales/pdf"), lectorDeTodas());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(400);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("\"codigo\":\"COMUN_SOLICITUD_INVALIDA\"");
    }

    // La Coordinadora de TDS: lee y aprueba la oferta de su carrera.
    private static List<GrantedAuthority> coordinador(String lectura) {
        return List.of(
                new SimpleGrantedAuthority("PERMISO_" + lectura),
                new SimpleGrantedAuthority("ALCANCE_PROPIO_" + lectura),
                new SimpleGrantedAuthority("PERMISO_OFERTA:APROBACION"),
                new SimpleGrantedAuthority("ALCANCE_PROPIO_OFERTA:APROBACION"),
                new SimpleGrantedAuthority("CARRERA_TDS"),
                new SimpleGrantedAuthority("ROLE_COORDINADOR_CARRERA"));
    }

    // El Responsable de consolidación: lee el distributivo de todas las carreras.
    private static List<GrantedAuthority> lectorDeTodas() {
        return List.of(
                new SimpleGrantedAuthority("PERMISO_DISTRIBUTIVO:LECTURA"),
                new SimpleGrantedAuthority("ROLE_RESPONSABLE_CONSOLIDACION"));
    }

    private MvcResult pedir(
            MockHttpServletRequestBuilder peticion, List<GrantedAuthority> autoridades)
            throws Exception {
        String usuario =
                autoridades.stream().anyMatch(una -> una.getAuthority().startsWith("CARRERA_"))
                        ? "coordinacion.demo"
                        : "consolidacion.demo";
        return mvc.perform(
                        peticion.with(
                                jwt().jwt(token -> token.subject(usuario))
                                        .authorities(autoridades)))
                .andReturn();
    }

    static EstadoDelPdfDelParcial estado(
            UUID envio, EstadoDelPdfDelParcial.Estado estado, List<String> acciones) {
        return new EstadoDelPdfDelParcial(
                envio,
                "TDS",
                1,
                HASH,
                "coordinacion.demo",
                Instant.parse("2026-12-04T15:32:10Z"),
                estado,
                estado == EstadoDelPdfDelParcial.Estado.FALLIDA
                        ? Optional.of("No se pudo generar el PDF.")
                        : Optional.empty(),
                estado == EstadoDelPdfDelParcial.Estado.GENERADA
                        ? Optional.of(new EstadoDelPdfDelParcial.Pdf(SHA, PDF.length, 2))
                        : Optional.empty(),
                acciones);
    }

    /** El caso de uso, con un comportamiento por envío. */
    @TestConfiguration
    static class Dobles {

        @Bean
        PdfsDeLosParciales pdfsDeLosParciales() {
            return new PdfsDeLosParciales() {
                @Override
                public List<EstadoDelPdfDelParcial> consultar(
                        String periodo, QuienPideElPdf quien) {
                    QUIENES.add(quien);
                    return List.of(
                            estado(GENERADO, EstadoDelPdfDelParcial.Estado.GENERADA, List.of()),
                            estado(
                                    FALLIDO,
                                    EstadoDelPdfDelParcial.Estado.FALLIDA,
                                    List.of(EstadoDelPdfDelParcial.GENERAR)));
                }

                @Override
                public ArchivoDelPdfDelParcial archivo(
                        String periodo, UUID envio, QuienPideElPdf quien) {
                    if (envio.equals(OTRA)) {
                        throw new PdfDeOtraCarrera();
                    }
                    if (envio.equals(SIN_PDF)) {
                        throw new EnvioSinPdf();
                    }
                    if (envio.equals(SIN_ARCHIVO)) {
                        throw new ArchivoNoDisponible("falta");
                    }
                    return new ArchivoDelPdfDelParcial(
                            "parcial-2026-I-TDS-v1-20261204T153210Z.pdf", SHA, PDF);
                }

                @Override
                public EstadoDelPdfDelParcial generar(
                        String periodo, UUID envio, QuienPideElPdf quien) {
                    if (envio.equals(OTRA)) {
                        throw new PdfDeOtraCarrera();
                    }
                    if (envio.equals(SIN_PDF)) {
                        throw new EnvioSinPdf();
                    }
                    if (envio.equals(FALLIDO)) {
                        throw new GeneracionFallida("Datos no respondió");
                    }
                    if (envio.equals(CAMBIADO)) {
                        throw new ParcialCambiado();
                    }
                    return estado(envio, EstadoDelPdfDelParcial.Estado.GENERADA, List.of());
                }
            };
        }
    }
}
