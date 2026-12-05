package ec.mdd.firma.adaptadores.salida;

import static org.assertj.core.api.Assertions.assertThat;

import ec.mdd.firma.dominio.ContenidoDelDocumento.Horas;
import ec.mdd.firma.dominio.ContenidoDelPdfDelParcial;
import ec.mdd.firma.dominio.EnvioDelParcial;
import ec.mdd.firma.dominio.ParcialLeido;
import ec.mdd.firma.dominio.PdfGenerado;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/**
 * El PDF/A-2b del parcial (F09-H01, FR-002 a FR-006, research §5): conforme con veraPDF, con el pie
 * en cada página, el aviso de que no lleva firma y sin campos de firma.
 */
class GeneradorPdfaParcialTest {

    private static final Path SALIDA = Path.of("build", "pdf-del-parcial");
    private static final String HASH = "c0ffee".repeat(10) + "abcd";
    private static final Instant ENVIADO = Instant.parse("2026-12-04T15:32:10Z");
    private static final Horas OCHO =
            new Horas(
                    new BigDecimal("8"),
                    new BigDecimal("4"),
                    BigDecimal.ZERO,
                    new BigDecimal("3"),
                    BigDecimal.ZERO);

    private final GeneradorPdfa generador = new GeneradorPdfa();

    @Test
    void dadoUnParcial_cuandoSeGenera_entoncesEsPdfaDosBConformeYSinCamposDeFirma()
            throws Exception {
        PdfGenerado pdf = generador.generarParcial(contenido(envio(ENVIADO), docentes(2)));
        guardar("parcial-pequeno.pdf", pdf.bytes());

        assertThat(VerificadorPdfa.reglasIncumplidas(pdf.bytes())).isEmpty();
        try (PDDocument documento = Loader.loadPDF(pdf.bytes())) {
            assertThat(documento.getDocumentCatalog().getAcroForm()).isNull();
            assertThat(pdf.paginas()).isEqualTo(documento.getNumberOfPages());
        }
    }

    @Test
    void dadoUnParcialDeCuarentaDocentes_cuandoSeLeeCadaPagina_entoncesTodasTienenElPie()
            throws Exception {
        PdfGenerado pdf = generador.generarParcial(contenido(envio(ENVIADO), docentes(40)));
        guardar("parcial-grande.pdf", pdf.bytes());

        assertThat(pdf.paginas()).isGreaterThan(1);
        assertThat(VerificadorPdfa.reglasIncumplidas(pdf.bytes())).isEmpty();
        try (PDDocument documento = Loader.loadPDF(pdf.bytes())) {
            for (int pagina = 1; pagina <= pdf.paginas(); pagina++) {
                String texto = texto(documento, pagina).replaceAll("\\s+", " ");
                assertThat(texto)
                        .contains("Versión 3")
                        .contains(HASH)
                        .contains("Página " + pagina + " de " + pdf.paginas());
            }
        }
    }

    @Test
    void dadoUnParcial_cuandoSeLee_entoncesTieneElEncabezadoElAvisoElResumenYElDetalle()
            throws Exception {
        PdfGenerado pdf = generador.generarParcial(contenido(envio(ENVIADO), docentes(1)));

        try (PDDocument documento = Loader.loadPDF(pdf.bytes())) {
            String todo = new PDFTextStripper().getText(documento).replaceAll("\\s+", " ");
            assertThat(todo)
                    .contains("Parcial de DESARROLLO DE SOFTWARE (TDS)")
                    .contains("Periodo 2026-I · versión 3 del distributivo")
                    .contains("Enviado por coordinacion.demo el 4 de diciembre de 2026, 10:32")
                    .contains("No lleva firma (D-19)")
                    .contains("Resumen de la carrera")
                    .contains("DOCENTE 01 · 0100000001")
                    .contains("POO-204 · Programación")
                    .contains("Excepción: Dictó la materia tres años")
                    .contains("Afinidad")
                    .contains("VIN-2026-01 · Huertos escolares")
                    .contains("Vinculación");
        }
    }

