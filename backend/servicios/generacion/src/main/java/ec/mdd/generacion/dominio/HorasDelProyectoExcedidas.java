package ec.mdd.generacion.dominio;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * Las horas contra un proyecto pasan las aprobadas del participante, sumando las de las carreras y
 * las de la unidad (F08-H02, D-125). Responde {@code GENERACION_HORAS_DEL_PROYECTO_EXCEDIDAS}.
 */
public final class HorasDelProyectoExcedidas extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    private final BigDecimal aprobadas;
    private final BigDecimal asignadas;

    /**
     * @param aprobadas las horas semanales aprobadas del participante
     * @param asignadas las ya asignadas contra el proyecto, sin la que se rechaza
     */
    public HorasDelProyectoExcedidas(BigDecimal aprobadas, BigDecimal asignadas) {
        super("Las horas pasan las aprobadas del participante en el proyecto");
        this.aprobadas = aprobadas;
        this.asignadas = asignadas;
    }

    /** Las horas semanales aprobadas del participante. */
    public BigDecimal aprobadas() {
        return aprobadas;
    }

    /** Las ya asignadas contra el proyecto, sin la que se rechaza. */
    public BigDecimal asignadas() {
        return asignadas;
    }
}
