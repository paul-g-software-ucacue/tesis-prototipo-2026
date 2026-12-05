package ec.mdd.validacionocs.dominio;

/**
 * Devolver desde la revisión cuando la copia de la configuración del distributivo no lo admite:
 * EN_REVISION_VRA sin devolución o EN_CONSOLIDACION desactivada (F11-H02, D-129). Lo traduce el
 * catálogo de errores.
 */
public final class RevisionSinDevolucion extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Sin datos: el código del catálogo lo dice todo. */
    public RevisionSinDevolucion() {
        super("RevisionSinDevolucion");
    }
}
