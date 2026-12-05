package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.Ajuste;
import java.util.List;
import java.util.Optional;

/**
 * La versión vigente y sus ajustes, del más reciente al más viejo (F11-H01, D-127).
 *
 * @param version su número
 * @param motivo por qué se creó; vacío en la versión 1
 * @param ajustes vacía si la vigente no es de ajuste
 */
public record AjustesDeLaVersion(
        int version, Optional<MotivoDeVersion> motivo, List<Ajuste> ajustes) {

    /** Copia la lista. */
    public AjustesDeLaVersion {
        ajustes = List.copyOf(ajustes);
    }
}
