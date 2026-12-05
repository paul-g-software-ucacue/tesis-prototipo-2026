package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.plataforma.eventos.ProcesoConError;
import ec.mdd.plataforma.eventos.ProcesoSinRespuesta;
import java.util.function.Supplier;

/**
 * Lee de otro proceso y traduce sus fallas a {@link FuenteNoDisponible} (D-130): que no responda,
 * que responda un error o que responda algo que no cumple su esquema (principio XIV). Así el caso
 * de uso no depende de la plataforma de eventos.
 */
final class Lectura {

    private Lectura() {}

    /**
     * @param dueno el proceso dueño, para el mensaje
     * @param lectura la consulta y su traducción
     * @return lo leído
     * @throws FuenteNoDisponible si falla
     */
    static <T> T de(String dueno, Supplier<T> lectura) {
        try {
            return lectura.get();
        } catch (ProcesoConError | ProcesoSinRespuesta falla) {
            throw new FuenteNoDisponible(dueno + " no respondió el estado del periodo", falla);
        } catch (IllegalArgumentException | NullPointerException | IllegalStateException invalida) {
            throw new FuenteNoDisponible(dueno + " respondió algo fuera de su esquema", invalida);
        }
    }
}
