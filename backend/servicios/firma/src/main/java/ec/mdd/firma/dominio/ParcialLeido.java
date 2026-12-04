package ec.mdd.firma.dominio;

import ec.mdd.firma.dominio.ContenidoDelDocumento.Horas;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * El contenido actual del parcial de una carrera, tal como lo da Generación (F09-H01, D-126). Firma
 * lo compara con el envío antes de imprimirlo.
 *
 * @param version la versión vigente
 * @param hash el hash actual del parcial
 * @param nombreCarrera el nombre de la carrera
 * @param paralelos las asignaturas-paralelo vigentes ofertadas de la carrera
 * @param horas las horas del parcial por componente
 * @param docentes cada docente del parcial, por nombre
 */
public record ParcialLeido(
        int version,
        String hash,
        String nombreCarrera,
        int paralelos,
        Horas horas,
        List<Docente> docentes) {

    /** Exige los datos y copia la lista. */
    public ParcialLeido {
        Objects.requireNonNull(hash, "hash");
        Objects.requireNonNull(nombreCarrera, "nombreCarrera");
        Objects.requireNonNull(horas, "horas");
        docentes = List.copyOf(docentes);
    }

    /** Si es el contenido que se envió: la misma versión y el mismo hash. */
    public boolean esDe(EnvioDelParcial envio) {
        return version == envio.version() && hash.equals(envio.hashParcial());
    }

    /**
     * Un docente del parcial.
     *
     * @param identificacion su número de identificación
     * @param nombre sus apellidos y nombres
     * @param asignaturas sus asignaturas-paralelo de la carrera
     * @param actividades sus actividades no lectivas de la carrera
     * @param horas sus horas en este parcial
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
     * Una asignatura-paralelo propuesta, con su justificación.
     *
     * @param codigo el código de la asignatura
     * @param nombre su nombre
     * @param paralelo el paralelo
     * @param horas sus horas semanales de clase
     * @param justificacion AFINIDAD, DISPONIBILIDAD o EXCEPCION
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
