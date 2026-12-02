package ec.mdd.reporting.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.eventos.ProcesoConError;
import ec.mdd.plataforma.eventos.ProcesoSinRespuesta;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.dominio.AcuseYaRegistrado;
import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.DocenteSinDistributivo;
import ec.mdd.reporting.dominio.EstadoDelAcuse;
import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.ReporteIndividual;
import ec.mdd.reporting.dominio.SeguimientoDeAcuses;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.entrada.ConsultarAcuses;
import ec.mdd.reporting.puertos.entrada.ConsultarMiDistributivo;
import ec.mdd.reporting.puertos.entrada.DescargarReporte.ArchivoDelReporte;
import ec.mdd.reporting.puertos.entrada.RegistrarAcuse;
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
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * «Mi distributivo» cumple su contrato (F21-H01, RF-51, D-122): solo con MI_DISTRIBUTIVO:LECTURA,
 * el docente sale del token y nunca de la ruta, y los errores del reporte individual más la cuenta
 * sin docente. Desde F21-H02 (D-123), el acuse: su estado con la lectura, su registro con
 * MI_DISTRIBUTIVO:ESCRITURA, una sola vez por versión, y nada del pedido elige el docente ni la
 * versión.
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
    private static final String ESCRITURA = "MI_DISTRIBUTIVO:ESCRITURA";
    private static final Instant PUBLICADA = Instant.parse("2026-11-18T15:00:00Z");
    private static final Instant ACUSADO = Instant.parse("2026-12-01T15:00:00Z");
    private static final Publicacion VERSION_1 =
            new Publicacion("2026-I", 1, "a".repeat(64), PUBLICADA, "secretaria.demo", false);
    private static final Publicacion VERSION_2 =
            new Publicacion("2026-I", 2, "a".repeat(64), PUBLICADA, "secretaria.demo", false);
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

    private static String acuse(String periodo) {
        return mio(periodo) + "/acuse";
    }

    @Test
    void dadoElDocente_cuandoConsultaSuAcuse_entoncesPendienteRegistradoOConAnterior()
            throws Exception {
        MvcResult pendiente = pedir(acuse("2026-I"), DOCENTE, LECTURA);
        MvcResult registrado = pedir(acuse("2026-R"), DOCENTE, LECTURA);
        MvcResult conAnterior = pedir(acuse("2026-V"), DOCENTE, LECTURA);

        assertThat(pendiente.getResponse().getStatus()).isEqualTo(200);
        assertThat(pendiente.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(pendiente.getResponse().getContentAsString()).isEqualTo("{\"version\":1}");
        assertThat(registrado.getResponse().getContentAsString())
                .contains("\"acuse\":{\"version\":1,\"registradoEn\":\"2026-12-01T15:00:00Z\"}")
                .doesNotContain("anterior", "a".repeat(64));
        assertThat(conAnterior.getResponse().getContentAsString())
                .contains("\"version\":2", "\"anterior\":{\"version\":1")
                .doesNotContain("\"acuse\"");
        assertThat(PEDIDOS)
                .containsExactly(
                        "estado/2026-I/" + DOCENTE,
                        "estado/2026-R/" + DOCENTE,
                        "estado/2026-V/" + DOCENTE);
        for (MvcResult uno : List.of(pendiente, registrado, conAnterior)) {
            contrato.validar(uno);
        }
    }

    @Test
    void dadoElDocente_cuandoAcusa_entonces201ConSuAcuseDeLaVersionVigente() throws Exception {
        MvcResult acusado = pedir(post(acuse("2026-I")), DOCENTE, ESCRITURA);

        assertThat(acusado.getResponse().getStatus()).isEqualTo(201);
        assertThat(acusado.getResponse().getContentAsString())
                .contains(
                        "\"version\":1",
                        "\"identificacion\":\"0109990341\"",
                        "\"registradoPor\":\"docente.demo\"")
                .doesNotContain("a".repeat(64));
        assertThat(PEDIDOS).containsExactly("acusar/2026-I/" + DOCENTE);
        contrato.validar(acusado);
    }

    @Test
    void dadoUnPedidoConOtraIdentificacionYOtraVersion_cuandoAcusa_entoncesIgualElSuyoDeLaVigente()
            throws Exception {
        // SC-003: ni el cuerpo ni la URL eligen el docente ni la versión.
        MvcResult acusado =
                pedir(
                        post(acuse("2026-I"))
                                .param("identificacion", "0109990010")
                                .param("version", "2")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"identificacion\":\"0109990010\",\"version\":2}"),
                        DOCENTE,
                        ESCRITURA);

        assertThat(acusado.getResponse().getStatus()).isEqualTo(201);
        assertThat(acusado.getResponse().getContentAsString())
                .contains("\"identificacion\":\"0109990341\"", "\"version\":1");
        assertThat(PEDIDOS).containsExactly("acusar/2026-I/" + DOCENTE);
    }

    @Test
    void dadosLosErroresDelAcuse_cuandoAcusa_entoncesSuCodigoDelCatalogo() throws Exception {
        MvcResult yaRegistrado = pedir(post(acuse("2026-R")), DOCENTE, ESCRITURA);
        MvcResult sinPublicacion = pedir(post(acuse("2026-II")), DOCENTE, ESCRITURA);
        MvcResult sinCarga = pedir(post(acuse("2026-N")), DOCENTE, ESCRITURA);
        MvcResult sinDocente = pedir(post(acuse("2026-I")), "docente.coordinador.demo", ESCRITURA);
        MvcResult caido = pedir(post(acuse("2026-Y")), DOCENTE, ESCRITURA);
        MvcResult lento = pedir(post(acuse("2026-Z")), DOCENTE, ESCRITURA);
        MvcResult invalido = pedir(post(acuse("p".repeat(21))), DOCENTE, ESCRITURA);

        assertThat(yaRegistrado.getResponse().getStatus()).isEqualTo(409);
        assertThat(yaRegistrado.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .contains(
                        "REPORTING_ACUSE_YA_REGISTRADO",
                        "\"campo\":\"version\"",
                        "\"campo\":\"registradoEn\"",
                        "2026-12-01T15:00:00Z");
        assertThat(sinPublicacion.getResponse().getStatus()).isEqualTo(409);
        assertThat(sinCarga.getResponse().getStatus()).isEqualTo(404);
        assertThat(sinDocente.getResponse().getContentAsString())
                .contains("REPORTING_CUENTA_SIN_DOCENTE");
        assertThat(caido.getResponse().getStatus()).isEqualTo(502);
        assertThat(lento.getResponse().getStatus()).isEqualTo(504);
        assertThat(invalido.getResponse().getStatus()).isEqualTo(400);
        for (MvcResult uno :
                List.of(
                        yaRegistrado,
                        sinPublicacion,
                        sinCarga,
                        sinDocente,
                        caido,
                        lento,
                        invalido)) {
            contrato.validar(uno);
        }
    }

    @Test
    void sinLosPermisosDelAcuse_consultarYRegistrar_dan403() throws Exception {
        MvcResult soloLectura = pedir(post(acuse("2026-I")), DOCENTE, LECTURA);
        MvcResult conReportes = pedir(acuse("2026-I"), "rectorado.demo", "REPORTES:LECTURA");
        MvcResult conAcuses = pedir(post(acuse("2026-I")), "vicerrectorado.demo", "ACUSES:LECTURA");

        for (MvcResult uno : List.of(soloLectura, conReportes, conAcuses)) {
            assertThat(uno.getResponse().getStatus()).isEqualTo(403);
            contrato.validar(uno);
        }
        assertThat(PEDIDOS).isEmpty();
    }

    private MvcResult pedir(String ruta, String usuario, String permiso) throws Exception {
        return pedir(get(ruta), usuario, permiso);
    }

    private MvcResult pedir(MockHttpServletRequestBuilder pedido, String usuario, String permiso)
            throws Exception {
        return mvc.perform(
                        pedido.with(
                                jwt().jwt(token -> token.subject(usuario))
                                        .authorities(
                                                new SimpleGrantedAuthority("PERMISO_" + permiso))))
                .andReturn();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarAcuses consultarAcuses() {
            return new ConsultarAcuses() {
                @Override
                public EstadoDelAcuse mio(String periodo, String usuario) {
                    exigirDocente(periodo, usuario);
                    PEDIDOS.add("estado/" + periodo + "/" + usuario);
                    return switch (periodo) {
                        case "2026-R" -> EstadoDelAcuse.de(VERSION_1, List.of(acusado(VERSION_1)));
                        case "2026-V" -> EstadoDelAcuse.de(VERSION_2, List.of(acusado(VERSION_1)));
                        default -> EstadoDelAcuse.de(VERSION_1, List.of());
                    };
                }

                @Override
                public List<Publicacion> publicaciones() {
                    throw new UnsupportedOperationException();
                }

                @Override
                public SeguimientoDeAcuses seguimiento(String periodo) {
                    throw new UnsupportedOperationException();
                }
            };
        }

        @Bean
        RegistrarAcuse registrarAcuse() {
            return (periodo, usuario) -> {
                exigirDocente(periodo, usuario);
                if ("2026-R".equals(periodo)) {
                    throw new AcuseYaRegistrado(acusado(VERSION_1));
                }
                PEDIDOS.add("acusar/" + periodo + "/" + usuario);
                return acusado(VERSION_1);
            };
        }

        private static Acuse acusado(Publicacion publicacion) {
            return Acuse.de(publicacion, "0109990341", DOCENTE, ACUSADO);
        }

        private static void exigirDocente(String periodo, String usuario) {
            if (!DOCENTE.equals(usuario)) {
                throw new CuentaSinDocente(usuario);
            }
            switch (periodo) {
                case "2026-I", "2026-R", "2026-V" -> {}
                case "2026-N" -> throw new DocenteSinDistributivo(periodo, 1);
                case "2026-Y" -> throw new ProcesoConError("identidad caído");
                case "2026-Z" -> throw new ProcesoSinRespuesta();
                default -> throw new SinPublicacion(periodo);
            }
        }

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
