package ec.mdd.validacionocs.puertos.entrada;

import ec.mdd.validacionocs.dominio.RecorridoDelProceso;

/** Consulta el recorrido del distributivo por las etapas (historia 1 del tablero, D-132). */
public interface ConsultarRecorrido {

    /**
     * El recorrido del distributivo actual del periodo, con los plazos evaluados a hoy.
     *
     * @param periodo el periodo
     * @return el recorrido
     * @throws SinDistributivo si el periodo no tiene distributivo
     */
    RecorridoDelProceso recorrido(String periodo);
}
