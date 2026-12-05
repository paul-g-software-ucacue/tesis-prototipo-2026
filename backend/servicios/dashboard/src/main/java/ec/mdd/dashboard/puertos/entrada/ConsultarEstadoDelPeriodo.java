package ec.mdd.dashboard.puertos.entrada;

import ec.mdd.dashboard.dominio.EstadoDelPeriodo;

/** El estado del periodo (F02-H03, D-17, D-130): de solo lectura, sin bitácora (FR-010). */
public interface ConsultarEstadoDelPeriodo {

    /**
     * Arma el estado del periodo en el momento, con los datos de sus dueños. Una sección que no se
     * puede leer queda sin cargar y las demás se responden (FR-008).
     *
     * @param periodo el código del periodo
     * @return el estado del periodo
     */
    EstadoDelPeriodo estado(String periodo);
}