    @Test
    void dadoUnParcialSinAsignaciones_cuandoSeGenera_entoncesDiceQueNoTieneAsignaciones()
            throws Exception {
        Horas cero =
                new Horas(
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO);
        EnvioDelParcial envio = envio(ENVIADO);
        PdfGenerado pdf =
                generador.generarParcial(
                        new ContenidoDelPdfDelParcial(
                                envio,
                                new ParcialLeido(3, HASH, "ENFERMERÍA", 0, cero, List.of())));

        assertThat(VerificadorPdfa.reglasIncumplidas(pdf.bytes())).isEmpty();
        try (PDDocument documento = Loader.loadPDF(pdf.bytes())) {
            assertThat(new PDFTextStripper().getText(documento))
                    .contains("El parcial no tiene asignaciones.");
        }
    }

    @Test
    void dadoUnTextoConSimbolos_cuandoSeGenera_entoncesSaleEscapado() throws Exception {
        ParcialLeido.Docente docente =
                new ParcialLeido.Docente(
                        "0100000001", "O'NEIL <ANA> & \"LUZ\"", List.of(), List.of(), OCHO);
        PdfGenerado pdf =
                generador.generarParcial(
                        new ContenidoDelPdfDelParcial(
                                envio(ENVIADO),
                                new ParcialLeido(3, HASH, "A&B <C>", 1, OCHO, List.of(docente))));

        try (PDDocument documento = Loader.loadPDF(pdf.bytes())) {
            assertThat(new PDFTextStripper().getText(documento))
                    .contains("O'NEIL <ANA> & \"LUZ\"")
                    .contains("A&B <C>");
        }
    }

    @Test
    void dadosDosEnviosConElMismoContenido_cuandoSeGeneran_entoncesSusHuellasSonDistintas()
            throws Exception {
        List<ParcialLeido.Docente> docentes = docentes(1);
        PdfGenerado primero = generador.generarParcial(contenido(envio(ENVIADO), docentes));
        PdfGenerado segundo =
                generador.generarParcial(contenido(envio(ENVIADO.plusSeconds(3600)), docentes));

        assertThat(sha256(primero.bytes())).isNotEqualTo(sha256(segundo.bytes()));
    }

    private static EnvioDelParcial envio(Instant cuando) {
        return new EnvioDelParcial(
                UUID.randomUUID(), "2026-I", "TDS", 3, HASH, "coordinacion.demo", cuando);
    }

    private static ContenidoDelPdfDelParcial contenido(
            EnvioDelParcial envio, List<ParcialLeido.Docente> docentes) {
        return new ContenidoDelPdfDelParcial(
                envio,
                new ParcialLeido(
                        3, HASH, "DESARROLLO DE SOFTWARE", 2 * docentes.size(), OCHO, docentes));
    }

    private static List<ParcialLeido.Docente> docentes(int cuantos) {
        List<ParcialLeido.Docente> docentes = new ArrayList<>();
        for (int numero = 1; numero <= cuantos; numero++) {
            docentes.add(
                    new ParcialLeido.Docente(
                            String.format("01%08d", numero),
                            String.format("DOCENTE %02d", numero),
                            List.of(
                                    new ParcialLeido.Asignatura(
                                            "POO-204",
                                            "Programación",
                                            "A",
                                            new BigDecimal("4"),
                                            "EXCEPCION",
                                            "Dictó la materia tres años"),
                                    new ParcialLeido.Asignatura(
                                            "BD-301",
                                            "Bases de datos",
                                            "B",
                                            new BigDecimal("4"),
                                            "AFINIDAD",
                                            null)),
                            List.of(
                                    new ParcialLeido.Actividad(
                                            "Tutorías",
                                            "OTRAS_DOCENCIA",
                                            null,
                                            null,
                                            new BigDecimal("4")),
                                    new ParcialLeido.Actividad(
                                            "Proyecto de vinculación",
                                            "VINCULACION",
                                            "VIN-2026-01",
                                            "Huertos escolares",
                                            new BigDecimal("3"))),
                            OCHO));
        }
        return docentes;
    }

    private static String texto(PDDocument documento, int pagina) throws Exception {
        PDFTextStripper lector = new PDFTextStripper();
        lector.setStartPage(pagina);
        lector.setEndPage(pagina);
        return lector.getText(documento);
    }

    private static void guardar(String nombre, byte[] pdf) throws Exception {
        Files.createDirectories(SALIDA);
        Files.write(SALIDA.resolve(nombre), pdf);
    }

    private static String sha256(byte[] contenido) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
    }
}
