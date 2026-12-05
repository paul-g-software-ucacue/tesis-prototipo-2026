package ec.mdd.validacionocs.dominio;

/**
 * Devolver desde la revisión con el distributivo fuera de EN_REVISION_VRA, también la segunda de
 * dos operaciones a la vez (F11-H02, D-129). Lo traduce el catálogo de errores.
 */
public final class DevolucionFueraDeLaRevision extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Sin datos: el código del catálogo lo dice todo. */
    public DevolucionFueraDeLaRevision() {
        super("DevolucionFueraDeLaRevision");
    }
}
