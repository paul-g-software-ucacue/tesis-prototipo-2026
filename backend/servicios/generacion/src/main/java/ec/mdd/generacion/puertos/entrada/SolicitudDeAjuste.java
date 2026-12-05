package ec.mdd.generacion.puertos.entrada;

import java.util.Objects;
import java.util.Set;

/**
 * Lo común de todo ajuste del Vicerrector (F11-H01, D-127): el periodo, quién, sus roles y por qué.
 *
 * @param periodo el código del periodo
 * @param quien el usuario
 * @param roles sus roles, sin el prefijo del token: Aprobación decide si alguno es el de la etapa
 * @param motivo el motivo, tal como llegó; el dominio lo recorta y exige su largo
 */
public record SolicitudDeAjuste(String periodo, String quien, Set<String> roles, String motivo) {

    /** Exige los datos y copia los roles. */
    public SolicitudDeAjuste {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(quien, "quien");
        roles = Set.copyOf(roles);
    }
}
