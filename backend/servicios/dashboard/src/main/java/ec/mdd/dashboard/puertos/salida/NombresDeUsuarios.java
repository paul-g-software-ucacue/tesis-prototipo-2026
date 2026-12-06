package ec.mdd.dashboard.puertos.salida;

import java.util.List;
import java.util.Map;

/** Los nombres para mostrar de las cuentas, de Usuarios (D-132). */
public interface NombresDeUsuarios {

    /**
     * El nombre de cada cuenta que existe.
     *
     * @param usuarios de 1 a 200 cuentas
     * @return el nombre por cuenta; sin las que no existen
     * @throws FuenteNoDisponible si Usuarios no responde o responde algo fuera de su esquema
     */
    Map<String, String> nombres(List<String> usuarios);
}
