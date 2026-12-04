package ec.mdd.validacionocs.adaptadores.entrada;

import ec.mdd.validacionocs.dominio.ProcesoAprobacion;
import ec.mdd.validacionocs.dominio.TipoDeTransicion;
import ec.mdd.validacionocs.dominio.Transicion;
import ec.mdd.validacionocs.puertos.salida.RepositorioProceso;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * El último envío de cada carrera de un proceso en memoria (F09-H01), para los dobles del
 * repositorio. El id sale de la transición, siempre el mismo para la misma transición.
 */
public final class EnviosEnMemoria {

    private EnviosEnMemoria() {}

    /** El último envío de cada carrera, con {@code conPdf}. */
    public static Map<String, RepositorioProceso.UltimoEnvio> ultimos(
            Optional<ProcesoAprobacion> proceso) {
        Map<String, RepositorioProceso.UltimoEnvio> ultimos = new LinkedHashMap<>();
        proceso.ifPresent(
                uno -> {
                    int numero = 0;
                    for (Transicion transicion : uno.transiciones()) {
                        numero++;
                        if (transicion.tipo() == TipoDeTransicion.ENVIO_PARCIAL) {
                            ultimos.put(
                                    transicion.carrera().orElseThrow(),
                                    new RepositorioProceso.UltimoEnvio(id(uno, numero), true));
                        }
                    }
                });
        return ultimos;
    }

    /** El id de la transición número {@code numero} del proceso. */
    public static UUID id(ProcesoAprobacion proceso, int numero) {
        return UUID.nameUUIDFromBytes(
                (proceso.periodo() + "/" + numero).getBytes(StandardCharsets.UTF_8));
    }
}
