package ec.mdd.dashboard.dominio;

/** El tipo de una transición del flujo, como lo informa Aprobación (D-132). */
public enum TipoDeEvento {
    ENVIO_PARCIAL,
    PASO_DE_ETAPA,
    DEVOLUCION,
    RECHAZO_EN_FIRMA,
    VERSION_NUEVA,
    REFORMA,
    DEVOLUCION_DE_REVISION
}
