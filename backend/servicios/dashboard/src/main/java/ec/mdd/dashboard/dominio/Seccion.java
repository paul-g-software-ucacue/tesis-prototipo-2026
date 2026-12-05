package ec.mdd.dashboard.dominio;

/** Una sección del estado del periodo que se lee de su dueño (D-130). */
public enum Seccion {
    /** El flujo del distributivo, de Aprobación. */
    FLUJO,
    /** El documento firmable y su cadena, de Firma. */
    FIRMAS,
    /** La cuenta de inconsistencias abiertas, de Generación. */
    INCONSISTENCIAS
}
