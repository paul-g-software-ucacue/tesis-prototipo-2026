package ec.mdd.generacion.dominio;

/** Qué cambió un ajuste del Vicerrector (F11-H01, D-127). */
public enum TipoDeAjuste {
    /** Propuso o cambió el docente de un paralelo. */
    PROPUESTA_GUARDADA,
    /** Quitó la propuesta de un paralelo. */
    PROPUESTA_QUITADA,
    /** Asignó o cambió una actividad de una carrera o de una unidad. */
    ACTIVIDAD_GUARDADA,
    /** Quitó una actividad de una carrera o de una unidad. */
    ACTIVIDAD_QUITADA,
    /** Justificó una inconsistencia blanda del panel. */
    INCONSISTENCIA_JUSTIFICADA;

    /** Si el ajuste es de una propuesta, siempre de una carrera. */
    boolean dePropuesta() {
        return this == PROPUESTA_GUARDADA || this == PROPUESTA_QUITADA;
    }

    /** Si el ajuste es de una actividad, de una carrera o de una unidad. */
    boolean deActividad() {
        return this == ACTIVIDAD_GUARDADA || this == ACTIVIDAD_QUITADA;
    }
}
