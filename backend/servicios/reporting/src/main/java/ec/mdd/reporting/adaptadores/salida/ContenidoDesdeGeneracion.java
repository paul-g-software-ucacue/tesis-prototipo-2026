package ec.mdd.reporting.adaptadores.salida;

import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import ec.mdd.plataforma.eventos.ProcesoConError;
import ec.mdd.reporting.dominio.CargasDeLaVersion;
import ec.mdd.reporting.dominio.Componente;
import ec.mdd.reporting.dominio.ContenidoDelDocente;
import ec.mdd.reporting.dominio.DatosDelDocente;
import ec.mdd.reporting.dominio.Dedicacion;
import ec.mdd.reporting.dominio.DocentesDeLaVersion;
import ec.mdd.reporting.dominio.FilaDeActividad;
import ec.mdd.reporting.dominio.FilaDeAsignatura;
import ec.mdd.reporting.dominio.HorasPorComponente;
import ec.mdd.reporting.dominio.InconsistenciasAbiertas;
import ec.mdd.reporting.dominio.TipoDeIdentificacion;
import ec.mdd.reporting.puertos.salida.ContenidoDeLaVersion;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * El contenido congelado por las rutas internas de Generación, en el proceso distributivo (ADR-023,
 * F20-H01, F20-H02): {@code /interno/generacion/periodos/{periodo}/versiones/{numero}/cargas}. Un
 * 404 es un resultado vacío.
 *
 * <p>La unidad de una actividad es su proyecto, si lo tiene, o la carrera que la registró. Desde
 * F08-H02 (D-125) una actividad la puede registrar una unidad de investigación o de vinculación:
 * entonces su código ocupa el lugar de la carrera, también en SIGA.
 */
