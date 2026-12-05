package ec.mdd.dashboard.dominio;

import java.util.Objects;

/**
 * El parcial de una carrera en el distributivo (FR-003).
 *
 * @param carrera el código de la carrera
 * @param nombre su nombre, o su código si no se pudo leer
 * @param estado en qué va
 */
public record ParcialDeCarrera(String carrera, String nombre, EstadoDelParcial estado) {

    /** Valida que estén los tres datos. */
    public ParcialDeCarrera {
        Objects.requireNonNull(carrera, "carrera");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(estado, "estado");
    }
}
