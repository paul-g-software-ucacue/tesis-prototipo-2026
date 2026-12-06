package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.CarreraDelRecorrido;
import java.util.List;

/** Las carreras con su sede, de Académico, para filtrar el tablero por unidad (D-132). */
public interface CarrerasConSede {

    /**
     * Todas las carreras.
     *
     * @return las carreras con su nombre y su sede
     * @throws FuenteNoDisponible si Académico no responde o responde algo fuera de su esquema
     */
    List<CarreraDelRecorrido> carreras();
}