public final class ContenidoDesdeGeneracion implements ContenidoDeLaVersion {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * @param consultas el cliente con token de proceso
     * @param distributivo la dirección del proceso distributivo
     */
    public ContenidoDesdeGeneracion(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<DocentesDeLaVersion> docentes(String periodo, int version) {
        return consultas
                .obtener(rutaDeCargas(periodo, version).build().encode().toUri(), Cargas.class)
                .map(
                        cargas ->
                                new DocentesDeLaVersion(
                                        cargas.hash(),
                                        cargas.docentes().stream()
                                                .map(ContenidoDesdeGeneracion::docente)
                                                .toList()));
    }

    @Override
    public Optional<ContenidoDelDocente> contenido(
            String periodo, int version, String identificacion) {
        return consultas
                .obtener(
                        rutaDeCargas(periodo, version)
                                .pathSegment(identificacion)
                                .build()
                                .encode()
                                .toUri(),
                        Carga.class)
                .map(ContenidoDesdeGeneracion::contenido);
    }

    @Override
    public Optional<CargasDeLaVersion> cargas(String periodo, int version) {
        return consultas
                .obtener(
                        UriComponentsBuilder.fromUri(distributivo)
                                .pathSegment(
                                        "interno",
                                        "generacion",
                                        "periodos",
                                        periodo,
                                        "versiones",
                                        String.valueOf(version),
                                        "contenido")
                                .build()
                                .encode()
                                .toUri(),
                        Completo.class)
                .map(ContenidoDesdeGeneracion::completo);
    }

    // Leído con su esquema (principio XIV): sin hash o sin cargas no es una respuesta válida.
    private static CargasDeLaVersion completo(Completo completo) {
        if (completo.hash() == null || completo.cargas() == null) {
            throw new ProcesoConError(
                    "Generación respondió el contenido de una versión sin hash o sin cargas.");
        }
        return new CargasDeLaVersion(
                completo.hash(),
                completo.cargas().stream().map(ContenidoDesdeGeneracion::contenido).toList(),
                inconsistencias(completo.inconsistenciasAbiertas()));
    }

    // F19-H02 (D-120): opcionales, pero si vienen, con sus dos números desde 0.
    private static Optional<InconsistenciasAbiertas> inconsistencias(Inconsistencias leidas) {
        if (leidas == null) {
            return Optional.empty();
        }
        if (leidas.duras() == null
                || leidas.blandas() == null
                || leidas.duras() < 0
                || leidas.blandas() < 0) {
            throw new ProcesoConError(
                    "Generación respondió las inconsistencias de una versión incompletas.");
        }
        return Optional.of(new InconsistenciasAbiertas(leidas.duras(), leidas.blandas()));
    }

    private UriComponentsBuilder rutaDeCargas(String periodo, int version) {
        return UriComponentsBuilder.fromUri(distributivo)
                .pathSegment(
                        "interno",
                        "generacion",
                        "periodos",
                        periodo,
                        "versiones",
                        String.valueOf(version),
                        "cargas");
    }

    // Leído con su esquema (principio XIV): un docente sin horas no es una respuesta válida de
    // Generación, y el reporte no debe sumarlo como cero.
    private static DocentesDeLaVersion.Docente docente(Docente docente) {
        if (docente.identificacion() == null
                || docente.nombre() == null
                || docente.horas() == null) {
            throw new ProcesoConError(
                    "Generación respondió un docente de la versión sin identificación, nombre u"
                            + " horas.");
        }
        return new DocentesDeLaVersion.Docente(
                docente.identificacion(),
                docente.nombre(),
                docente.dedicacion() == null ? null : Dedicacion.valueOf(docente.dedicacion()),
                horas(docente.horas()));
    }

    private static HorasPorComponente horas(Horas horas) {
        return new HorasPorComponente(
                horas.clase(),
                horas.otrasDocencia(),
                horas.investigacion(),
                horas.vinculacion(),
                horas.gestion());
    }

    private static ContenidoDelDocente contenido(Carga carga) {
        return new ContenidoDelDocente(
                carga.hash(),
                new DatosDelDocente(
                        carga.docente().identificacion(),
                        carga.docente().nombre(),
                        carga.docente().dedicacion() == null
                                ? null
                                : Dedicacion.valueOf(carga.docente().dedicacion()),
                        carga.docente().horasContratadas(),
                        carga.docente().tipoIdentificacion() == null
                                ? null
                                : TipoDeIdentificacion.valueOf(
                                        carga.docente().tipoIdentificacion())),
                carga.asignaturas().stream()
                        .map(
                                una ->
                                        new FilaDeAsignatura(
                                                una.nombreCarrera(),
                                                una.codigo(),
                                                una.nombre(),
                                                una.paralelo(),
                                                una.horas(),
                                                una.carrera()))
                        .toList(),
                carga.actividades().stream()
                        .map(
                                una ->
                                        new FilaDeActividad(
                                                Componente.valueOf(una.componente()),
                                                una.codigo(),
                                                una.nombre(),
                                                una.nombreProyecto() != null
                                                        ? una.nombreProyecto()
                                                        : una.duena(),
                                                una.horas(),
                                                una.duena(),
                                                una.proyecto()))
                        .toList(),
                horas(carga.horas()));
    }

    /** Los docentes de una versión, como los responde Generación. */
    record Cargas(String hash, List<Docente> docentes) {}

    /** Un docente de la lista, con su dedicación y sus horas (F20-H02). */
    record Docente(String identificacion, String nombre, String dedicacion, Horas horas) {}

    /** La carga congelada de un docente, como la responde Generación. */
    record Carga(
            String hash,
            DocenteDeLaCarga docente,
            List<Asignatura> asignaturas,
            List<Actividad> actividades,
            Horas horas) {}

    /** Los datos del docente. */
    record Completo(String hash, List<Carga> cargas, Inconsistencias inconsistenciasAbiertas) {}

    /** Las inconsistencias abiertas al congelar, como las responde Generación (F19-H02). */
    record Inconsistencias(Integer duras, Integer blandas) {}

    record DocenteDeLaCarga(
            String identificacion,
            String nombre,
            String dedicacion,
            Integer horasContratadas,
            String tipoIdentificacion) {}

    /** Una asignatura-paralelo. */
    record Asignatura(
            String codigo,
            String nombre,
            String paralelo,
            String carrera,
            String nombreCarrera,
            BigDecimal horas) {}

    /** Una actividad no lectiva: la registró una carrera o una unidad (D-125). */
    record Actividad(
            String codigo,
            String nombre,
            String componente,
            String carrera,
            String unidad,
            String proyecto,
            String nombreProyecto,
            BigDecimal horas) {

        /** El código de quien la registró. */
        String duena() {
            return carrera != null ? carrera : unidad;
        }
    }

    /** Las horas por componente. */
    record Horas(
            BigDecimal clase,
            BigDecimal otrasDocencia,
            BigDecimal investigacion,
            BigDecimal vinculacion,
            BigDecimal gestion) {}
}
