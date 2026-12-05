package ec.mdd.generacion.puertos.entrada;

/**
 * Por qué se creó una versión nueva del distributivo (glosario, {@code VersionDistributivo}). Está
 * en la interfaz publicada y no en el dominio: lo usa Aprobación al ordenar la versión nueva
 * (MD-04, principio V), y Generación al crear la de un ajuste (D-127). La devolución la agrega su
 * historia.
 */
public enum MotivoDeVersion {
    /** El firmante en turno rechazó en firma la versión congelada (F12-H04, D-106). */
    RECHAZO_EN_FIRMA,

    /**
     * El Vicerrector inició una reforma del distributivo publicado (F18-H02, D-113). La anterior no
     * se anula: sigue CONGELADA, como la publicada vigente hasta que se publique la nueva.
     */
    REFORMA,

    /**
     * El primer ajuste del Vicerrector en una revisión (F11-H01, D-127). La anterior no se anula:
     * queda como estaba y deja de ser la vigente.
     */
    AJUSTE
}
