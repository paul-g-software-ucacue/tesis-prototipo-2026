package ec.mdd.generacion.puertos.entrada;

import java.io.Serial;

/**
 * El consolidado se ajusta solo con el distributivo en EN_REVISION_VRA (F11-H01, D-127). Responde
 * {@code GENERACION_FUERA_DE_LA_REVISION}, con la etapa en los detalles.
 */
public final class FueraDeLaRevision extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    private final String etapa;

    /**
     * @param etapa la etapa en la que está el distributivo
     */
    public FueraDeLaRevision(String etapa) {
        super("El distributivo está en " + etapa);
        this.etapa = etapa;
    }

    /** La etapa en la que está el distributivo. */
    public String etapa() {
        return etapa;
    }
}
