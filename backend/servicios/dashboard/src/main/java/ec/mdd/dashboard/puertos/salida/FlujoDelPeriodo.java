package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import java.util.Optional;

/** El flujo del distributivo, de Aprobación (D-130). */
public interface FlujoDelPeriodo {

    /**
     * @param periodo el código del periodo
     * @return el distributivo, con el código de cada carrera como nombre; vacío si el periodo no
     *     tiene distributivo
     * @throws FuenteNoDisponible si Aprobación no lo puede dar
     */
    Optional<DistributivoDelPeriodo> flujo(String periodo);
}
