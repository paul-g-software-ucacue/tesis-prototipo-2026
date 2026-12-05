package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.ConsolidadoDelPeriodo;
import java.util.Optional;

/** El consolidado de un periodo (RF-32). */
public interface ConsultarConsolidado {

    /**
     * Lo calcula al abrirlo, sin guardar nada.
     *
     * @param periodo el código del periodo
     * @return el consolidado; vacío si no tiene distributivo
     * @throws PeriodoNoEncontrado si el periodo no existe
     */
    ConsolidadoDelPeriodo consolidado(String periodo);

    /**
     * Por qué se creó una versión (F11-H01, D-127): la pantalla dice «Versión N · ajuste del
     * Vicerrector».
     *
     * @param periodo el código del periodo
     * @param numero el número de la versión
     * @return vacío en la versión 1
     */
    default Optional<MotivoDeVersion> motivoDeLaVersion(String periodo, int numero) {
        return Optional.empty();
    }
}
