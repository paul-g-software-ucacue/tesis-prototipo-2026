package ec.mdd.reporting.dominio;

/**
 * El docente ya acusó recibo de la versión publicada vigente (F21-H02, FR-005, D-123): el acuse no
 * se registra dos veces, aunque los dos pedidos lleguen a la vez. Lleva el acuse existente para
 * responder con su versión y su fecha.
 */
public class AcuseYaRegistrado extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final transient Acuse acuse;

    /**
     * @param acuse el acuse que ya estaba registrado
     */
    public AcuseYaRegistrado(Acuse acuse) {
        super(
                "El docente ya acusó recibo de la versión "
                        + acuse.version()
                        + " del periodo "
                        + acuse.periodo()
                        + ".");
        this.acuse = acuse;
    }

    /** El acuse que ya estaba registrado. */
    public Acuse acuse() {
        return acuse;
    }
}
