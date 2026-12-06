package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.CargaDocenteDelPeriodo;
import java.util.Optional;

/** La carga de cada docente en la versión vigente, para el tablero (D-134). Solo lee. */
public interface ConsultarCargaDocente {

    /**
     * @param periodo el código del periodo
     * @return la carga; vacía si el periodo no tiene distributivo
     * @throws PeriodoNoEncontrado si el periodo no existe
     * @throws PeriodoSinAbrir si el periodo no tiene versión de normativa
     */
    Optional<CargaDocenteDelPeriodo> carga(String periodo);
}
