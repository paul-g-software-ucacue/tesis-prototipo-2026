package ec.mdd.firma.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** El PDF registrado de un envío del parcial (F09-H01, data-model.md). */
class PdfDelParcialTest {

    private static final UUID ENVIO = UUID.randomUUID();
    private static final String SHA = "b".repeat(64);
    private static final Instant CUANDO = Instant.parse("2026-12-04T15:32:20Z");

    @Test
    void dadoUnPdf_cuandoSeRegistra_entoncesSuArchivoSeNombraPorSuHuella() {
        PdfDelParcial pdf =
                new PdfDelParcial(ENVIO, SHA, "documentos/" + SHA + ".pdf", 1024, 3, CUANDO);

        assertThat(pdf.archivo()).isEqualTo("documentos/" + SHA + ".pdf");
        assertThat(pdf.paginas()).isEqualTo(3);
    }

    @Test
    void dadoUnTamanoOUnasPaginasEnCero_cuandoSeRegistra_entoncesSeRechaza() {
        assertThatThrownBy(() -> new PdfDelParcial(ENVIO, SHA, "a.pdf", 0, 1, CUANDO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PdfDelParcial(ENVIO, SHA, "a.pdf", 1, 0, CUANDO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadaUnaHuellaInvalida_cuandoSeRegistra_entoncesSeRechaza() {
        assertThatThrownBy(() -> new PdfDelParcial(ENVIO, "XYZ", "a.pdf", 1, 1, CUANDO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
