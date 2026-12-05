package ec.mdd.generacion.puertos.entrada;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * El contenido del parcial de una carrera, para su PDF (F09-H01, D-126): sus docentes con sus
 * asignaturas, sus actividades y sus horas por componente en este parcial, sin datos de contacto ni
 * de contrato (principio IX).
 *
 * @param periodo el código del periodo
 * @param carrera el código de la carrera
 * @param nombreCarrera su nombre; el código si Académico no lo tiene
 * @param version el número de la versión vigente
 * @param hash el hash del parcial, el mismo que devuelve {@link
 *     ParcialesDelDistributivo#marcarParcialEnviado}
 * @param paralelos las asignaturas-paralelo vigentes ofertadas de la carrera
 * @param horas las horas del parcial por componente
 * @param docentes cada docente del parcial, por nombre
 */
public record ParcialParaElPdf(
        String periodo,
        String carrera,
        String nombreCarrera,
        int version,
        String hash,
        int paralelos,
        Horas horas,
        List<Docente> docentes) {

    /** Exige los datos y copia la lista. */
    public ParcialParaElPdf {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(carrera, "carrera");
        Objects.requireNonNull(nombreCarrera, "nombreCarrera");
        Objects.requireNonNull(hash, "hash");
        Objects.requireNonNull(horas, "horas");
        docentes = List.copyOf(docentes);
    }

    /**
     * Las horas semanales por componente (D-82).
     *
     * @param clase de clase
     * @param otrasDocencia de otras actividades de docencia
     * @param investigacion de investigación
     * @param vinculacion de vinculación
     * @param gestion de gestión
     */
    public record Horas(
            BigDecimal clase,
            BigDecimal otrasDocencia,
            BigDecimal investigacion,
            BigDecimal vinculacion,
            BigDecimal gestion) {}

    /**
     * Un docente del parcial.
     *
     * @param identificacion su número de identificación
     * @param nombre sus apellidos y nombres, como se guardaron con la asignación
     * @param asignaturas sus asignaturas-paralelo de la carrera, por código y paralelo
     * @param actividades sus actividades no lectivas de la carrera, por nombre
     * @param horas sus horas en este parcial por componente
     */
    public record Docente(
            String identificacion,
            String nombre,
            List<Asignatura> asignaturas,
            List<Actividad> actividades,
            Horas horas) {

        /** Copia las listas. */
        public Docente {
            asignaturas = List.copyOf(asignaturas);
            actividades = List.copyOf(actividades);
        }
    }

    /**
     * Una asignatura-paralelo propuesta.
     *
     * @param codigo el código de la asignatura
     * @param nombre su nombre
     * @param paralelo el paralelo
     * @param horas sus horas semanales de clase
     * @param justificacion el tipo de la justificación: AFINIDAD, DISPONIBILIDAD o EXCEPCION
     * @param textoJustificacion el texto de una excepción; {@code null} en los otros casos
     */
    public record Asignatura(
            String codigo,
            String nombre,
            String paralelo,
            BigDecimal horas,
            String justificacion,
            String textoJustificacion) {}

    /**
     * Una actividad no lectiva.
     *
     * @param nombre el nombre de la actividad
     * @param componente su componente
     * @param proyecto el código del proyecto; {@code null} si no lo pide
     * @param nombreProyecto el nombre del proyecto; {@code null} si no lo pide
     * @param horas sus horas semanales
     */
    public record Actividad(
            String nombre,
            String componente,
            String proyecto,
            String nombreProyecto,
            BigDecimal horas) {}
}
