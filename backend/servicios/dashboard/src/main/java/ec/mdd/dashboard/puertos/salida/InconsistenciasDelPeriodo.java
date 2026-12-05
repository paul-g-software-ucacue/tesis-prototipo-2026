package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import java.util.Optional;

/** La cuenta de inconsistencias abiertas, de Generación (D-130). */
public interface InconsistenciasDelPeriodo {

    /**
     * @param periodo el código del periodo
     * @return la cuenta de la versión vigente; vacía si el periodo no tiene distributivo
     * @throws FuenteNoDisponible si Generación no la puede dar
     */
    Optional<InconsistenciasAbiertas> abiertas(String periodo);
}
