package ec.mdd.dashboard.dominio;

import java.time.LocalDate;
import java.util.Objects;

/**
 * El plazo de la etapa actual, tal como lo calcula Aprobación (D-114): el Dashboard no lo
 * recalcula.
 *
 * @param fechaLimite el último día de la etapa
 * @param estado si está a tiempo, vence hoy o venció
 */
public record Plazo(LocalDate fechaLimite, EstadoDelPlazo estado) {

    /** Valida que estén los dos datos. */
    public Plazo {
        Objects.requireNonNull(fechaLimite, "fechaLimite");
        Objects.requireNonNull(estado, "estado");
    }
}
