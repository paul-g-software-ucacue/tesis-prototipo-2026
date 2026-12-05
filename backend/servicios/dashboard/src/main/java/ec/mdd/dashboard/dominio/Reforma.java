package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.Objects;

/**
 * La reforma en curso (D-113): la versión publicada sigue vigente hasta que se publique la de la
 * reforma.
 *
 * @param versionPublicada la versión publicada que se reforma
 * @param version la versión de la reforma
 * @param iniciadaEn cuándo se inició
 */
public record Reforma(int versionPublicada, int version, Instant iniciadaEn) {

    /** Valida las versiones y la fecha. */
    public Reforma {
        if (versionPublicada < 1 || version < 1) {
            throw new IllegalArgumentException("Las versiones empiezan en 1");
        }
        Objects.requireNonNull(iniciadaEn, "iniciadaEn");
    }
}
