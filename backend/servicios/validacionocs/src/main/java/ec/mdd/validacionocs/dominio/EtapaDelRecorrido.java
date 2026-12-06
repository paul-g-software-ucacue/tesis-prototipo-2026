package ec.mdd.validacionocs.dominio;

import java.util.Objects;
import java.util.OptionalInt;

/**
 * Una etapa activa del periodo para el tablero (D-132): las que el distributivo recorre, en orden,
 * para mostrar cuáles ya pasó y cuáles faltan.
 *
 * @param etapa cuál es
 * @param nombre el nombre que ve el usuario
 * @param plazoDias sus días según la configuración que regía al crear el distributivo; vacío en
 *     PUBLICADO
 */
public record EtapaDelRecorrido(TipoDeEtapa etapa, String nombre, OptionalInt plazoDias) {

    /** Exige los datos. */
    public EtapaDelRecorrido {
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(plazoDias, "plazoDias");
    }
}
