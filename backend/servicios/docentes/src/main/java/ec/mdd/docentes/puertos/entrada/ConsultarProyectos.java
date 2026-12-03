package ec.mdd.docentes.puertos.entrada;

import ec.mdd.docentes.dominio.DatoInvalido;
import ec.mdd.docentes.dominio.EstadoDeProyecto;
import ec.mdd.docentes.dominio.TipoDeProyecto;
import ec.mdd.docentes.dominio.UnidadNoValida;
import java.util.List;
import java.util.Optional;

/**
 * Caso de uso: consultar los proyectos aprobados y si son asignables en un periodo (F03-H05,
 * RF-18). Refleja {@code listarProyectos} y {@code consultarProyecto}. Con una unidad, solo los de
 * esa unidad, la del Gestor de investigación o de vinculación (F08-H01, D-124).
 */
public interface ConsultarProyectos {

    /**
     * Los proyectos por código.
     *
     * @param periodo el código de un periodo de Académico, para decir si cada uno es asignable; o
     *     {@code null}
     * @param tipo solo los de ese tipo; o {@code null}
     * @param estado solo los de ese estado; o {@code null}
     * @throws DatoInvalido en {@code periodo} si el periodo no existe
     */
    default List<ProyectoConsultado> listar(
            String periodo, TipoDeProyecto tipo, EstadoDeProyecto estado) {
        return listar(periodo, tipo, estado, Optional.empty());
    }

    /**
     * Los proyectos por código, solo los de una unidad si se da.
     *
     * @param unidad la unidad del Gestor: solo los proyectos cuyo tipo es de su gestión; vacía,
     *     todos
     * @throws DatoInvalido en {@code periodo} si el periodo no existe
     * @throws UnidadNoValida si la unidad no existe, está inactiva o no es de G06 ni de G07
     */
    List<ProyectoConsultado> listar(
            String periodo, TipoDeProyecto tipo, EstadoDeProyecto estado, Optional<String> unidad);

    /**
     * Un proyecto.
     *
     * @param periodo como en {@link #listar}
     * @throws ProyectoNoEncontrado si no hay un proyecto con ese código
     * @throws DatoInvalido en {@code periodo} si el periodo no existe
     */
    default ProyectoConsultado proyecto(String codigo, String periodo) {
        return proyecto(codigo, periodo, Optional.empty());
    }

    /**
     * Un proyecto, si es de la unidad que se da.
     *
     * @param unidad la unidad del Gestor; vacía, cualquiera
     * @throws ProyectoNoEncontrado si no hay un proyecto con ese código, o si es de otra unidad
     * @throws DatoInvalido en {@code periodo} si el periodo no existe
     * @throws UnidadNoValida si la unidad no existe, está inactiva o no es de G06 ni de G07
     */
    ProyectoConsultado proyecto(String codigo, String periodo, Optional<String> unidad);
}
