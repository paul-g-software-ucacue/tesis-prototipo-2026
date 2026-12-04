package ec.mdd.generacion.dominio;

import java.util.Objects;

/**
 * La planificación de una unidad en una versión del distributivo (F08-H02, D-125, glosario): las
 * horas que confirma el Gestor de investigación o de vinculación, como actividades no lectivas con
 * proyecto cuyo dueño es la unidad. No tiene estado: la abre y la cierra la etapa {@code
 * BORRADOR_UNIDADES}. Existe desde la primera confirmación de la unidad.
 *
 * @param unidad el código de la unidad orgánica
 */
public record PlanificacionDeUnidad(String unidad) {

    /** Exige la unidad. */
    public PlanificacionDeUnidad {
        Objects.requireNonNull(unidad, "unidad");
    }
}
