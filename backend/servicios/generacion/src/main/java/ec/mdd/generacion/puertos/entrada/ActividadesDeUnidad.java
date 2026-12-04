package ec.mdd.generacion.puertos.entrada;

import java.util.List;
import java.util.Objects;

/**
 * Las actividades de la planificación de una unidad, por docente (F08-H02, D-125, FR-014).
 *
 * @param unidad el código de la unidad
 * @param docentes sus docentes, cada uno con sus actividades y sus totales
 */
public record ActividadesDeUnidad(String unidad, List<ActividadesDelDocente> docentes) {

    /** Exige la unidad y copia la lista. */
    public ActividadesDeUnidad {
        Objects.requireNonNull(unidad, "unidad");
        docentes = List.copyOf(docentes);
    }
}
