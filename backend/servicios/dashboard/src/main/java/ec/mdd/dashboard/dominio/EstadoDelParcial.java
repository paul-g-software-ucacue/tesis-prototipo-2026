package ec.mdd.dashboard.dominio;

/** En qué va el parcial de una carrera, como lo informa Aprobación (FR-003). */
public enum EstadoDelParcial {
    /** Todavía no se envió. */
    EN_ELABORACION,
    /** Enviado a consolidación. */
    ENVIADO,
    /** Devuelto a la carrera con una observación. */
    DEVUELTO
}
