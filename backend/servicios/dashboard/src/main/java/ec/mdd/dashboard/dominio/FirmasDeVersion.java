package ec.mdd.dashboard.dominio;

import java.util.List;
import java.util.Objects;

/**
 * Las firmas de una versión que llegó a firma, también si se anularon (D-106, D-132).
 *
 * @param version la versión
 * @param anulada si sus firmas se anularon por una versión nueva
 * @param rechazada si un firmante la rechazó
 * @param pasos la cadena, en orden
 */
public record FirmasDeVersion(
        int version, boolean anulada, boolean rechazada, List<PasoDeFirma> pasos) {

    /** Exige la versión desde 1 y copia los pasos. */
    public FirmasDeVersion {
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        pasos = List.copyOf(Objects.requireNonNull(pasos, "pasos"));
    }
}
