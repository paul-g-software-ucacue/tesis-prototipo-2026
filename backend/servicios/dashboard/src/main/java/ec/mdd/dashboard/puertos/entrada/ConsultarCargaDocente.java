package ec.mdd.dashboard.puertos.entrada;

import ec.mdd.dashboard.dominio.CargaDocenteDelTablero;

/** La carga docente de un periodo, para el tablero (D-134). */
public interface ConsultarCargaDocente {

    /**
     * La arma en el momento con los datos de Generación, sin guardar nada.
     *
     * @param periodo el código del periodo
     * @return la carga; sin distributivo, {@code creado} en falso
     */
    CargaDocenteDelTablero carga(String periodo);
}
