package ec.mdd.generacion.dominio;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * La carga de cada docente en la versión vigente, para el tablero (D-134). Se calcula: no se
 * guarda.
 *
 * <p>La clase de cada propuesta va a la carrera de su asignatura-paralelo, con las horas que
 * cuentan los totales del docente (un paralelo retirado no cuenta); las actividades no lectivas, a
 * la carrera base, también las de una unidad. Así, para cada docente, sus horas son las de sus
 * totales (RF-27), y su límite, el mismo (RN-02, D-75).
 *
 * @param numero la versión vigente
 * @param docentes uno por cada activo y por cada uno con asignaciones que ya no está activo, por
 *     nombre
 */
public record CargaDocenteDelPeriodo(int numero, List<CargaDeDocente> docentes) {

    /** Copia los docentes. */
    public CargaDocenteDelPeriodo {
        docentes = List.copyOf(docentes);
    }

    /**
     * Calcula la carga. Es una función pura.
     *
     * @param version la versión vigente
     * @param activos los docentes activos
     * @param oferta las asignaturas-paralelo del periodo
     * @param reglas las del periodo, con el tope de RN-02
     * @return la carga de cada docente
     */
    public static CargaDocenteDelPeriodo de(
            VersionDistributivo version,
            List<DocenteActivo> activos,
            List<AsignaturaParalelo> oferta,
            ReglasDelPeriodo reglas) {
        Map<String, Acumulada> porDocente = new LinkedHashMap<>();
        for (DocenteActivo activo : activos) {
            porDocente.put(
                    activo.identificacion(),
                    new Acumulada(
                            activo.nombre(),
                            Optional.of(
                                    new CargaDeDocente.Contrato(
                                            activo.dedicacion(),
                                            activo.horasContratadas(),
                                            reglas.limite(activo.horasContratadas()),
                                            activo.carreraBase()))));
        }
        for (Propuesta propuesta : version.propuestas()) {
            Acumulada suya =
                    porDocente.computeIfAbsent(
                            propuesta.docente(),
                            ignorado -> new Acumulada(propuesta.nombreDocente(), Optional.empty()));
            HorasDelPeriodo.horasDe(propuesta, oferta)
                    .ifPresent(
                            horas ->
                                    suya.clase()
                                            .merge(propuesta.carrera(), horas, BigDecimal::add));
        }
        for (ActividadNoLectiva actividad : version.actividades()) {
            porDocente
                    .computeIfAbsent(
                            actividad.docente(),
                            ignorado -> new Acumulada(actividad.nombreDocente(), Optional.empty()))
                    .sumarNoLectivas(actividad.horas());
        }
        List<CargaDeDocente> docentes = new ArrayList<>();
        porDocente.values().forEach(una -> docentes.add(una.carga()));
        docentes.sort(Comparator.comparing(CargaDeDocente::nombre));
        return new CargaDocenteDelPeriodo(version.numero(), docentes);
    }

    // La carga de un docente mientras se suma.
    private static final class Acumulada {
        private final String nombre;
        private final Optional<CargaDeDocente.Contrato> contrato;
        private final Map<String, BigDecimal> clase = new TreeMap<>();
        private BigDecimal noLectivas = BigDecimal.ZERO;

        Acumulada(String nombre, Optional<CargaDeDocente.Contrato> contrato) {
            this.nombre = nombre;
            this.contrato = contrato;
        }

        Map<String, BigDecimal> clase() {
            return clase;
        }

        void sumarNoLectivas(BigDecimal horas) {
            noLectivas = noLectivas.add(horas);
        }

        CargaDeDocente carga() {
            return new CargaDeDocente(
                    nombre,
                    contrato,
                    clase.entrySet().stream()
                            .filter(una -> una.getValue().signum() > 0)
                            .map(una -> new HorasEnCarrera(una.getKey(), una.getValue()))
                            .toList(),
                    noLectivas);
        }
    }
}
