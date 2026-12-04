package ec.mdd.generacion.adaptadores.entrada;

import ec.mdd.generacion.adaptadores.entrada.api.ActividadAsignada;
import ec.mdd.generacion.adaptadores.entrada.api.ActividadGuardada;
import ec.mdd.generacion.adaptadores.entrada.api.ActividadNueva;
import ec.mdd.generacion.adaptadores.entrada.api.Componente;
import ec.mdd.generacion.adaptadores.entrada.api.ConfirmacionDeHoras;
import ec.mdd.generacion.adaptadores.entrada.api.HorasDeCarreraContraProyecto;
import ec.mdd.generacion.adaptadores.entrada.api.PlanificacionDeUnidad;
import ec.mdd.generacion.adaptadores.entrada.api.PlanificacionDeUnidadApi;
import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.HorasNoValidas;
import ec.mdd.generacion.puertos.entrada.ConfirmacionQuitada;
import ec.mdd.generacion.puertos.entrada.ConfirmarHorasDeUnidad;
import ec.mdd.generacion.puertos.entrada.ConsultarPlanificacionDeUnidad;
import ec.mdd.generacion.puertos.entrada.OtraUnidad;
import ec.mdd.generacion.puertos.entrada.SolicitudDeConfirmacion;
import ec.mdd.plataforma.errores.nucleo.AlcanceDeUnidad;
import ec.mdd.plataforma.errores.nucleo.DetalleRespuesta;
import ec.mdd.plataforma.errores.nucleo.SolicitudInvalida;
import java.util.List;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

/**
 * La planificación de la unidad (F08-H02, D-125): el Gestor de investigación o de vinculación
 * confirma, corrige y quita las horas de los participantes de los proyectos de su unidad. Con
 * alcance propio solo toca su unidad ({@link AlcanceDeUnidad}, D-124); otra responde el 403 común.
 */
@RestController
class PlanificacionDeUnidadControlador implements PlanificacionDeUnidadApi {

    private static final String LEER =
            "hasAnyAuthority('PERMISO_PROYECTOS:LECTURA', 'PERMISO_DISTRIBUTIVO:LECTURA')";
    private static final String ESCRIBIR = "hasAuthority('PERMISO_PROYECTOS:ESCRITURA')";
    private static final List<String> PERMISOS_DE_LECTURA =
            List.of("PROYECTOS:LECTURA", "DISTRIBUTIVO:LECTURA");
    private static final List<String> PERMISOS_DE_ESCRITURA = List.of("PROYECTOS:ESCRITURA");
    private static final String OTRA_UNIDAD = "La planificación es de otra unidad";

    private final ConfirmarHorasDeUnidad confirmar;
    private final ConsultarPlanificacionDeUnidad consultar;

    PlanificacionDeUnidadControlador(
            ConfirmarHorasDeUnidad confirmar, ConsultarPlanificacionDeUnidad consultar) {
        this.confirmar = confirmar;
        this.consultar = consultar;
    }

    @Override
    @PreAuthorize(ESCRIBIR)
    public ResponseEntity<ActividadGuardada> confirmarHorasDeUnidad(
            String periodo, String unidad, String docente, String actividad, ActividadNueva nueva) {
        if (nueva.getProyecto() == null) {
            throw new SolicitudInvalida(
                    List.of(new DetalleRespuesta("proyecto", "Elige el proyecto.")));
        }
        try {
            ec.mdd.generacion.puertos.entrada.ActividadGuardada guardada =
                    confirmar.confirmar(
                            new SolicitudDeConfirmacion(
                                    periodo,
                                    unidad,
                                    docente,
                                    actividad,
                                    nueva.getHoras(),
                                    nueva.getProyecto(),
                                    unidadPropia(PERMISOS_DE_ESCRITURA),
                                    quien()));
            return ResponseEntity.ok(new ActividadGuardada(asignada(guardada.actividad())));
        } catch (OtraUnidad error) {
            throw new AccessDeniedException(OTRA_UNIDAD, error);
        } catch (HorasNoValidas error) {
            throw new SolicitudInvalida(
                    List.of(
                            new DetalleRespuesta(
                                    "horas",
                                    "Escribe unas horas mayores que 0 y hasta 40, con hasta dos"
                                            + " decimales.")));
        }
    }

    @Override
    @PreAuthorize(ESCRIBIR)
    public ResponseEntity<Void> quitarHorasDeUnidad(
            String periodo, String unidad, String docente, String actividad, String proyecto) {
        try {
            confirmar.quitar(
                    new ConfirmacionQuitada(
                            periodo,
                            unidad,
                            docente,
                            actividad,
                            proyecto,
                            unidadPropia(PERMISOS_DE_ESCRITURA),
                            quien()));
            return ResponseEntity.noContent().build();
        } catch (OtraUnidad error) {
            throw new AccessDeniedException(OTRA_UNIDAD, error);
        }
    }

    @Override
    @PreAuthorize(LEER)
    public ResponseEntity<PlanificacionDeUnidad> consultarPlanificacionDeUnidad(
            String periodo, String unidad) {
        try {
            ConsultarPlanificacionDeUnidad.Planificacion planificacion =
                    consultar.planificacion(periodo, unidad, unidadPropia(PERMISOS_DE_LECTURA));
            return ResponseEntity.ok(
                    new PlanificacionDeUnidad(
                            planificacion.creado(),
                            planificacion.etapaAbierta(),
                            planificacion.confirmaciones().stream()
                                    .map(PlanificacionDeUnidadControlador::confirmacion)
                                    .toList(),
                            planificacion.deLasCarreras().stream()
                                    .map(
                                            una ->
                                                    new HorasDeCarreraContraProyecto(
                                                            una.docente(),
                                                            una.proyecto(),
                                                            una.carrera(),
                                                            una.horas()))
                                    .toList()));
        } catch (OtraUnidad error) {
            throw new AccessDeniedException(OTRA_UNIDAD, error);
        }
    }

    private static ConfirmacionDeHoras confirmacion(ActividadNoLectiva una) {
        return new ConfirmacionDeHoras(
                una.docente(),
                una.nombreDocente(),
                una.actividad(),
                una.nombreActividad(),
                Componente.fromValue(una.componente().name()),
                una.proyecto(),
                una.nombreProyecto(),
                una.horas());
    }

    static ActividadAsignada asignada(ActividadNoLectiva actividad) {
        ActividadAsignada asignada =
                new ActividadAsignada(
                        actividad.actividad(),
                        actividad.nombreActividad(),
                        Componente.fromValue(actividad.componente().name()),
                        actividad.horas());
        asignada.setProyecto(actividad.proyecto());
        asignada.setNombreProyecto(actividad.nombreProyecto());
        return asignada;
    }

    // La unidad de quien solo toca «lo propio»; vacía si toca todas (D-124).
    private static Optional<String> unidadPropia(List<String> permisos) {
        return AlcanceDeUnidad.propia(
                SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList(),
                permisos);
    }

    private static String quien() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
