package ec.mdd.dashboard.puertos.salida;

import java.util.Map;

/** El nombre de cada carrera, de Académico (D-130). */
public interface NombresDeCarreras {

    /**
     * @return el nombre de cada carrera, por código
     * @throws FuenteNoDisponible si Académico no los puede dar
     */
    Map<String, String> nombres();
}
