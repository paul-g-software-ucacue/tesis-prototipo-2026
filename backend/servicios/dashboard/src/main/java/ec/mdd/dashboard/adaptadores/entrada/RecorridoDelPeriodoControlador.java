package ec.mdd.dashboard.adaptadores.entrada;

import ec.mdd.dashboard.adaptadores.entrada.api.AvanceDelPeriodo;
import ec.mdd.dashboard.adaptadores.entrada.api.CargaDeDocente;
import ec.mdd.dashboard.adaptadores.entrada.api.CargaDocente;
import ec.mdd.dashboard.adaptadores.entrada.api.CargaDocenteDelTablero;
import ec.mdd.dashboard.adaptadores.entrada.api.CarreraDelRecorrido;
import ec.mdd.dashboard.adaptadores.entrada.api.EtapaDelTablero;
import ec.mdd.dashboard.adaptadores.entrada.api.EventoDelRecorrido;
import ec.mdd.dashboard.adaptadores.entrada.api.FirmasDeVersion;
import ec.mdd.dashboard.adaptadores.entrada.api.HorasEnCarrera;
import ec.mdd.dashboard.adaptadores.entrada.api.InconsistenciasDeCarrera;
import ec.mdd.dashboard.adaptadores.entrada.api.InconsistenciasPorCarrera;
import ec.mdd.dashboard.adaptadores.entrada.api.ParcialDeCarrera;
import ec.mdd.dashboard.adaptadores.entrada.api.PlazoDelTramo;
import ec.mdd.dashboard.adaptadores.entrada.api.RecorridoDelPeriodo;
import ec.mdd.dashboard.adaptadores.entrada.api.SeccionDeLaCarga;
import ec.mdd.dashboard.adaptadores.entrada.api.SeccionDelAvance;
import ec.mdd.dashboard.adaptadores.entrada.api.SeccionDelRecorrido;
import ec.mdd.dashboard.adaptadores.entrada.api.TableroApi;
import ec.mdd.dashboard.adaptadores.entrada.api.TramoDelRecorrido;
import ec.mdd.dashboard.dominio.EtapaDelRecorrido;
import ec.mdd.dashboard.dominio.Evento;
import ec.mdd.dashboard.dominio.Tramo;
import ec.mdd.dashboard.puertos.entrada.ConsultarAvanceDelPeriodo;
import ec.mdd.dashboard.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.dashboard.puertos.entrada.ConsultarRecorridoDelPeriodo;
import ec.mdd.plataforma.errores.nucleo.AlcanceDeCarrera;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * El tablero: el recorrido del periodo (historia 1, D-131, D-132), el avance por carrera (historia
 * 2, D-133) y la carga docente (historia 3, D-134), con el mismo permiso que el estado del periodo
 * (D-130): «Distributivo: lectura» sobre toda la institución.
 */
@RestController
class RecorridoDelPeriodoControlador implements TableroApi {

    private static final String LECTURA = "DISTRIBUTIVO:LECTURA";

    private final ConsultarRecorridoDelPeriodo consultar;
    private final ConsultarAvanceDelPeriodo avance;
    private final ConsultarCargaDocente cargaDocente;

    RecorridoDelPeriodoControlador(
            ConsultarRecorridoDelPeriodo consultar,
            ConsultarAvanceDelPeriodo avance,
            ConsultarCargaDocente cargaDocente) {
        this.consultar = consultar;
        this.avance = avance;
        this.cargaDocente = cargaDocente;
    }

    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:LECTURA')")
    public ResponseEntity<CargaDocenteDelTablero> consultarCargaDocente(String periodo) {
        if (!AlcanceDeCarrera.sobreTodo(EstadoDelPeriodoControlador.autoridades(), LECTURA)) {
            throw new AccessDeniedException("El tablero es de toda la institución");
        }
        ec.mdd.dashboard.dominio.CargaDocenteDelTablero leida = cargaDocente.carga(periodo);
        Set<SeccionDeLaCarga> sinCargar = new LinkedHashSet<>();
        leida.seccionesSinCargar().stream()
                .sorted()
                .map(una -> SeccionDeLaCarga.fromValue(una.name()))
                .forEach(sinCargar::add);
        CargaDocenteDelTablero respuesta =
                new CargaDocenteDelTablero(
                        leida.periodo(),
                        leida.consultadoEn().atOffset(ZoneOffset.UTC),
                        leida.creado(),
                        sinCargar);
        leida.carga()
                .ifPresent(
                        carga ->
                                respuesta.carga(
                                        new CargaDocente(
                                                carga.version(),
                                                carga.docentes().stream()
                                                        .map(
                                                                RecorridoDelPeriodoControlador
                                                                        ::deDocente)
                                                        .toList())));
        return ResponseEntity.ok(respuesta);
    }

