package ec.mdd.generacion.adaptadores.entrada;

import ec.mdd.generacion.adaptadores.entrada.api.ActividadCongelada;
import ec.mdd.generacion.adaptadores.entrada.api.AsignaturaCongelada;
import ec.mdd.generacion.adaptadores.entrada.api.CargaCongeladaDelDocente;
import ec.mdd.generacion.adaptadores.entrada.api.CargaDeDocente;
import ec.mdd.generacion.adaptadores.entrada.api.CargaDocenteDelPeriodo;
import ec.mdd.generacion.adaptadores.entrada.api.CargasCongeladas;
import ec.mdd.generacion.adaptadores.entrada.api.Componente;
import ec.mdd.generacion.adaptadores.entrada.api.ContenidoCongeladoCompleto;
import ec.mdd.generacion.adaptadores.entrada.api.DatosDelDocenteCongelado;
import ec.mdd.generacion.adaptadores.entrada.api.Dedicacion;
import ec.mdd.generacion.adaptadores.entrada.api.DocenteCongelado;
import ec.mdd.generacion.adaptadores.entrada.api.HorasEnCarrera;
import ec.mdd.generacion.adaptadores.entrada.api.HorasPorComponente;
import ec.mdd.generacion.adaptadores.entrada.api.InconsistenciasAbiertasDelPeriodo;
import ec.mdd.generacion.adaptadores.entrada.api.InconsistenciasAlCongelar;
import ec.mdd.generacion.adaptadores.entrada.api.InconsistenciasDeCarrera;
import ec.mdd.generacion.adaptadores.entrada.api.InconsistenciasPorCarrera;
import ec.mdd.generacion.adaptadores.entrada.api.InternoApi;
import ec.mdd.generacion.adaptadores.entrada.api.TotalesDelPanel;
import ec.mdd.generacion.dominio.CargaCongelada;
import ec.mdd.generacion.dominio.CargaHoraria;
import ec.mdd.generacion.dominio.DocenteDeLaVersion;
import ec.mdd.generacion.dominio.PanelDeInconsistencias;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.generacion.puertos.entrada.ConsultarContenidoCongelado;
import ec.mdd.generacion.puertos.entrada.ConsultarContenidoCongelado.CargaDeLaVersion;
import ec.mdd.generacion.puertos.entrada.ConsultarInconsistenciasPorCarrera;
import ec.mdd.generacion.puertos.entrada.ConsultarPanel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Las consultas de Generación entre procesos (F20-H01, D-115, F02-H03, D-130, D-133, D-134,
 * ADR-023). Solo con el token de proceso, por la ruta {@code /interno/**}; el API Gateway no las
 * enruta. Un 404 dice que la versión no existe o no está congelada, o que el docente no está en
 * ella.
 */
@RestController
class InternoGeneracionControlador implements InternoApi {

    private final ConsultarContenidoCongelado contenido;
    private final ConsultarPanel panel;
    private final ConsultarInconsistenciasPorCarrera porCarrera;
    private final ConsultarCargaDocente cargaDocente;

    InternoGeneracionControlador(
            ConsultarContenidoCongelado contenido,
            ConsultarPanel panel,
            ConsultarInconsistenciasPorCarrera porCarrera,
            ConsultarCargaDocente cargaDocente) {
        this.contenido = contenido;
        this.panel = panel;
        this.porCarrera = porCarrera;
        this.cargaDocente = cargaDocente;
    }

    /**
     * La carga de cada docente en la versión vigente, para el tablero (D-134), sin número de
     * identificación. Sin distributivo, creado en false.
     */
    @Override
    public ResponseEntity<CargaDocenteDelPeriodo> consultarCargaDocente(String periodo) {
        return ResponseEntity.ok(
                cargaDocente
                        .carga(periodo)
                        .map(
                                carga ->
                                        new CargaDocenteDelPeriodo(periodo, true)
                                                .version(carga.numero())
                                                .docentes(
                                                        carga.docentes().stream()
                                                                .map(
                                                                        InternoGeneracionControlador
                                                                                ::deDocente)
                                                                .toList()))
                        .orElseGet(() -> new CargaDocenteDelPeriodo(periodo, false)));
    }

    private static CargaDeDocente deDocente(ec.mdd.generacion.dominio.CargaDeDocente carga) {
        CargaDeDocente respuesta =
                new CargaDeDocente(
                        carga.nombre(),
                        carga.asignadas(),
                        carga.clase().stream()
                                .map(una -> new HorasEnCarrera(una.carrera(), una.horas()))
                                .toList(),
                        carga.noLectivas());
        carga.contrato()
                .ifPresent(
                        contrato ->
                                respuesta
                                        .dedicacion(
                                                Dedicacion.fromValue(contrato.dedicacion().name()))
                                        .horasContratadas(contrato.horasContratadas())
                                        .limite(contrato.limite())
                                        .carreraBase(contrato.carreraBase()));
        carga.faltan().ifPresent(respuesta::faltan);
        carga.sobran().ifPresent(respuesta::sobran);
        return respuesta;
    }

    /**
     * Las inconsistencias del panel repartidas por carrera, para el tablero (D-133). Sin
     * distributivo, creado en false.
     */
    @Override
    public ResponseEntity<InconsistenciasPorCarrera> consultarInconsistenciasPorCarrera(
            String periodo) {
        return ResponseEntity.ok(
                porCarrera
                        .porCarrera(periodo)
                        .map(
                                cuentas ->
                                        new InconsistenciasPorCarrera(periodo, true)
                                                .version(cuentas.numero())
                                                .carreras(
                                                        cuentas.carreras().stream()
                                                                .map(
                                                                        InternoGeneracionControlador
                                                                                ::deCarrera)
                                                                .toList()))
                        .orElseGet(() -> new InconsistenciasPorCarrera(periodo, false)));
    }

    private static InconsistenciasDeCarrera deCarrera(
            ec.mdd.generacion.dominio.InconsistenciasPorCarrera.DeCarrera una) {
        InconsistenciasDeCarrera respuesta =
                new InconsistenciasDeCarrera(una.duras(), una.blandas(), una.justificadas());
        una.carrera().ifPresent(respuesta::carrera);
        return respuesta;
    }

    /**
     * La cuenta del panel de inconsistencias, calculada igual que el panel, sin el detalle
     * (F02-H03, D-130). Un periodo que no existe o sin normativa responde con los códigos del
     * panel.
     */
    @Override
    public ResponseEntity<InconsistenciasAbiertasDelPeriodo> consultarInconsistenciasAbiertas(
            String periodo) {
        PanelDeInconsistencias calculado = panel.panel(periodo);
        InconsistenciasAbiertasDelPeriodo respuesta =
                new InconsistenciasAbiertasDelPeriodo(periodo, calculado.creado());
        if (calculado.creado()) {
            respuesta
                    .version(calculado.numero())
                    .abiertas(
                            new TotalesDelPanel(
                                    Math.toIntExact(calculado.abiertas(Severidad.DURA)),
                                    Math.toIntExact(calculado.abiertas(Severidad.BLANDA))));
        }
        return ResponseEntity.ok(respuesta);
    }

    @Override
    public ResponseEntity<CargasCongeladas> consultarCargasCongeladas(
            String periodo, Integer numero) {
        return contenido
                .cargas(periodo, numero)
                .map(
                        cargas ->
                                new CargasCongeladas(
                                        cargas.hash(),
                                        cargas.docentes().stream()
                                                .map(InternoGeneracionControlador::docente)
                                                .toList()))
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    public ResponseEntity<CargaCongeladaDelDocente> consultarCargaCongelada(
            String periodo, Integer numero, String identificacion) {
        return contenido
                .carga(periodo, numero, identificacion)
                .map(InternoGeneracionControlador::respuesta)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // F19-H01 (D-119): el contenido de todos los docentes en una llamada, para el CSV para SIGA.
    @Override
    public ResponseEntity<ContenidoCongeladoCompleto> consultarContenidoCongelado(
            String periodo, Integer numero) {
        return contenido
                .contenido(periodo, numero)
                .map(
                        completo -> {
                            ContenidoCongeladoCompleto respuesta =
                                    new ContenidoCongeladoCompleto(
                                            completo.hash(),
                                            completo.cargas().stream()
                                                    .map(
                                                            carga ->
                                                                    respuesta(
                                                                            new CargaDeLaVersion(
                                                                                    completo.hash(),
                                                                                    carga)))
                                                    .toList());
                            // F19-H02 (D-120): solo si se registraron al congelar.
                            completo.inconsistencias()
                                    .ifPresent(
                                            abiertas ->
                                                    respuesta.setInconsistenciasAbiertas(
                                                            new InconsistenciasAlCongelar(
                                                                    abiertas.duras(),
                                                                    abiertas.blandas())));
                            return respuesta;
                        })
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // F20-H02 (D-117): las horas y la dedicación de cada docente, para el reporte general.
    private static DocenteCongelado docente(DocenteDeLaVersion docente) {
        DocenteCongelado respuesta =
                new DocenteCongelado(
                        docente.identificacion(), docente.nombre(), horas(docente.horas()));
        docente.dedicacion()
                .ifPresent(una -> respuesta.dedicacion(Dedicacion.fromValue(una.name())));
        return respuesta;
    }

    private static HorasPorComponente horas(CargaHoraria horas) {
        return new HorasPorComponente(
                horas.clase(),
                horas.otrasDocencia(),
                horas.investigacion(),
                horas.vinculacion(),
                horas.gestion());
    }

    private static CargaCongeladaDelDocente respuesta(CargaDeLaVersion deLaVersion) {
        CargaCongelada carga = deLaVersion.carga();
        DatosDelDocenteCongelado docente =
                new DatosDelDocenteCongelado(carga.identificacion(), carga.nombre());
        carga.tipoIdentificacion()
                .ifPresent(
                        una ->
                                docente.tipoIdentificacion(
                                        ec.mdd.generacion.adaptadores.entrada.api
                                                .TipoDeIdentificacion.fromValue(una.name())));
        carga.dedicacion().ifPresent(una -> docente.dedicacion(Dedicacion.fromValue(una.name())));
        carga.horasContratadas().ifPresent(docente::horasContratadas);
        return new CargaCongeladaDelDocente(
                deLaVersion.hash(),
                docente,
                carga.asignaturas().stream()
                        .map(
                                una ->
                                        new AsignaturaCongelada(
                                                una.codigo(),
                                                una.nombre(),
                                                una.paralelo(),
                                                una.carrera(),
                                                una.nombreCarrera(),
                                                una.horas()))
                        .toList(),
                carga.actividades().stream()
                        .map(
                                una ->
                                        new ActividadCongelada(
                                                        una.codigo(),
                                                        una.nombre(),
                                                        Componente.fromValue(
                                                                una.componente().name()),
                                                        una.horas())
                                                .carrera(una.carrera())
                                                .unidad(una.unidad())
                                                .proyecto(una.proyecto())
                                                .nombreProyecto(una.nombreProyecto()))
                        .toList(),
                horas(carga.horas()));
    }
}
