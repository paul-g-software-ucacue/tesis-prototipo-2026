package ec.mdd.generacion.puertos.entrada;

import java.util.List;

/**
 * Las actividades no lectivas de un periodo.
 *
 * @param creado si el periodo tiene distributivo
 * @param carreras una por parcial; vacía sin distributivo
 * @param unidades una por planificación de unidad (D-125); vacía sin ellas o para quien solo ve su
 *     carrera
 */
public record ActividadesDelPeriodo(
        boolean creado, List<ActividadesDeCarrera> carreras, List<ActividadesDeUnidad> unidades) {

    /** Copia las listas. */
    public ActividadesDelPeriodo {
        carreras = List.copyOf(carreras);
        unidades = List.copyOf(unidades);
    }

    /** Sin planificaciones de unidad. */
    public ActividadesDelPeriodo(boolean creado, List<ActividadesDeCarrera> carreras) {
        this(creado, carreras, List.of());
    }
}
