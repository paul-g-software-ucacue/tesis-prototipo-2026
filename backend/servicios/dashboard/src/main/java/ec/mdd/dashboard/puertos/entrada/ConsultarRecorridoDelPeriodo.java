package ec.mdd.dashboard.puertos.entrada;

import ec.mdd.dashboard.dominio.RecorridoDelPeriodo;

/** El recorrido del periodo para el tablero (historia 1, D-131, D-132). */
public interface ConsultarRecorridoDelPeriodo {

    /**
     * Arma el recorrido en el momento con los datos de sus dueños. Si uno falla, su sección queda
     * sin cargar y lo demás se responde.
     *
     * @param periodo el periodo
     * @return el recorrido
     */
    RecorridoDelPeriodo recorrido(String periodo);
}
