package ec.mdd.validacionocs.puertos.entrada;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Si se puede ajustar el consolidado ahora (F11-H01, D-127), en los términos de Aprobación: la
 * etapa, si quien pregunta tiene su rol y cuándo empezó la revisión en curso. Generación lo traduce
 * a su propio tipo.
 *
 * @param etapa la etapa del distributivo; BORRADOR_CARRERA sin proceso o con el de otro
 * @param conElRol si quien pregunta tiene el rol de EN_REVISION_VRA, solo en esa etapa
 * @param inicio cuándo empezó la revisión en curso, solo en EN_REVISION_VRA
 */
public record PermisoDeAjuste(String etapa, boolean conElRol, Optional<Instant> inicio) {

    /** Exige la etapa y el inicio. */
    public PermisoDeAjuste {
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(inicio, "inicio");
    }
}
