package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Caso de uso: la planificación de una unidad en el periodo (F08-H02, D-125). Refleja {@code
 * consultarPlanificacionDeUnidad}.
 */
public interface ConsultarPlanificacionDeUnidad {

    /**
     * La planificación de la unidad.
     *
     * @param unidadPropia la única unidad que puede ver; vacío, cualquiera (D-124)
     * @throws OtraUnidad si la unidad no es la propia
     */
    Planificacion planificacion(String periodo, String unidad, Optional<String> unidadPropia);

    /**
     * Lo que muestra la pantalla de proyectos.
     *
     * @param creado si el periodo tiene distributivo
     * @param etapaAbierta si el distributivo está en BORRADOR_UNIDADES
     * @param confirmaciones las horas confirmadas por la unidad
     * @param deLasCarreras las horas que las carreras asignaron contra un proyecto
     */
    record Planificacion(
            boolean creado,
            boolean etapaAbierta,
            List<ActividadNoLectiva> confirmaciones,
            List<HorasDeCarrera> deLasCarreras) {

        /** Copia las listas. */
        public Planificacion {
            confirmaciones = List.copyOf(confirmaciones);
            deLasCarreras = List.copyOf(deLasCarreras);
        }
    }

    /**
     * Las horas de una carrera contra un proyecto: solo el código de la carrera y las horas (D-82).
     */
    record HorasDeCarrera(String docente, String proyecto, String carrera, BigDecimal horas) {}
}
