package ec.mdd.generacion.puertos.entrada;

import java.io.Serial;

/**
 * Las horas de una unidad se confirman, corrigen o quitan solo con el distributivo en
 * BORRADOR_UNIDADES (F08-H02, D-125). Responde {@code GENERACION_FUERA_DE_LA_ETAPA_DE_UNIDADES},
 * con la etapa en los detalles.
 */
public final class FueraDeLaEtapaDeUnidades extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    private final String etapa;

    /**
     * @param etapa la etapa en la que está el distributivo
     */
    public FueraDeLaEtapaDeUnidades(String etapa) {
        super("El distributivo está en " + etapa);
        this.etapa = etapa;
    }

    /** La etapa en la que está el distributivo. */
    public String etapa() {
        return etapa;
    }
}
