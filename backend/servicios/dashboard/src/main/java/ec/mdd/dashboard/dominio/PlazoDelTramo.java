package ec.mdd.dashboard.dominio;

import java.time.LocalDate;
import java.util.Objects;

/**
 * El plazo de un tramo, como lo evaluó Aprobación (D-114, D-132): el Dashboard no lo recalcula.
 *
 * @param dias los días de la etapa
 * @param fechaLimite la fecha límite
 * @param estado al día de la salida, o a hoy en el tramo actual
 * @param diasVencidos los días que pasaron del límite
 */
public record PlazoDelTramo(
        int dias, LocalDate fechaLimite, EstadoDelPlazo estado, int diasVencidos) {

    /** Exige los datos, días desde 1 y días vencidos solo si está vencido. */
    public PlazoDelTramo {
        Objects.requireNonNull(fechaLimite, "fechaLimite");
        Objects.requireNonNull(estado, "estado");
        if (dias < 1) {
            throw new IllegalArgumentException("Un plazo tiene 1 día o más");
        }
        if (diasVencidos < 0 || (diasVencidos > 0) != (estado == EstadoDelPlazo.VENCIDO)) {
            throw new IllegalArgumentException("Solo un plazo vencido tiene días vencidos");
        }
    }
}
