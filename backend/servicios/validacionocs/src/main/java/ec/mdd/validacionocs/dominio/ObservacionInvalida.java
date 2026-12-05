package ec.mdd.validacionocs.dominio;

import java.util.Optional;

/**
 * Sin los espacios de los extremos, la observación de una devolución no tiene de 10 a 500
 * caracteres (RF-36). En la devolución de parciales lleva la carrera, para nombrarla en el detalle
 * del error (F12-H05); en la devolución desde la revisión, no (F11-H02, D-129). Responde {@code
 * VALIDACIONOCS_OBSERVACION_INVALIDA}.
 */
public final class ObservacionInvalida extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String carrera;

    /**
     * @param carrera la carrera de la devolución
     */
    public ObservacionInvalida(String carrera) {
        super("ObservacionInvalida");
        this.carrera = carrera;
    }

    /** La observación de una devolución desde la revisión, que no nombra carrera (F11-H02). */
    public ObservacionInvalida() {
        this(null);
    }

    /** La carrera de la devolución; vacía en la devolución desde la revisión. */
    public Optional<String> carrera() {
        return Optional.ofNullable(carrera);
    }
}
