package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.AsignaturaParalelo;
import ec.mdd.generacion.dominio.CargaHoraria;
import ec.mdd.generacion.dominio.ContenidoDelParcial;
import ec.mdd.generacion.dominio.Propuesta;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ContenidoDeParcial;
import ec.mdd.generacion.puertos.entrada.DistributivoNoEncontrado;
import ec.mdd.generacion.puertos.entrada.ParcialParaElPdf;
import ec.mdd.generacion.puertos.entrada.PeriodoNoEncontrado;
import ec.mdd.generacion.puertos.salida.DatosParaElDocumento;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * El contenido del parcial de una carrera para su PDF (F09-H01, D-126). Usa las mismas asignaciones
 * que el hash del parcial ({@link ContenidoDelParcial}): las propuestas y las actividades de la
 * carrera en la versión vigente. Las horas de cada docente son las de este parcial, con la carga
 * horaria; una asignatura-paralelo retirada no cuenta.
 */
public final class ContenidoDeParcialServicio implements ContenidoDeParcial {

    private static final Comparator<ParcialParaElPdf.Asignatura> POR_ASIGNATURA =
            Comparator.comparing(ParcialParaElPdf.Asignatura::codigo)
                    .thenComparing(ParcialParaElPdf.Asignatura::paralelo);

    private final RepositorioDistributivos distributivos;
    private final DatosParaSugerencia oferta;
    private final DatosParaElDocumento datos;

    /**
     * @param distributivos las versiones del distributivo
     * @param oferta la oferta del periodo, por los nombres y las horas de las asignaturas
     * @param datos los nombres de las carreras
     */
    public ContenidoDeParcialServicio(
            RepositorioDistributivos distributivos,
            DatosParaSugerencia oferta,
            DatosParaElDocumento datos) {
        this.distributivos = distributivos;
        this.oferta = oferta;
        this.datos = datos;
    }

    @Override
    public ParcialParaElPdf contenido(String periodo, String carrera) {
        VersionDistributivo version =
                distributivos.vigenteDe(periodo).orElseThrow(DistributivoNoEncontrado::new);
        List<AsignaturaParalelo> ofertadas =
                oferta.ofertaDelPeriodo(periodo).orElseThrow(PeriodoNoEncontrado::new);
        List<Propuesta> propuestas =
                version.propuestas().stream().filter(una -> una.carrera().equals(carrera)).toList();
        List<ActividadNoLectiva> actividades =
                version.actividades().stream()
                        .filter(una -> carrera.equals(una.carrera()))
                        .toList();
        Map<String, AsignaturaParalelo> vigentes =
                ofertadas.stream()
                        .filter(una -> una.carrera().equals(carrera) && !una.retirada())
                        .collect(
                                Collectors.toMap(
                                        una -> una.asignatura().codigo() + "/" + una.paralelo(),
                                        Function.identity(),
                                        (primera, segunda) -> primera));
        List<ParcialParaElPdf.Docente> docentes =
                docentes(propuestas, actividades, ofertadas, vigentes);
        return new ParcialParaElPdf(
                periodo,
                carrera,
                datos.nombresDeCarreras().getOrDefault(carrera, carrera),
                version.numero(),
                ContenidoDelParcial.de(periodo, carrera, version).hash(),
                vigentes.size(),
                suma(docentes),
                docentes);
    }

    // Un docente por cada uno con una propuesta o una actividad de la carrera, por nombre.
    private static List<ParcialParaElPdf.Docente> docentes(
            List<Propuesta> propuestas,
            List<ActividadNoLectiva> actividades,
            List<AsignaturaParalelo> ofertadas,
            Map<String, AsignaturaParalelo> vigentes) {
        Map<String, String> nombreDe = new TreeMap<>();
        Stream.concat(
                        propuestas.stream()
                                .map(una -> Map.entry(una.docente(), una.nombreDocente())),
                        actividades.stream()
                                .map(una -> Map.entry(una.docente(), una.nombreDocente())))
                .forEach(par -> nombreDe.putIfAbsent(par.getKey(), par.getValue()));
        return nombreDe.entrySet().stream()
                .map(
                        par ->
                                new ParcialParaElPdf.Docente(
                                        par.getKey(),
                                        par.getValue(),
                                        asignaturas(par.getKey(), propuestas, vigentes),
                                        actividades(par.getKey(), actividades),
                                        horas(
                                                CargaHoraria.calcular(
                                                        par.getKey(),
                                                        propuestas,
                                                        actividades,
                                                        ofertadas))))
                .sorted(
                        Comparator.comparing(ParcialParaElPdf.Docente::nombre)
                                .thenComparing(ParcialParaElPdf.Docente::identificacion))
                .toList();
    }

    private static List<ParcialParaElPdf.Asignatura> asignaturas(
            String docente, List<Propuesta> propuestas, Map<String, AsignaturaParalelo> vigentes) {
        return propuestas.stream()
                .filter(una -> una.docente().equals(docente))
                .flatMap(
                        una ->
                                Optional.ofNullable(
                                        vigentes.get(una.asignatura() + "/" + una.paralelo()))
                                        .map(
                                                ofertada ->
                                                        new ParcialParaElPdf.Asignatura(
                                                                ofertada.asignatura().codigo(),
                                                                ofertada.asignatura().nombre(),
                                                                ofertada.paralelo(),
                                                                ofertada.horasSemanales(),
                                                                una.justificacion().tipo().name(),
                                                                una.justificacion().texto()))
                                        .stream())
                .sorted(POR_ASIGNATURA)
                .toList();
    }

    private static List<ParcialParaElPdf.Actividad> actividades(
            String docente, List<ActividadNoLectiva> actividades) {
        return actividades.stream()
                .filter(una -> una.docente().equals(docente))
                .map(
                        una ->
                                new ParcialParaElPdf.Actividad(
                                        una.nombreActividad(),
                                        una.componente().name(),
                                        una.proyecto(),
                                        una.nombreProyecto(),
                                        una.horas()))
                .sorted(Comparator.comparing(ParcialParaElPdf.Actividad::nombre))
                .toList();
    }

    private static ParcialParaElPdf.Horas horas(CargaHoraria carga) {
        return new ParcialParaElPdf.Horas(
                carga.clase(),
                carga.otrasDocencia(),
                carga.investigacion(),
                carga.vinculacion(),
                carga.gestion());
    }

    private static ParcialParaElPdf.Horas suma(List<ParcialParaElPdf.Docente> docentes) {
        return new ParcialParaElPdf.Horas(
                total(docentes, ParcialParaElPdf.Horas::clase),
                total(docentes, ParcialParaElPdf.Horas::otrasDocencia),
                total(docentes, ParcialParaElPdf.Horas::investigacion),
                total(docentes, ParcialParaElPdf.Horas::vinculacion),
                total(docentes, ParcialParaElPdf.Horas::gestion));
    }

    private static BigDecimal total(
            List<ParcialParaElPdf.Docente> docentes,
            Function<ParcialParaElPdf.Horas, BigDecimal> componente) {
        return docentes.stream()
                .map(una -> componente.apply(una.horas()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
