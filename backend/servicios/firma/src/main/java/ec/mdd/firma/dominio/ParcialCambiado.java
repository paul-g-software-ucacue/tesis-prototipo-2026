package ec.mdd.firma.dominio;

import java.io.Serial;

/**
 * El parcial ya no tiene la versión o el hash del envío: se devolvió y cambió después (F09-H01,
 * FR-013, D-126). Su PDF no se genera, para no imprimir otro contenido con el hash del envío.
 * Responde {@code FIRMA_PARCIAL_CAMBIADO}.
 */
public final class ParcialCambiado extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    /** El motivo que queda en la generación. */
    public static final String MOTIVO = "El parcial cambió después de este envío.";

    /** Sin datos: el motivo es siempre el mismo. */
    public ParcialCambiado() {
        super("ParcialCambiado");
    }
}
