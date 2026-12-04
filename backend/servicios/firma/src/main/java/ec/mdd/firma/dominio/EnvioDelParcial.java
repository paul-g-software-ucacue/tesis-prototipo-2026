package ec.mdd.firma.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Un envío del parcial de una carrera, del que se genera un PDF (F09-H01, D-126). Lo registra
 * Aprobación como una transición ENVIO_PARCIAL; su {@code id} es la clave del PDF.
 *
 * @param envio el id de la transición
 * @param periodo el código del periodo
 * @param carrera el código de la carrera
 * @param version la versión del distributivo
 * @param hashParcial el hash del parcial que guardó la transición (D-95)
 * @param enviadoPor quien envió
 * @param enviadoEn cuándo
 */
public record EnvioDelParcial(
        UUID envio,
        String periodo,
        String carrera,
        int version,
        String hashParcial,
        String enviadoPor,
        Instant enviadoEn) {

    private static final Pattern HASH = Pattern.compile("^[0-9a-f]{64}$");

    /** Exige todos los datos, una versión desde 1 y el hash en hexadecimal en minúsculas. */
    public EnvioDelParcial {
        Objects.requireNonNull(envio, "envio");
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(carrera, "carrera");
        Objects.requireNonNull(hashParcial, "hashParcial");
        Objects.requireNonNull(enviadoPor, "enviadoPor");
        Objects.requireNonNull(enviadoEn, "enviadoEn");
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        if (!HASH.matcher(hashParcial).matches()) {
            throw new IllegalArgumentException("El hash del parcial no es un SHA-256");
        }
    }
}
