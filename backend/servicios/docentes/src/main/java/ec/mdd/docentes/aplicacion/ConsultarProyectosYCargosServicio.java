package ec.mdd.docentes.aplicacion;

import ec.mdd.docentes.dominio.Asignabilidad;
import ec.mdd.docentes.dominio.EstadoDeCargo;
import ec.mdd.docentes.dominio.Proyecto;
import ec.mdd.docentes.dominio.Referencias;
import ec.mdd.docentes.puertos.entrada.ConsultarCargos;
import ec.mdd.docentes.puertos.entrada.ConsultarProyectos;
import ec.mdd.docentes.puertos.entrada.ConsultarProyectosYCargos;
import ec.mdd.docentes.puertos.entrada.DocenteNoEncontrado;
import ec.mdd.docentes.puertos.entrada.ProyectoConsultado;
import ec.mdd.docentes.puertos.entrada.ProyectosYCargos;
import ec.mdd.docentes.puertos.salida.ReferenciasAcademicas;
import ec.mdd.docentes.puertos.salida.RepositorioDocentes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Los proyectos asignables en los que participa un docente y sus cargos vigentes (RN-25). */
public final class ConsultarProyectosYCargosServicio implements ConsultarProyectosYCargos {

    private final RepositorioDocentes docentes;
    private final ConsultarProyectos proyectos;
    private final ConsultarCargos cargos;
    private final ReferenciasAcademicas referencias;

    /** Recibe el repositorio de los docentes, las consultas de proyectos y cargos y Académico. */
    public ConsultarProyectosYCargosServicio(
            RepositorioDocentes docentes,
            ConsultarProyectos proyectos,
            ConsultarCargos cargos,
            ReferenciasAcademicas referencias) {
        this.docentes = docentes;
        this.proyectos = proyectos;
        this.cargos = cargos;
        this.referencias = referencias;
    }

    @Override
    public ProyectosYCargos delDocente(String identificacion, String periodo) {
        docentes.buscar(identificacion).orElseThrow(DocenteNoEncontrado::new);
        List<Proyecto> suyos =
                proyectos.listar(periodo, null, null).stream()
                        .filter(uno -> asignable(uno) && participa(uno, identificacion))
                        .map(ProyectoConsultado::proyecto)
                        .toList();
        // F08-H02, D-125: la unidad de cada proyecto, la de la gestión de su tipo (D-124).
        Map<String, String> unidades = new HashMap<>();
        if (!suyos.isEmpty()) {
            Referencias academicas = referencias.referencias();
            suyos.forEach(
                    uno ->
                            academicas
                                    .unidadDeLaGestion(uno.tipo().gestion())
                                    .ifPresent(unidad -> unidades.put(uno.codigo(), unidad)));
        }
        return new ProyectosYCargos(
                suyos,
                cargos.listar(EstadoDeCargo.VIGENTE, identificacion).stream()
                        .map(uno -> uno.cargo().tipo())
                        .toList(),
                unidades);
    }

    private static boolean asignable(ProyectoConsultado proyecto) {
        return proyecto.asignabilidad().map(Asignabilidad::asignable).orElse(false);
    }

    private static boolean participa(ProyectoConsultado proyecto, String identificacion) {
        return proyecto.proyecto().participantes().stream()
                .anyMatch(uno -> uno.docente().equals(identificacion));
    }
}
