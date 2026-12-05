package ec.mdd.dashboard.dominio;

/** El estado de un paso de la cadena de firmas (D-110). */
public enum EstadoDelPaso {
    /** Firmado. */
    FIRMADO,
    /** Es el turno de este firmante. */
    EN_TURNO,
    /** Espera a los pasos anteriores. */
    PENDIENTE,
    /** Se rechazó en este paso. */
    RECHAZADO
}
