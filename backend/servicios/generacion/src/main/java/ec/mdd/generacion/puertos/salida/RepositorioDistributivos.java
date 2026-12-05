package ec.mdd.generacion.puertos.salida;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.EstadoDelParcial;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.PlanificacionDeUnidad;
import ec.mdd.generacion.dominio.Propuesta;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.DistributivoRepetido;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/** Los distributivos, en el esquema {@code generacion} (MD-01). */
public interface RepositorioDistributivos {

    /** La versión vigente del periodo, con sus parciales y sus propuestas; vacío si no tiene. */
    Optional<VersionDistributivo> vigenteDe(String periodo);

    /**
     * La versión vigente, bloqueada hasta que termine la transacción (D-83). Quien llega después
     * espera y lee lo que guardó el primero. Se llama dentro de una transacción.
     *
     * @return vacío si el periodo no tiene distributivo
     */
    Optional<VersionDistributivo> bloquearVigente(String periodo);

    /**
     * Guarda un distributivo nuevo con su versión y sus parciales.
     *
     * @throws DistributivoRepetido si el periodo ya tiene uno
     */
    void crear(String periodo, VersionDistributivo version, String quien, Instant momento);

    /** Agrega un parcial a la versión. */
    void agregarParcial(UUID version, ParcialCarrera parcial);

    /** Agrega a la versión la planificación de una unidad, si no la tiene (D-125). */
    void agregarPlanificacion(UUID version, PlanificacionDeUnidad planificacion);

    /**
     * Quita una actividad de la planificación de una unidad (D-125).
     *
     * @return si existía
     */
    boolean quitarActividadDeUnidad(
            UUID version, String unidad, String docente, String actividad, String proyecto);

    /** Guarda la propuesta; reemplaza la de esa asignatura-paralelo. */
    void guardarPropuesta(UUID version, Propuesta propuesta);

    /** Guarda la actividad; reemplaza sus horas si el parcial ya la tiene. */
    void guardarActividad(UUID version, ActividadNoLectiva actividad);

    /**
     * Quita una actividad.
     *
     * @return si existía
     */
    boolean quitarActividad(
            UUID version, String carrera, String docente, String actividad, String proyecto);

    /**
     * Quita una propuesta.
     *
     * @return si existía
     */
    boolean quitarPropuesta(UUID version, String asignatura, String paralelo);

    /**
     * Cuándo se creó el distributivo del periodo (F12-H02).
     *
     * @param periodo el código del periodo
     * @return el instante; vacío si no hay distributivo
     */
    Optional<Instant> creadoEn(String periodo);

    /**
     * Cambia el estado de un parcial, por orden de Aprobación (MD-04, F12-H02).
     *
     * @param version la versión
     * @param carrera la carrera del parcial
     * @param estado el estado nuevo
     */
    void marcarParcial(UUID version, String carrera, EstadoDelParcial estado);

    /**
     * Congela la versión, por orden de Aprobación (MD-04, F13-H01). Se llama dentro de la
     * transacción que la bloqueó.
     *
     * @param version la versión
     */
    void congelar(UUID version);

    /**
     * El número de la versión vigente si está congelada (F13-H01). Dentro de una transacción, la
     * lee con un bloqueo compartido: no espera a otras lecturas, pero una congelación que llega
     * después espera a que termine.
     *
     * @param periodo el código del periodo
     * @return el número; vacío si no está congelada o el periodo no tiene distributivo
     */
    OptionalInt versionCongelada(String periodo);

    /**
     * Crea la siguiente versión con todo el contenido de la vigente, por orden de Aprobación
     * (F12-H04, D-106), o por el primer ajuste del Vicerrector en una revisión (D-127). Con el
     * rechazo en firma, la vigente pasa a ANULADA; con la reforma (F18-H02, D-113), sigue
     * CONGELADA; con el ajuste, sigue EDITABLE. Los ajustes no se copian. Se llama dentro de la
     * transacción que la bloqueó.
     *
     * @param anulada la versión que se anula, la vigente
     * @param motivo por qué se crea la nueva
     * @param quien quién la crea
     * @param momento cuándo
     * @return el id de la versión nueva
     */
    UUID crearVersionNueva(UUID anulada, MotivoDeVersion motivo, String quien, Instant momento);

    /**
     * El estado de una versión del periodo (F12-H04).
     *
     * @param periodo el código del periodo
     * @param numero el número de la versión
     * @return vacío si no existe
     */
    Optional<EstadoDeVersion> estadoDe(String periodo, int numero);

    /**
     * El motivo de una versión del distributivo del periodo (F18-H02).
     *
     * @param periodo el código del periodo
     * @param numero el número de la versión
     * @return su motivo; vacío en la versión 1, que no tiene, o si no existe
     */
    Optional<ec.mdd.generacion.puertos.entrada.MotivoDeVersion> motivoDe(
            String periodo, int numero);

    /**
     * Una versión por su número, con sus parciales, propuestas y actividades (F20-H01): el
     * contenido congelado de una versión que ya no es la vigente, por ejemplo la publicada durante
     * una reforma.
     *
     * @param periodo el código del periodo
     * @param numero el número de la versión
     * @return vacío si el periodo no tiene esa versión
     */
    Optional<VersionDistributivo> version(String periodo, int numero);

    /**
     * Cuándo se creó una versión del periodo (F11-H01): si es de la revisión en curso.
     *
     * @param periodo el código del periodo
     * @param numero el número de la versión
     * @return vacío en la versión 1, que no lo guarda, o si no existe
     */
    Optional<Instant> creadaEn(String periodo, int numero);

    /**
     * Guarda un ajuste del Vicerrector en la versión en la que quedó (F11-H01, D-127). Un ajuste no
     * cambia después.
     *
     * @param version la versión
     * @param ajuste el ajuste
     */
    void guardarAjuste(UUID version, Ajuste ajuste);

    /**
     * Los ajustes de una versión, del más reciente al más viejo (F11-H01, D-127).
     *
     * @param version la versión
     * @return vacío si no tiene
     */
    List<Ajuste> ajustesDe(UUID version);
}
