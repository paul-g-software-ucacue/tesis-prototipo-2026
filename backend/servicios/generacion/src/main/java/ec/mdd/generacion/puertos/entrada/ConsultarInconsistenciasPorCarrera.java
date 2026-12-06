package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.InconsistenciasPorCarrera;
import java.util.Optional;

/** Las inconsistencias del panel por carrera, para el tablero (D-133). */
public interface ConsultarInconsistenciasPorCarrera {

    /**
     * Evalúa la versión vigente como el panel y la reparte por carrera, sin guardar nada.
     *
     * @param periodo el código del periodo
     * @return las cuentas; vacío si el periodo no tiene distributivo
     * @throws PeriodoNoEncontrado si el periodo no existe
     * @throws PeriodoSinAbrir si no tiene versión de normativa
     */
    Optional<InconsistenciasPorCarrera> porCarrera(String periodo);
}
