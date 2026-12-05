package ec.mdd.generacion.puertos.requeridos;

import java.time.Instant;
import java.util.Objects;

/**
 * Lo que responde Aprobación cuando Generación pregunta si se puede ajustar el consolidado ahora
 * (F11-H01, D-127). Es de Generación: Aprobación lo construye sin conocer su dominio.
 */
public sealed interface RevisionParaAjustar {

    /**
     * Se puede: el distributivo está en EN_REVISION_VRA y quien pregunta tiene el rol de la etapa.
     *
     * @param inicio cuándo empezó la revisión en curso
     */
    record Permitida(Instant inicio) implements RevisionParaAjustar {
        /** Exige el inicio. */
        public Permitida {
            Objects.requireNonNull(inicio, "inicio");
        }
    }

    /**
     * El distributivo no está en EN_REVISION_VRA.
     *
     * @param etapa la etapa en la que está
     */
    record FueraDeLaRevision(String etapa) implements RevisionParaAjustar {
        /** Exige la etapa. */
        public FueraDeLaRevision {
            Objects.requireNonNull(etapa, "etapa");
        }
    }

    /** El distributivo está en EN_REVISION_VRA, pero quien pregunta no tiene el rol de la etapa. */
    record RolDeOtraEtapa() implements RevisionParaAjustar {}
}
