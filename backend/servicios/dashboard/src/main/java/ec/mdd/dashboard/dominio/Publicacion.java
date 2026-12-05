package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.Objects;

/**
 * La publicación del distributivo (D-111).
 *
 * @param version la versión publicada
 * @param en cuándo se publicó
 */
public record Publicacion(int version, Instant en) {

    /** Valida la versión y la fecha. */
    public Publicacion {
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        Objects.requireNonNull(en, "en");
    }
}
