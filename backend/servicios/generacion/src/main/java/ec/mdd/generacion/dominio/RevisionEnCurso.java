package ec.mdd.generacion.dominio;

import java.time.Instant;
import java.util.Objects;

/**
 * La revisión del Vicerrectorado en curso, desde la última vez que el distributivo llegó a
 * EN_REVISION_VRA (F11-H01, D-127). Decide si el siguiente ajuste va a la versión vigente o crea
 * una nueva: una versión por revisión.
 *
 * @param inicio cuándo empezó, según Aprobación
 */
public record RevisionEnCurso(Instant inicio) {

    /** Exige el inicio. */
    public RevisionEnCurso {
        Objects.requireNonNull(inicio, "inicio");
    }

    /**
     * Si la versión vigente ya es la de los ajustes de esta revisión: de ajuste y creada desde que
     * empezó. Una versión de otra revisión, o creada por otro motivo, como el rechazo en firma
     * (D-106), no lo es.
     *
     * @param deAjuste si la vigente se creó por un ajuste
     * @param creadaEn cuándo se creó; nulo en la versión 1
     * @return verdadero si el ajuste va a la vigente
     */
    public boolean incluye(boolean deAjuste, Instant creadaEn) {
        return deAjuste && creadaEn != null && !creadaEn.isBefore(inicio);
    }
}
