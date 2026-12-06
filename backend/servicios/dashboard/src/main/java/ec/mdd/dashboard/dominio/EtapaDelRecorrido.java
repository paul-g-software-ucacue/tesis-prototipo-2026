package ec.mdd.dashboard.dominio;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Una etapa activa del periodo, como la da Aprobación (D-132): el tablero muestra las que el
 * distributivo ya pasó y las que faltan.
 *
 * @param etapa su código
 * @param nombre el nombre que ve el usuario
 * @param plazoDias sus días; vacío en PUBLICADO
 */
public record EtapaDelRecorrido(String etapa, String nombre, OptionalInt plazoDias) {

    /** Exige los datos. */
    public EtapaDelRecorrido {
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(plazoDias, "plazoDias");
    }
}
