package ec.mdd.docentes.adaptadores.entrada;

import ec.mdd.docentes.adaptadores.entrada.api.CargoVigente;
import ec.mdd.docentes.adaptadores.entrada.api.Dedicacion;
import ec.mdd.docentes.adaptadores.entrada.api.DocenteActivo;
import ec.mdd.docentes.adaptadores.entrada.api.ElementoDeFormacion;
import ec.mdd.docentes.adaptadores.entrada.api.FormacionDelDocente;
import ec.mdd.docentes.adaptadores.entrada.api.InternoApi;
import ec.mdd.docentes.adaptadores.entrada.api.ProyectoDelDocente;
import ec.mdd.docentes.adaptadores.entrada.api.ProyectosYCargosDelDocente;
import ec.mdd.docentes.adaptadores.entrada.api.TercerNivelDeFormacion;
import ec.mdd.docentes.adaptadores.entrada.api.TipoDeCargo;
import ec.mdd.docentes.adaptadores.entrada.api.TipoDeProyecto;
import ec.mdd.docentes.dominio.Cargo;
import ec.mdd.docentes.dominio.DatoInvalido;
import ec.mdd.docentes.dominio.Docente;
import ec.mdd.docentes.dominio.EstadoDeCargo;
import ec.mdd.docentes.dominio.FichaAcademica;
import ec.mdd.docentes.dominio.Proyecto;
import ec.mdd.docentes.puertos.entrada.CargoConsultado;
import ec.mdd.docentes.puertos.entrada.ConsultarCargos;
import ec.mdd.docentes.puertos.entrada.ConsultarDocentesActivos;
import ec.mdd.docentes.puertos.entrada.ConsultarDocentesConProyecto;
import ec.mdd.docentes.puertos.entrada.ConsultarFormacion;
import ec.mdd.docentes.puertos.entrada.ConsultarProyectosYCargos;
import ec.mdd.docentes.puertos.entrada.DocenteNoEncontrado;
import ec.mdd.docentes.puertos.entrada.ProyectosYCargos;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Las consultas de Docentes entre procesos (ADR-023). Solo con el token de proceso, por la ruta
 * {@code /interno/**}; el API Gateway no las enruta. Devuelven solo lo necesario: nada de contacto
 * ni de contrato, ni las asignaturas afines, que no suman (principio IX).
 */
@RestController
class InternoDocentesControlador implements InternoApi {

    private final ConsultarFormacion consultar;
    private final ConsultarDocentesActivos activos;
    private final ConsultarProyectosYCargos proyectosYCargos;
    private final ConsultarDocentesConProyecto conProyecto;
    private final ConsultarCargos cargos;

    InternoDocentesControlador(
            ConsultarFormacion consultar,
            ConsultarDocentesActivos activos,
            ConsultarProyectosYCargos proyectosYCargos,
            ConsultarDocentesConProyecto conProyecto,
            ConsultarCargos cargos) {
        this.consultar = consultar;
        this.activos = activos;
        this.proyectosYCargos = proyectosYCargos;
        this.conProyecto = conProyecto;
        this.cargos = cargos;
    }

    @Override
    public ResponseEntity<List<CargoVigente>> consultarCargosVigentes() {
        return ResponseEntity.ok(
                cargos.listar(EstadoDeCargo.VIGENTE, null).stream()
                        .map(CargoConsultado::cargo)
                        .map(InternoDocentesControlador::respuesta)
                        .toList());
    }

    @Override
    public ResponseEntity<FormacionDelDocente> consultarFormacion(String identificacion) {
        try {
            return ResponseEntity.ok(respuesta(consultar.formacion(identificacion)));
        } catch (DocenteNoEncontrado error) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @Override
    public ResponseEntity<List<ec.mdd.docentes.adaptadores.entrada.api.DocenteConProyecto>>
            consultarDocentesConProyecto(String periodo) {
        return ResponseEntity.ok(
                conProyecto.delPeriodo(periodo).stream()
                        .map(
                                uno ->
                                        new ec.mdd.docentes.adaptadores.entrada.api
                                                .DocenteConProyecto(
                                                uno.docente(),
                                                uno.tipos().stream()
                                                        .map(Enum::name)
                                                        .sorted()
                                                        .toList()))
                        .toList());
    }

    @Override
    public ResponseEntity<List<DocenteActivo>> consultarDocentesActivos() {
        return ResponseEntity.ok(
                activos.activos().stream().map(InternoDocentesControlador::respuesta).toList());
    }

    @Override
    public ResponseEntity<ProyectosYCargosDelDocente> consultarProyectosYCargosDelDocente(
            String identificacion, String periodo) {
        try {
            ProyectosYCargos delDocente = proyectosYCargos.delDocente(identificacion, periodo);
            return ResponseEntity.ok(
                    new ProyectosYCargosDelDocente(
                            delDocente.proyectos().stream()
                                    .map(
                                            uno ->
                                                    respuesta(
                                                            uno,
                                                            identificacion,
                                                            delDocente
                                                                    .unidades()
                                                                    .get(uno.codigo())))
                                    .toList(),
                            delDocente.cargos().stream()
                                    .map(cargo -> TipoDeCargo.fromValue(cargo.name()))
                                    .toList()));
        } catch (DocenteNoEncontrado | DatoInvalido error) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    // F08-H02, D-125: las horas del docente como participante y la unidad del proyecto.
    private static ProyectoDelDocente respuesta(
            Proyecto proyecto, String identificacion, String unidad) {
        return new ProyectoDelDocente(
                        proyecto.codigo(),
                        proyecto.nombre(),
                        TipoDeProyecto.fromValue(proyecto.tipo().name()),
                        proyecto.participantes().stream()
                                .filter(uno -> uno.docente().equals(identificacion))
                                .map(ec.mdd.docentes.dominio.Participante::horas)
                                .findFirst()
                                .orElseThrow())
                .unidad(unidad);
    }

    private static DocenteActivo respuesta(Docente docente) {
        return new DocenteActivo(
                DocenteActivo.TipoIdentificacionEnum.fromValue(
                        docente.identificacion().tipo().name()),
                docente.identificacion().numero(),
                docente.datos().nombreCompleto(),
                Dedicacion.fromValue(docente.datos().dedicacion().name()),
                docente.datos().horasContratadas(),
                docente.datos().carreraBase(),
                respuesta(docente.datos().ficha()));
    }

    private static CargoVigente respuesta(Cargo cargo) {
        CargoVigente vigente = new CargoVigente(cargo.docente(), cargo.tipo().name());
        vigente.setCarrera(cargo.carrera());
        return vigente;
    }

    private static FormacionDelDocente respuesta(FichaAcademica ficha) {
        return new FormacionDelDocente(
                new TercerNivelDeFormacion(
                        ficha.tercerNivel().titulo(),
                        ficha.tercerNivel().campo().amplio(),
                        ficha.tercerNivel().campo().especifico()),
                ficha.cuartoNivel().stream()
                        .map(
                                titulo ->
                                        new ElementoDeFormacion(
                                                titulo.titulo(), titulo.campoEspecifico()))
                        .toList(),
                ficha.experiencia().stream()
                        .map(
                                cargo ->
                                        new ElementoDeFormacion(
                                                cargo.cargo(), cargo.campoEspecifico()))
                        .toList(),
                ficha.cursos().stream()
                        .map(
                                curso ->
                                        new ElementoDeFormacion(
                                                curso.nombre(), curso.campoEspecifico()))
                        .toList());
    }
}
