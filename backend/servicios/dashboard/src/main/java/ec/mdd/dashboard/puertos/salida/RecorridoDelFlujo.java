package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.Recorrido;
import java.util.Optional;

/** El recorrido del distributivo, de Aprobación (D-132). */
public interface RecorridoDelFlujo {

    /**
     * Los tramos con su plazo y los eventos con el rol de quien actuó, con su cuenta como nombre.
     *
     * @param periodo el periodo
     * @return el recorrido; vacío si el periodo no tiene distributivo
     * @throws FuenteNoDisponible si Aprobación no responde o responde algo fuera de su esquema
     */
    Optional<Recorrido> recorrido(String periodo);
}
