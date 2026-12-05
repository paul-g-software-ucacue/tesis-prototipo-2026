package ec.mdd.generacion.dominio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Una versión del distributivo: sus parciales y todas sus propuestas forman un solo agregado
 * (MD-01, RF-59). Es un valor: cada cambio lo guarda el repositorio, fila por fila.
 *
 * @param id su identificador
 * @param numero su número
 * @param estado su estado
 * @param parciales un parcial por carrera
 * @param propuestas una por asignatura-paralelo
 * @param actividades las actividades no lectivas de sus parciales y de sus planificaciones
 * @param planificaciones una por unidad que confirmó horas (F08-H02, D-125)
 */
public record VersionDistributivo(
        UUID id,
        int numero,
        EstadoDeVersion estado,
        List<ParcialCarrera> parciales,
        List<Propuesta> propuestas,
        List<ActividadNoLectiva> actividades,
        List<PlanificacionDeUnidad> planificaciones) {

    /** Exige los datos y copia las listas. */
    public VersionDistributivo {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(estado, "estado");
        parciales = List.copyOf(parciales);
        propuestas = List.copyOf(propuestas);
        actividades = List.copyOf(actividades);
        planificaciones = List.copyOf(planificaciones);
    }

    /** Una versión sin planificaciones de unidad. */
    public VersionDistributivo(
            UUID id,
            int numero,
            EstadoDeVersion estado,
            List<ParcialCarrera> parciales,
            List<Propuesta> propuestas,
            List<ActividadNoLectiva> actividades) {
        this(id, numero, estado, parciales, propuestas, actividades, List.of());
    }

    /** Una versión sin actividades no lectivas. */
    public VersionDistributivo(
            UUID id,
            int numero,
            EstadoDeVersion estado,
            List<ParcialCarrera> parciales,
            List<Propuesta> propuestas) {
        this(id, numero, estado, parciales, propuestas, List.of());
    }

    /** La versión 1, editable, con un parcial en elaboración por carrera. */
    public static VersionDistributivo primera(UUID id, List<String> carreras) {
        return new VersionDistributivo(
                id,
                1,
                EstadoDeVersion.EDITABLE,
                carreras.stream().distinct().sorted().map(ParcialCarrera::nuevo).toList(),
                List.of());
    }

    /** La versión con esa propuesta, que reemplaza a la de su paralelo. No cambia esta versión. */
    public VersionDistributivo conPropuesta(Propuesta propuesta) {
        List<Propuesta> nuevas =
                Stream.concat(
                                propuestas.stream()
                                        .filter(
                                                una ->
                                                        !una.esDe(
                                                                propuesta.asignatura(),
                                                                propuesta.paralelo())),
                                Stream.of(propuesta))
                        .toList();
        return new VersionDistributivo(
                id, numero, estado, parciales, nuevas, actividades, planificaciones);
    }

    /** La versión con esa actividad, que reemplaza a la misma. No cambia esta versión. */
    public VersionDistributivo conActividad(ActividadNoLectiva actividad) {
        List<ActividadNoLectiva> nuevas =
                Stream.concat(
                                actividades.stream().filter(una -> !una.mismaLlaveQue(actividad)),
                                Stream.of(actividad))
                        .toList();
        return new VersionDistributivo(
                id, numero, estado, parciales, propuestas, nuevas, planificaciones);
    }

    /** El parcial de esa carrera, si ya existe. */
    public Optional<ParcialCarrera> parcialDe(String carrera) {
        return parciales.stream().filter(uno -> uno.carrera().equals(carrera)).findFirst();
    }

    /** Esa actividad del parcial, si la tiene; el proyecto es parte de la llave. */
    public Optional<ActividadNoLectiva> actividadDe(
            String carrera, String docente, String actividad, String proyecto) {
        return actividades.stream()
                .filter(una -> una.esDe(carrera, docente, actividad, proyecto))
                .findFirst();
    }

    /** La planificación de esa unidad, si ya existe (D-125). */
    public Optional<PlanificacionDeUnidad> planificacionDe(String unidad) {
        return planificaciones.stream().filter(una -> una.unidad().equals(unidad)).findFirst();
    }

    /** Esa actividad de la planificación de la unidad, si la tiene (D-125). */
    public Optional<ActividadNoLectiva> actividadDeUnidad(
            String unidad, String docente, String actividad, String proyecto) {
        return actividades.stream()
                .filter(una -> una.esDeUnidad(unidad, docente, actividad, proyecto))
                .findFirst();
    }

    /**
     * Las horas del docente contra el proyecto en toda la versión: las de los parciales de las
     * carreras y las de las planificaciones de las unidades (D-125).
     */
    public BigDecimal horasContraProyecto(String docente, String proyecto) {
        return actividades.stream()
                .filter(una -> una.docente().equals(docente) && proyecto.equals(una.proyecto()))
                .map(ActividadNoLectiva::horas)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Comprueba el tope común antes de aplicar una asignación: lo que el docente ya tiene contra el
     * proyecto en carreras y unidades, sin la asignación que esta reemplaza, más la nueva, no pasa
     * sus horas aprobadas como participante (F08-H02, D-125). Sin horas aprobadas conocidas, o sin
     * proyecto, no hay tope.
     *
     * @param proyecto el proyecto, con las horas aprobadas del participante
     * @param nueva la asignación que se va a guardar
     * @throws HorasDelProyectoExcedidas con las aprobadas y las ya asignadas sin la nueva
     */
    public void exigirTopeDelProyecto(ProyectoDelDocente proyecto, ActividadNoLectiva nueva) {
        if (proyecto.horasAprobadas() == null || !proyecto.codigo().equals(nueva.proyecto())) {
            return;
        }
        BigDecimal asignadas =
                actividades.stream()
                        .filter(
                                una ->
                                        una.docente().equals(nueva.docente())
                                                && proyecto.codigo().equals(una.proyecto())
                                                && !una.mismaLlaveQue(nueva))
                        .map(ActividadNoLectiva::horas)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (asignadas.add(nueva.horas()).compareTo(proyecto.horasAprobadas()) > 0) {
            throw new HorasDelProyectoExcedidas(proyecto.horasAprobadas(), asignadas);
        }
    }

    /** La propuesta de esa asignatura-paralelo, si tiene. */
    public Optional<Propuesta> propuestaDe(String asignatura, String paralelo) {
        return propuestas.stream().filter(una -> una.esDe(asignatura, paralelo)).findFirst();
    }

    /**
     * Comprueba que la carrera puede cambiar sus propuestas. Una carrera sin parcial recibe el suyo
     * con la primera propuesta.
     *
     * @throws VersionCongelada si la versión ya se aprobó y está congelada para la firma, aunque el
     *     parcial esté enviado: un cambio exige una versión nueva (F13-H01, D-100)
     * @throws ParcialNoEditable si la versión no está editable o el parcial se envió
     */
    public void exigirEditable(String carrera) {
        if (estado == EstadoDeVersion.CONGELADA) {
            throw new VersionCongelada(numero);
        }
        boolean parcialCerrado =
                parcialDe(carrera).map(parcial -> !parcial.editable()).orElse(false);
        if (estado != EstadoDeVersion.EDITABLE || parcialCerrado) {
            throw new ParcialNoEditable();
        }
    }

    /**
     * Comprueba que la versión admite cambios de una planificación de unidad (D-125): una
     * planificación no se envía, así que solo cuenta el estado de la versión.
     *
     * @throws VersionCongelada si la versión ya se aprobó y está congelada para la firma
     * @throws ParcialNoEditable si la versión no está editable
     */
    public void exigirVersionEditable() {
        if (estado == EstadoDeVersion.CONGELADA) {
            throw new VersionCongelada(numero);
        }
        if (estado != EstadoDeVersion.EDITABLE) {
            throw new ParcialNoEditable();
        }
    }

    /**
     * Comprueba que la versión admite un ajuste del Vicerrector (F11-H01, D-127). En la revisión
     * todos los parciales están enviados: no se miran, solo el estado de la versión.
     *
     * @throws VersionCongelada si la versión ya se aprobó y está congelada para la firma
     * @throws ParcialNoEditable si la versión está anulada
     */
    public void exigirAjustable() {
        exigirVersionEditable();
    }

    /** El avance de una carrera frente a la oferta: una retirada no cuenta. */
    public AvanceDelParcial avance(String carrera, List<AsignaturaParalelo> oferta) {
        List<AsignaturaParalelo> ofertadas =
                oferta.stream()
                        .filter(una -> una.carrera().equals(carrera) && !una.retirada())
                        .toList();
        long conPropuesta =
                ofertadas.stream()
                        .filter(
                                una ->
                                        propuestaDe(una.asignatura().codigo(), una.paralelo())
                                                .isPresent())
                        .count();
        return new AvanceDelParcial(ofertadas.size(), Math.toIntExact(conPropuesta));
    }
}
