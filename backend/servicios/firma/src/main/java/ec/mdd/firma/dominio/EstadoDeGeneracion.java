package ec.mdd.firma.dominio;

/**
 * El estado de la generación del documento firmable (F13-H02) o del PDF de un parcial (F09-H01).
 */
public enum EstadoDeGeneracion {
    /** Pedida y todavía sin resultado. */
    EN_CURSO,
    /** Falló; se puede reintentar. */
    FALLIDA,
    /** El documento quedó registrado; no cambia. */
    GENERADA
}
