package ec.mdd.dashboard.dominio;

/** La situación del plazo de la etapa actual (D-114). */
public enum EstadoDelPlazo {
    /** Faltan días. */
    A_TIEMPO,
    /** Vence hoy. */
    VENCE_HOY,
    /** Ya venció. */
    VENCIDO
}
