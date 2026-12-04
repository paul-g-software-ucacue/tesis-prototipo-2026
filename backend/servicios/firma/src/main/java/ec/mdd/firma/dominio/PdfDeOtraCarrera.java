package ec.mdd.firma.dominio;

import java.io.Serial;

/**
 * El PDF es de una carrera que quien pide no alcanza (F09-H01, FR-016, D-64): el mismo 403 común
 * que con cualquier dato de otra carrera.
 */
public final class PdfDeOtraCarrera extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    /** Sin datos: no se dice de qué carrera es. */
    public PdfDeOtraCarrera() {
        super("PdfDeOtraCarrera");
    }
}
