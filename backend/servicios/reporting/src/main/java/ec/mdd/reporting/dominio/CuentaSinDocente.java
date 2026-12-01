package ec.mdd.reporting.dominio;

/**
 * La cuenta de la sesión no está asociada a un docente, así que no hay un «Mi distributivo» que
 * mostrar (F21-H01, FR-008, D-122). Lo resuelve el administrador, asociando la cuenta a la persona.
 */
public class CuentaSinDocente extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param usuario el usuario de la sesión, solo para el log
     */
    public CuentaSinDocente(String usuario) {
        super("La cuenta " + usuario + " no está asociada a un docente.");
    }
}
