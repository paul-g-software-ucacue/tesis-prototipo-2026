package ec.mdd.dashboard.dominio;

/** El estado del documento firmable, como lo informa Firma. */
public enum EstadoDelDocumento {
    /** Aprobación todavía no lo pidió, o no se generó. */
    SIN_GENERAR,
    /** Se está generando. */
    EN_CURSO,
    /** La última generación falló. */
    FALLIDA,
    /** Está listo para firmar. */
    GENERADO
}
