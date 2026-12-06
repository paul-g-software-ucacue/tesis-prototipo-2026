package ec.mdd.dashboard.puertos.entrada;

import ec.mdd.dashboard.dominio.AvanceDelPeriodo;

/** El avance por carrera de un periodo, para el tablero (D-133). */
public interface ConsultarAvanceDelPeriodo {

    /**
     * Lo arma en el momento con los datos de Aprobación y Generación, sin guardar nada.
     *
     * @param periodo el código del periodo
     * @return el avance; sin distributivo, {@code creado} en falso
     */
    AvanceDelPeriodo avance(String periodo);
}
