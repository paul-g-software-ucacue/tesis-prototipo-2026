package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ConsultarPlanificacionDeUnidad;
import ec.mdd.generacion.puertos.entrada.OtraUnidad;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import java.util.List;
import java.util.Optional;

/**
 * La planificación de una unidad (F08-H02, D-125): si la etapa está abierta, lo confirmado por la
 * unidad y lo que las carreras asignaron contra un proyecto. La pantalla lo cruza con los
 * participantes y sus horas aprobadas de F08-H01.
 */
public final class ConsultarPlanificacionDeUnidadServicio
        implements ConsultarPlanificacionDeUnidad {

    private final RepositorioDistributivos distributivos;
    private final EtapaDelConsolidado etapas;

    /** Recibe el repositorio y la etapa de Aprobación. */
    public ConsultarPlanificacionDeUnidadServicio(
            RepositorioDistributivos distributivos, EtapaDelConsolidado etapas) {
        this.distributivos = distributivos;
        this.etapas = etapas;
    }

    @Override
    public Planificacion planificacion(
            String periodo, String unidad, Optional<String> unidadPropia) {
        if (unidadPropia.isPresent() && !unidadPropia.get().equals(unidad)) {
            throw new OtraUnidad();
        }
        Optional<VersionDistributivo> vigente = distributivos.vigenteDe(periodo);
        if (vigente.isEmpty()) {
            return new Planificacion(false, false, List.of(), List.of());
        }
        VersionDistributivo version = vigente.get();
        boolean abierta =
                distributivos
                        .creadoEn(periodo)
                        .map(
                                creadoEn ->
                                        ConfirmarHorasDeUnidadServicio.ETAPA_DE_UNIDADES.equals(
                                                etapas.etapa(periodo, creadoEn)))
                        .orElse(false);
        List<ActividadNoLectiva> confirmaciones =
                version.actividades().stream().filter(una -> unidad.equals(una.unidad())).toList();
        List<HorasDeCarrera> deLasCarreras =
                version.actividades().stream()
                        .filter(una -> una.carrera() != null && una.proyecto() != null)
                        .map(
                                una ->
                                        new HorasDeCarrera(
                                                una.docente(),
                                                una.proyecto(),
                                                una.carrera(),
                                                una.horas()))
                        .toList();
        return new Planificacion(true, abierta, confirmaciones, deLasCarreras);
    }
}
