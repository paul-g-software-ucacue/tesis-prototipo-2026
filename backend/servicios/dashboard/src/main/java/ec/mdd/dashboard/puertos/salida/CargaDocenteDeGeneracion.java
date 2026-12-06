package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.CargaDocente;
import java.util.Optional;

/** La carga de cada docente, de Generación (D-134). */
public interface CargaDocenteDeGeneracion {

    /**
     * @param periodo el código del periodo
     * @return la de la versión vigente; vacía si el periodo no tiene distributivo
     * @throws FuenteNoDisponible si Generación no la puede dar
     */
    Optional<CargaDocente> carga(String periodo);
}
