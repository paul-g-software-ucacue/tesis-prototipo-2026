package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.InconsistenciasPorCarrera;
import java.util.Optional;

/** Las inconsistencias por carrera, de Generación (D-133). */
public interface InconsistenciasDeCadaCarrera {

    /**
     * @param periodo el código del periodo
     * @return las de la versión vigente; vacías si el periodo no tiene distributivo
     * @throws FuenteNoDisponible si Generación no las puede dar
     */
    Optional<InconsistenciasPorCarrera> porCarrera(String periodo);
}
