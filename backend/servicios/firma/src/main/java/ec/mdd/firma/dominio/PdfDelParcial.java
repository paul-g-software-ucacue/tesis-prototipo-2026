package ec.mdd.firma.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * El PDF/A registrado de un envío del parcial (F09-H01, D-126). Se inserta una vez y no cambia
 * (principio VII); el archivo está en el almacén, nombrado por su SHA-256 (D-88).
 *
 * @param envio el envío
 * @param sha256 la huella del archivo
 * @param archivo dónde está, relativo al almacén: {@code documentos/<sha256>.pdf}
 * @param tamano sus bytes
 * @param paginas sus páginas
 * @param generadoEn cuándo se registró
 */
public record PdfDelParcial(
        UUID envio, String sha256, String archivo, int tamano, int paginas, Instant generadoEn) {

    private static final Pattern HUELLA = Pattern.compile("^[0-9a-f]{64}$");

    /** Exige los datos, una huella SHA-256, y el tamaño y las páginas mayores que cero. */
    public PdfDelParcial {
        Objects.requireNonNull(envio, "envio");
        Objects.requireNonNull(sha256, "sha256");
        Objects.requireNonNull(archivo, "archivo");
        Objects.requireNonNull(generadoEn, "generadoEn");
        if (!HUELLA.matcher(sha256).matches()) {
            throw new IllegalArgumentException("La huella no es un SHA-256");
        }
        if (tamano <= 0 || paginas <= 0) {
            throw new IllegalArgumentException("Un PDF tiene bytes y páginas");
        }
    }
}
