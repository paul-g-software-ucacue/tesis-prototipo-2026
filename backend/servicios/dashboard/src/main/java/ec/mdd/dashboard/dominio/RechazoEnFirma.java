package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * El rechazo en firma, mientras Aprobación lo informa: desde el rechazo hasta la congelación
 * siguiente (D-105, D-106).
 *
 * @param orden el orden del paso que rechazó
 * @param rol el rol del paso
 * @param por quién rechazó
 * @param en cuándo
 * @param versionAnulada la versión rechazada
 * @param versionNueva la versión creada por el rechazo, si ya existe
 */
public record RechazoEnFirma(
        int orden,
        String rol,
        String por,
        Instant en,
        int versionAnulada,
        Optional<Integer> versionNueva) {

    /** Valida los datos del rechazo. */
    public RechazoEnFirma {
        if (orden < 1 || versionAnulada < 1) {
            throw new IllegalArgumentException("El orden y la versión anulada empiezan en 1");
        }
        Objects.requireNonNull(rol, "rol");
        Objects.requireNonNull(por, "por");
        Objects.requireNonNull(en, "en");
        Objects.requireNonNull(versionNueva, "versionNueva");
    }
}