    private static CargaDeDocente deDocente(ec.mdd.dashboard.dominio.CargaDeDocente uno) {
        CargaDeDocente respuesta =
                new CargaDeDocente(
                        uno.nombre(),
                        uno.asignadas(),
                        uno.clase().stream()
                                .map(una -> new HorasEnCarrera(una.carrera(), una.horas()))
                                .toList(),
                        uno.noLectivas());
        uno.contrato()
                .ifPresent(
                        contrato ->
                                respuesta
                                        .dedicacion(
                                                CargaDeDocente.DedicacionEnum.fromValue(
                                                        contrato.dedicacion()))
                                        .horasContratadas(contrato.horasContratadas())
                                        .limite(contrato.limite())
                                        .faltan(contrato.faltan())
                                        .sobran(contrato.sobran())
                                        .carreraBase(contrato.carreraBase()));
        return respuesta;
    }

    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:LECTURA')")
    public ResponseEntity<AvanceDelPeriodo> consultarAvanceDelPeriodo(String periodo) {
        if (!AlcanceDeCarrera.sobreTodo(EstadoDelPeriodoControlador.autoridades(), LECTURA)) {
            throw new AccessDeniedException("El tablero es de toda la institución");
        }
        ec.mdd.dashboard.dominio.AvanceDelPeriodo leido = avance.avance(periodo);
        Set<SeccionDelAvance> sinCargar = new LinkedHashSet<>();
        leido.seccionesSinCargar().stream()
                .sorted()
                .map(una -> SeccionDelAvance.fromValue(una.name()))
                .forEach(sinCargar::add);
        AvanceDelPeriodo respuesta =
                new AvanceDelPeriodo(
                        leido.periodo(),
                        leido.consultadoEn().atOffset(ZoneOffset.UTC),
                        leido.creado(),
                        sinCargar);
        if (!leido.creado()) {
            return ResponseEntity.ok(respuesta);
        }
        respuesta.parciales(
                leido.parciales().stream()
                        .map(
                                una ->
                                        new ParcialDeCarrera(
                                                una.carrera(),
                                                una.nombre(),
                                                ParcialDeCarrera.EstadoEnum.fromValue(
                                                        una.estado().name())))
                        .toList());
        leido.inconsistencias()
                .ifPresent(
                        cuentas ->
                                respuesta.inconsistencias(
                                        new InconsistenciasPorCarrera(
                                                cuentas.version(),
                                                cuentas.carreras().stream()
                                                        .map(
                                                                RecorridoDelPeriodoControlador
                                                                        ::deCarrera)
                                                        .toList())));
        return ResponseEntity.ok(respuesta);
    }

    private static InconsistenciasDeCarrera deCarrera(
            ec.mdd.dashboard.dominio.InconsistenciasPorCarrera.DeCarrera una) {
        InconsistenciasDeCarrera respuesta =
                new InconsistenciasDeCarrera(una.duras(), una.blandas(), una.justificadas());
        una.carrera().ifPresent(respuesta::carrera);
        return respuesta;
    }

    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:LECTURA')")
    public ResponseEntity<RecorridoDelPeriodo> consultarRecorridoDelPeriodo(String periodo) {
        if (!AlcanceDeCarrera.sobreTodo(EstadoDelPeriodoControlador.autoridades(), LECTURA)) {
            throw new AccessDeniedException("El tablero es de toda la institución");
        }
        return ResponseEntity.ok(respuesta(consultar.recorrido(periodo)));
    }

