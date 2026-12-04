package ec.mdd.generacion.puertos.entrada;

import java.util.Objects;
import java.util.Optional;

/**
 * Lo que pide el Gestor al quitar una confirmación de su unidad (F08-H02, D-125).
 *
 * @param periodo el código del periodo
 * @param unidad la unidad dueña de la planificación
 * @param docente la identificación del docente
 * @param actividad el código de la actividad
 * @param proyecto el código del proyecto
 * @param unidadPropia la única unidad que puede tocar; vacío, cualquiera (D-124)
 * @param quien el usuario que quita
 */
public record ConfirmacionQuitada(
        String periodo,
        String unidad,
        String docente,
        String actividad,
        String proyecto,
        Optional<String> unidadPropia,
        String quien) {

    /** Exige los datos. */
    public ConfirmacionQuitada {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(unidad, "unidad");
        Objects.requireNonNull(docente, "docente");
        Objects.requireNonNull(actividad, "actividad");
        Objects.requireNonNull(proyecto, "proyecto");
        Objects.requireNonNull(unidadPropia, "unidadPropia");
        Objects.requireNonNull(quien, "quien");
    }
}
