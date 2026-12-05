package ec.mdd.firma.dominio;

import java.io.Serial;

/**
 * El envío no es de ese periodo, no tiene generación o no tiene el PDF generado (F09-H01): el 404
 * común, {@code COMUN_RECURSO_NO_ENCONTRADO}.
 */
public final class EnvioSinPdf extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    /** Sin datos. */
    public EnvioSinPdf() {
        super("EnvioSinPdf");
    }
}
