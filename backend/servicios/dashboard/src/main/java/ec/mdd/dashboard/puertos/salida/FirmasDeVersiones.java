package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.FirmasDeVersion;
import java.util.Optional;

/** Las firmas de una versión, de Firma (D-120, D-132). */
public interface FirmasDeVersiones {

    /**
     * La cadena de la versión con el estado, el rótulo, el firmante y la fecha de cada paso.
     *
     * @param periodo el periodo
     * @param version la versión
     * @return las firmas; vacío si la versión no tiene documento
     * @throws FuenteNoDisponible si Firma no responde o responde algo fuera de su esquema
     */
    Optional<FirmasDeVersion> firmas(String periodo, int version);
}
