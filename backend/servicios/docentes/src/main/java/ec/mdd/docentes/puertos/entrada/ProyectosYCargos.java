package ec.mdd.docentes.puertos.entrada;

import ec.mdd.docentes.dominio.Proyecto;
import ec.mdd.docentes.dominio.TipoDeCargo;
import java.util.List;
import java.util.Map;

/**
 * Lo que Generación necesita para asignarle una actividad a un docente (RN-25, principio IX).
 *
 * @param proyectos los proyectos asignables del periodo en los que participa
 * @param cargos sus cargos vigentes
 * @param unidades la unidad de cada proyecto, por su código, si hay una sola de su gestión (D-125)
 */
public record ProyectosYCargos(
        List<Proyecto> proyectos, List<TipoDeCargo> cargos, Map<String, String> unidades) {

    /** Copia las listas y el mapa. */
    public ProyectosYCargos {
        proyectos = List.copyOf(proyectos);
        cargos = List.copyOf(cargos);
        unidades = Map.copyOf(unidades);
    }

    /** Sin unidades conocidas. */
    public ProyectosYCargos(List<Proyecto> proyectos, List<TipoDeCargo> cargos) {
        this(proyectos, cargos, Map.of());
    }
}
