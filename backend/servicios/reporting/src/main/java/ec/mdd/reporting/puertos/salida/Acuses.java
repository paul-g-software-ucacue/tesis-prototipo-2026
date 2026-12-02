package ec.mdd.reporting.puertos.salida;

import ec.mdd.reporting.dominio.Acuse;
import java.util.List;
import java.util.Optional;

/**
 * Los acuses de recibo registrados (F21-H02, D-123). Solo se agregan: ninguno se modifica ni se
 * borra (principio VII).
 *
 * <p>«Uno por docente, periodo y versión» lo garantiza la base con su restricción única, no una
 * lectura previa: entre una lectura y el insert, otro pedido del mismo docente podría colarse. Se
 * llama dentro de la transacción de su entrada en la bitácora, para que queden los dos o ninguno.
 */
public interface Acuses {

    /**
     * @param acuse un acuse nuevo
     * @return vacío si se guardó; el que ya estaba de ese docente, periodo y versión si no
     */
    Optional<Acuse> guardarSiNoExiste(Acuse acuse);

    /**
     * @param periodo el código del periodo
     * @return sus acuses, de cualquier versión y docente
     */
    List<Acuse> delPeriodo(String periodo);

    /**
     * @param periodo el código del periodo
     * @param identificacion la identificación del docente
     * @return sus acuses en el periodo, de la versión más reciente a la más antigua
     */
    List<Acuse> delDocente(String periodo, String identificacion);
}
