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
import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.DocenteSinDistributivo;
import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.ReporteIndividual;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.entrada.ConsultarMiDistributivo;
import ec.mdd.reporting.puertos.entrada.DescargarReporte.ArchivoDelReporte;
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
 * «Mi distributivo» cumple su contrato (F21-H01, RF-51, D-122): solo con MI_DISTRIBUTIVO:LECTURA,
 * el docente sale del token y nunca de la ruta, y los errores del reporte individual más la cuenta
 * sin docente.
 */
@WebMvcTest(MiDistributivoControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({
    MiDistributivoContratoTest.Dobles.class,
    ErroresReporting.class,
    ErroresEntreProcesos.class
})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class MiDistributivoContratoTest {

    private static final String DOCENTE = "docente.demo";
    private static final String LECTURA = "MI_DISTRIBUTIVO:LECTURA";
    private static final List<String> PEDIDOS = new ArrayList<>();

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("reporting");

    @Autowired private MockMvc mvc;

    @BeforeEach
    void limpiar() {
        PEDIDOS.clear();
    }

    private static String mio(String periodo) {
        return "/api/reporting/periodos/" + periodo + "/mi-distributivo";
    }

    @Test
    void dadoElDocente_cuandoPideSusPublicacionesYSuDistributivo_entonces200ConElDeSuCuenta()
            throws Exception {
        MvcResult publicaciones =
                pedir("/api/reporting/mi-distributivo/publicaciones", DOCENTE, LECTURA);
        MvcResult distributivo = pedir(mio("2026-I"), DOCENTE, LECTURA);

        assertThat(publicaciones.getResponse().getStatus()).isEqualTo(200);
        assertThat(publicaciones.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(publicaciones.getResponse().getContentAsString()).contains("\"2026-I\"");
        assertThat(distributivo.getResponse().getStatus()).isEqualTo(200);
        assertThat(distributivo.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("\"identificacion\":\"0109990010\"", "BD-301");
        // El docente sale del token: el caso de uso recibe el usuario de la sesión.
        assertThat(PEDIDOS).containsExactly("ver/2026-I/" + DOCENTE);
        contrato.validar(publicaciones);
        contrato.validar(distributivo);
    }

    @Test
    void dadoElDocente_cuandoDescargaSuPdfYSuCsv_entoncesLosArchivosSinCache() throws Exception {
        MvcResult pdf = pedir(mio("2026-I") + ".pdf", DOCENTE, LECTURA);
        MvcResult csv = pedir(mio("2026-I") + ".csv", DOCENTE, LECTURA);

        assertThat(pdf.getResponse().getStatus()).isEqualTo(200);
        assertThat(pdf.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(csv.getResponse().getContentType()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(csv.getResponse().getHeader("Content-Disposition"))
                .isEqualTo("attachment; filename=\"reporte-individual-2026-I-0109990010.csv\"");
        assertThat(csv.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(PEDIDOS).containsExactly("PDF/2026-I/" + DOCENTE, "CSV/2026-I/" + DOCENTE);
        contrato.validar(pdf);
        contrato.validar(csv);
    }

    @Test
    void dadosLosErrores_cuandoPide_entoncesSuCodigoDelCatalogo() throws Exception {
        MvcResult sinPublicacion = pedir(mio("2026-II"), DOCENTE, LECTURA);
        MvcResult sinCarga = pedir(mio("2026-N"), DOCENTE, LECTURA);
        MvcResult sinDocente = pedir(mio("2026-I"), "docente.coordinador.demo", LECTURA);
        MvcResult caido = pedir(mio("2026-Y"), DOCENTE, LECTURA);
        MvcResult lento = pedir(mio("2026-Z"), DOCENTE, LECTURA);
        MvcResult invalido = pedir(mio("p".repeat(21)), DOCENTE, LECTURA);
        MvcResult csvSinDocente =
                pedir(mio("2026-I") + ".csv", "docente.coordinador.demo", LECTURA);

        assertThat(sinPublicacion.getResponse().getStatus()).isEqualTo(409);
        assertThat(sinPublicacion.getResponse().getContentAsString())
                .contains("REPORTING_SIN_PUBLICACION");
        assertThat(sinCarga.getResponse().getStatus()).isEqualTo(404);
        assertThat(sinCarga.getResponse().getContentAsString())
                .contains("REPORTING_DOCENTE_SIN_DISTRIBUTIVO");
        assertThat(sinDocente.getResponse().getStatus()).isEqualTo(409);
        assertThat(sinDocente.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains("REPORTING_CUENTA_SIN_DOCENTE", "Cuenta sin docente")
                .doesNotContain("docente.coordinador.demo");
        assertThat(csvSinDocente.getResponse().getStatus()).isEqualTo(409);
        assertThat(caido.getResponse().getStatus()).isEqualTo(502);
        assertThat(lento.getResponse().getStatus()).isEqualTo(504);
        assertThat(invalido.getResponse().getStatus()).isEqualTo(400);
        for (MvcResult uno :
                List.of(
                        sinPublicacion,
                        sinCarga,
                        sinDocente,
                        caido,
                        lento,
                        invalido,
                        csvSinDocente)) {
            contrato.validar(uno);
        }
    }

    @Test
    void sinMiDistributivoLectura_lasCuatroOperaciones_dan403() throws Exception {
        for (String ruta :
                List.of(
                        "/api/reporting/mi-distributivo/publicaciones",
                        mio("2026-I"),
                        mio("2026-I") + ".pdf",
                        mio("2026-I") + ".csv")) {
            MvcResult conReportes = pedir(ruta, "rectorado.demo", "REPORTES:LECTURA");
            assertThat(conReportes.getResponse().getStatus()).isEqualTo(403);
            contrato.validar(conReportes);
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
        ConsultarMiDistributivo consultarMiDistributivo() {
            return new ConsultarMiDistributivo() {
                @Override
                public List<Publicacion> publicaciones() {
                    return List.of(
                            new Publicacion(
                                    "2026-I",
                                    1,
                                    "a".repeat(64),
                                    Instant.parse("2026-11-18T15:00:00Z"),
                                    "secretaria.demo",
                                    false));
                }

                @Override
                public ReporteIndividual miDistributivo(String periodo, String usuario) {
                    exigir(periodo, usuario);
                    PEDIDOS.add("ver/" + periodo + "/" + usuario);
                    return ReportingContratoTest.reporteDeAna(usuario);
                }

                @Override
                public ArchivoDelReporte descargar(
                        String periodo, Formato formato, String usuario) {
                    exigir(periodo, usuario);
                    PEDIDOS.add(formato + "/" + periodo + "/" + usuario);
                    return new ArchivoDelReporte(
                            formato == Formato.PDF
                                    ? "%PDF-1.7".getBytes(StandardCharsets.US_ASCII)
                                    : "DOCENTE;0109990010\r\n".getBytes(StandardCharsets.UTF_8),
                            formato,
                            "reporte-individual-2026-I-0109990010."
                                    + (formato == Formato.PDF ? "pdf" : "csv"));
                }

                private void exigir(String periodo, String usuario) {
                    if (!DOCENTE.equals(usuario)) {
                        throw new CuentaSinDocente(usuario);
                    }
                    switch (periodo) {
                        case "2026-I" -> {}
                        case "2026-N" -> throw new DocenteSinDistributivo(periodo, 1);
                        case "2026-Y" -> throw new ProcesoConError("identidad caído");
                        case "2026-Z" -> throw new ProcesoSinRespuesta();
                        default -> throw new SinPublicacion(periodo);
                    }
                }
            };
        }
    }
}