    private static RecorridoDelPeriodo respuesta(
            ec.mdd.dashboard.dominio.RecorridoDelPeriodo recorrido) {
        Set<SeccionDelRecorrido> sinCargar = new LinkedHashSet<>();
        recorrido.seccionesSinCargar().stream()
                .sorted()
                .map(una -> SeccionDelRecorrido.fromValue(una.name()))
                .forEach(sinCargar::add);
        RecorridoDelPeriodo respuesta =
                new RecorridoDelPeriodo(
                        recorrido.periodo(),
                        recorrido.consultadoEn().atOffset(ZoneOffset.UTC),
                        recorrido.creado(),
                        sinCargar);
        if (!recorrido.creado()) {
            return respuesta;
        }
        return respuesta
                .carreras(
                        recorrido.carreras().stream()
                                .map(RecorridoDelPeriodoControlador::carrera)
                                .toList())
                .etapas(
                        recorrido.etapas().stream()
                                .map(RecorridoDelPeriodoControlador::etapa)
                                .toList())
                .tramos(
                        recorrido.tramos().stream()
                                .map(RecorridoDelPeriodoControlador::tramo)
                                .toList())
                .eventos(
                        recorrido.eventos().stream()
                                .map(RecorridoDelPeriodoControlador::evento)
                                .toList())
                .firmas(
                        recorrido.firmas().stream()
                                .map(
                                        una ->
                                                new FirmasDeVersion(
                                                        una.version(),
                                                        una.anulada(),
                                                        una.rechazada(),
                                                        una.pasos().stream()
                                                                .map(
                                                                        EstadoDelPeriodoControlador
                                                                                ::paso)
                                                                .toList()))
                                .toList());
    }

    private static CarreraDelRecorrido carrera(ec.mdd.dashboard.dominio.CarreraDelRecorrido una) {
        CarreraDelRecorrido carrera = new CarreraDelRecorrido(una.codigo(), una.nombre());
        una.sede().ifPresent(carrera::sede);
        una.nombreDeSede().ifPresent(carrera::nombreDeSede);
        return carrera;
    }

    private static EtapaDelTablero etapa(EtapaDelRecorrido una) {
        EtapaDelTablero etapa = new EtapaDelTablero(una.etapa(), una.nombre());
        una.plazoDias().ifPresent(etapa::plazoDias);
        return etapa;
    }

    private static TramoDelRecorrido tramo(Tramo uno) {
        TramoDelRecorrido tramo =
                new TramoDelRecorrido(
                        uno.etapa(),
                        uno.nombreDeEtapa(),
                        uno.version(),
                        uno.llegada().atOffset(ZoneOffset.UTC));
        uno.salida().ifPresent(salida -> tramo.salida(salida.atOffset(ZoneOffset.UTC)));
        uno.plazo()
                .ifPresent(
                        plazo ->
                                tramo.plazo(
                                        new PlazoDelTramo(
                                                plazo.dias(),
                                                plazo.fechaLimite(),
                                                PlazoDelTramo.EstadoEnum.fromValue(
                                                        plazo.estado().name()),
                                                plazo.diasVencidos())));
        return tramo;
    }

    private static EventoDelRecorrido evento(Evento uno) {
        EventoDelRecorrido evento =
                new EventoDelRecorrido(
                        EventoDelRecorrido.TipoEnum.fromValue(uno.tipo().name()),
                        uno.desde(),
                        uno.hacia(),
                        uno.version(),
                        uno.quien(),
                        uno.nombre(),
                        uno.momento().atOffset(ZoneOffset.UTC));
        uno.carrera().ifPresent(evento::carrera);
        uno.rol().ifPresent(evento::rol);
        uno.observacion().ifPresent(evento::observacion);
        return evento;
    }
}
