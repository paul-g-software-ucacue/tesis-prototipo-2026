package ec.mdd.generacion.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Las horas de clase de un docente en una carrera, la de cada asignatura-paralelo (D-134).
 *
 * @param carrera el código de la carrera
 * @param horas sus horas, mayores que 0
 */
public record HorasEnCarrera(String carrera, BigDecimal horas) {

    /** Exige la carrera y unas horas mayores que 0. */
    public HorasEnCarrera {
        Objects.requireNonNull(carrera, "carrera");
        if (horas == null || horas.signum() <= 0) {
            throw new IllegalArgumentException("Las horas en una carrera deben ser mayores que 0");
        }
    }
}
