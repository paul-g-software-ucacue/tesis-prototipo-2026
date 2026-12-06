package ec.mdd.validacionocs.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un evento del recorrido (historia 1 del tablero, D-132): una transición del flujo, con el rol con
 * el que actuó quien la hizo. Una devolución de varios parciales da un evento por carrera, cada uno
 * con su observación.
 *
 * @param tipo el tipo de la transición
 * @param desde la etapa de la que sale
 * @param hacia la etapa a la que va
 * @param carrera la carrera, en los envíos y las devoluciones de parciales
 * @param version la versión
 * @param quien la cuenta que actuó, o {@link ProcesoAprobacion#SISTEMA}; en un rechazo en firma, el
 *     firmante que rechazó
 * @param rol el rol con el que actuó, según la copia de la configuración; vacío si fue el sistema
 * @param momento cuándo
 * @param observacion la de una devolución, una devolución desde la revisión, un rechazo en firma o
 *     el motivo de una reforma
 */
public record EventoDelRecorrido(
        TipoDeTransicion tipo,
        TipoDeEtapa desde,
        TipoDeEtapa hacia,
        Optional<String> carrera,
        int version,
        String quien,
        Optional<String> rol,
        Instant momento,
        Optional<String> observacion) {

    /** Exige los datos y la versión desde 1. */
    public EventoDelRecorrido {
        Objects.requireNonNull(tipo, "tipo");
        Objects.requireNonNull(desde, "desde");
        Objects.requireNonNull(hacia, "hacia");
        Objects.requireNonNull(carrera, "carrera");
        Objects.requireNonNull(quien, "quien");
        Objects.requireNonNull(rol, "rol");
        Objects.requireNonNull(momento, "momento");
        Objects.requireNonNull(observacion, "observacion");
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
    }
}
