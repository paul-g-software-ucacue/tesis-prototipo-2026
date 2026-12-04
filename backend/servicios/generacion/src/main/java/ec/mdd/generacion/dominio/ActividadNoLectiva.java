package ec.mdd.generacion.dominio;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

/**
 * Horas de un docente en una actividad del catálogo, en el parcial de una carrera (RF-26) o en la
 * planificación de una unidad (F08-H02, D-125). Junto con la propuesta, es una asignación. Tiene
 * exactamente un dueño: la carrera o la unidad. La de una unidad siempre tiene proyecto.
 *
 * @param carrera la carrera dueña del parcial; {@code null} si es de una unidad
 * @param unidad la unidad dueña de la planificación; {@code null} si es de una carrera
 * @param docente su número de identificación
 * @param nombreDocente sus apellidos y nombres
 * @param actividad el código de la actividad
 * @param nombreActividad el texto de la actividad
 * @param componente dónde cuentan sus horas
 * @param proyecto el código del proyecto; {@code null} si no lo pide
 * @param nombreProyecto el nombre del proyecto; {@code null} si no lo pide
 * @param horas sus horas semanales
 * @param asignadaEn cuándo
 * @param asignadaPor quién
 */
public record ActividadNoLectiva(
        String carrera,
        String unidad,
        String docente,
        String nombreDocente,
        String actividad,
        String nombreActividad,
        Componente componente,
        String proyecto,
        String nombreProyecto,
        BigDecimal horas,
        Instant asignadaEn,
        String asignadaPor) {

    private static final BigDecimal TOPE_DE_HORAS = new BigDecimal("40");
    private static final int DECIMALES = 2;

    /**
     * Exige los datos, un solo dueño, el proyecto si es de una unidad, y unas horas mayores que 0,
     * hasta 40, con hasta dos decimales.
     */
    public ActividadNoLectiva {
        if ((carrera == null) == (unidad == null)) {
            throw new IllegalArgumentException(
                    "una actividad tiene un solo dueño: carrera o unidad");
        }
        if (unidad != null && proyecto == null) {
            throw new IllegalArgumentException("una actividad de una unidad exige su proyecto");
        }
        Objects.requireNonNull(docente, "docente");
        Objects.requireNonNull(nombreDocente, "nombreDocente");
        Objects.requireNonNull(actividad, "actividad");
        Objects.requireNonNull(nombreActividad, "nombreActividad");
        Objects.requireNonNull(componente, "componente");
        Objects.requireNonNull(horas, "horas");
        Objects.requireNonNull(asignadaEn, "asignadaEn");
        Objects.requireNonNull(asignadaPor, "asignadaPor");
        if (horas.signum() <= 0
                || horas.compareTo(TOPE_DE_HORAS) > 0
                || horas.stripTrailingZeros().scale() > DECIMALES) {
            throw new HorasNoValidas();
        }
    }

    /** Una actividad del parcial de una carrera (F06-H04). */
    public ActividadNoLectiva(
            String carrera,
            String docente,
            String nombreDocente,
            String actividad,
            String nombreActividad,
            Componente componente,
            String proyecto,
            String nombreProyecto,
            BigDecimal horas,
            Instant asignadaEn,
            String asignadaPor) {
        this(
                Objects.requireNonNull(carrera, "carrera"),
                null,
                docente,
                nombreDocente,
                actividad,
                nombreActividad,
                componente,
                proyecto,
                nombreProyecto,
                horas,
                asignadaEn,
                asignadaPor);
    }

    /** Una confirmación de horas en la planificación de una unidad (F08-H02, D-125). */
    public static ActividadNoLectiva deUnidad(
            String unidad,
            String docente,
            String nombreDocente,
            String actividad,
            String nombreActividad,
            Componente componente,
            String proyecto,
            String nombreProyecto,
            BigDecimal horas,
            Instant asignadaEn,
            String asignadaPor) {
        return new ActividadNoLectiva(
                null,
                Objects.requireNonNull(unidad, "unidad"),
                docente,
                nombreDocente,
                actividad,
                nombreActividad,
                componente,
                proyecto,
                nombreProyecto,
                horas,
                asignadaEn,
                asignadaPor);
    }

    /** Si es de una unidad. */
    public boolean esDeUnaUnidad() {
        return unidad != null;
    }

    /**
     * Si tiene las mismas horas que otra con su misma llave ({@link #esDe}): guardarla no cambia
     * nada (D-94). Quién la asignó y cuándo no cuentan, y 4 y 4.00 son las mismas horas.
     */
    public boolean mismasHorasQue(ActividadNoLectiva otra) {
        return horas.compareTo(otra.horas) == 0;
    }

    /** Si es esta misma actividad del parcial: la llave incluye el proyecto. */
    public boolean esDe(String otraCarrera, String otroDocente, String otra, String otroProyecto) {
        return carrera != null
                && carrera.equals(otraCarrera)
                && docente.equals(otroDocente)
                && actividad.equals(otra)
                && Objects.equals(proyecto, otroProyecto);
    }

    /** Si es esta misma actividad de la planificación de la unidad (D-125). */
    public boolean esDeUnidad(
            String otraUnidad, String otroDocente, String otra, String otroProyecto) {
        return unidad != null
                && unidad.equals(otraUnidad)
                && docente.equals(otroDocente)
                && actividad.equals(otra)
                && Objects.equals(proyecto, otroProyecto);
    }

    /** Si tiene la misma llave que otra: el dueño, el docente, la actividad y el proyecto. */
    public boolean mismaLlaveQue(ActividadNoLectiva otra) {
        return Objects.equals(carrera, otra.carrera)
                && Objects.equals(unidad, otra.unidad)
                && docente.equals(otra.docente)
                && actividad.equals(otra.actividad)
                && Objects.equals(proyecto, otra.proyecto);
    }
}
