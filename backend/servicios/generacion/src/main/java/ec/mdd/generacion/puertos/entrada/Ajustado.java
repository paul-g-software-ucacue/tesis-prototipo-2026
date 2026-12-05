package ec.mdd.generacion.puertos.entrada;

import java.util.Objects;
import java.util.Optional;

/**
 * El resultado de la operación de la carrera, con el ajuste que quedó (F11-H01, D-127).
 *
 * @param resultado lo que devuelve la operación de la carrera
 * @param ajuste el ajuste; vacío si no se guardó nada, por ejemplo por D-94 o la advertencia de
 *     RN-19
 * @param <T> el resultado de la operación
 */
public record Ajustado<T>(T resultado, Optional<AjusteHecho> ajuste) {

    /** Exige los datos. */
    public Ajustado {
        Objects.requireNonNull(resultado, "resultado");
        Objects.requireNonNull(ajuste, "ajuste");
    }
}
