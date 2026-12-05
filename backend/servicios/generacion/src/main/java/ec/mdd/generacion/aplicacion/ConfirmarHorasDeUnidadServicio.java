package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.ActividadDelCatalogo;
import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.PlanificacionDeUnidad;
import ec.mdd.generacion.dominio.ProyectoDelDocente;
import ec.mdd.generacion.dominio.ProyectoNoValido;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ActividadFueraDelCatalogo;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.ActividadNoEncontrada;
import ec.mdd.generacion.puertos.entrada.ConfirmacionQuitada;
import ec.mdd.generacion.puertos.entrada.ConfirmarHorasDeUnidad;
import ec.mdd.generacion.puertos.entrada.DocenteNoActivo;
import ec.mdd.generacion.puertos.entrada.FueraDeLaEtapaDeUnidades;
import ec.mdd.generacion.puertos.entrada.OtraUnidad;
import ec.mdd.generacion.puertos.entrada.PeriodoCerrado;
import ec.mdd.generacion.puertos.entrada.PeriodoNoEncontrado;
import ec.mdd.generacion.puertos.entrada.PeriodoSinAbrir;
import ec.mdd.generacion.puertos.entrada.SinDistributivo;
import ec.mdd.generacion.puertos.entrada.SolicitudDeConfirmacion;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.DatosParaActividades;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import ec.mdd.generacion.puertos.salida.Transaccion;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Confirma y quita las horas de los participantes de los proyectos de una unidad, en la
 * planificación de la unidad (F08-H02, D-125). Una confirmación es una actividad no lectiva cuyo
 * dueño es la unidad: pasa por las mismas reglas duras que la de una carrera y por el tope común de
 * las horas aprobadas del participante.
 *
 * <p>Como el servicio del Coordinador, primero consulta a Docentes y después guarda, para no abrir
 * una transacción durante una llamada a otro proceso. La etapa se pregunta a Aprobación dentro de
 * la transacción, con su bloqueo compartido (D-99): un avance simultáneo espera. Con las mismas
 * horas no guarda ni registra (D-94).
 */
public final class ConfirmarHorasDeUnidadServicio implements ConfirmarHorasDeUnidad {

    /** La única etapa que admite las horas de una unidad. */
    static final String ETAPA_DE_UNIDADES = "BORRADOR_UNIDADES";

    private final DatosParaSugerencia datos;
    private final DatosParaActividades actividades;
    private final RepositorioDistributivos distributivos;
    private final RegistroDeCambios registro;
    private final Transaccion transaccion;
    private final EtapaDelConsolidado etapas;
    private final Clock reloj;

    /** Recibe los puertos de salida, la etapa de Aprobación y el reloj. */
    public ConfirmarHorasDeUnidadServicio(
            DatosParaSugerencia datos,
            DatosParaActividades actividades,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            Transaccion transaccion,
            EtapaDelConsolidado etapas,
            Clock reloj) {
        this.datos = datos;
        this.actividades = actividades;
        this.distributivos = distributivos;
        this.registro = registro;
        this.transaccion = transaccion;
        this.etapas = etapas;
        this.reloj = reloj;
    }

    @Override
    public ActividadGuardada confirmar(SolicitudDeConfirmacion solicitud) {
        return confirmar(solicitud, Optional.empty());
    }

    /**
     * Confirma con un modo de edición: el de la unidad en su etapa, o el del ajuste del Vicerrector
     * (D-127), que pasa por las mismas reglas sin exigir BORRADOR_UNIDADES.
     */
    ActividadGuardada confirmar(SolicitudDeConfirmacion solicitud, Optional<ModoDeEdicion> ajuste) {
        String periodo = solicitud.periodo();
        String unidad = solicitud.unidad();
        exigirSuUnidad(unidad, solicitud.unidadPropia());
        exigirPeriodoAbierto(periodo);
        ModoDeEdicion modo = ajuste.orElseGet(() -> deLaUnidad(periodo));
        VersionDistributivo version =
                distributivos.vigenteDe(periodo).orElseThrow(SinDistributivo::new);
        modo.exigirAntes(version);
        ActividadDelCatalogo delCatalogo =
                actividades.catalogo(periodo).orElseThrow(PeriodoSinAbrir::new).stream()
                        .filter(una -> una.codigo().equals(solicitud.actividad()))
                        .findFirst()
                        .orElseThrow(ActividadFueraDelCatalogo::new);
        DocenteActivo docente =
                datos.docentesActivos().stream()
                        .filter(activo -> activo.identificacion().equals(solicitud.docente()))
                        .findFirst()
                        .orElseThrow(DocenteNoActivo::new);
        ProyectosYCargosDelDocente delDocente =
                actividades
                        .proyectosYCargos(docente.identificacion(), periodo)
                        .orElseThrow(DocenteNoActivo::new);
        ProyectoDelDocente proyecto = proyectoDeLaUnidad(delCatalogo, solicitud, delDocente);
        ActividadNoLectiva confirmacion =
                ActividadNoLectiva.deUnidad(
                        unidad,
                        docente.identificacion(),
                        docente.nombre(),
                        delCatalogo.codigo(),
                        delCatalogo.nombre(),
                        delCatalogo.componente(),
                        proyecto.codigo(),
                        proyecto.nombre(),
                        solicitud.horas(),
                        reloj.instant(),
                        solicitud.quien());
        ReglasDeLaAsignacion reglas =
                new ReglasDeLaAsignacion(
                        docente,
                        delDocente,
                        datos.ofertaDelPeriodo(periodo).orElse(List.of()),
                        actividades.reglas(periodo).orElseThrow(PeriodoSinAbrir::new));
        return transaccion.ejecutar(
                () -> {
                    VersionDistributivo actual =
                            distributivos
                                    .bloquearVigente(periodo)
                                    .orElseThrow(SinDistributivo::new);
                    modo.exigir(actual);
                    actual.exigirTopeDelProyecto(proyecto, confirmacion);
                    reglas.exigir(actual, actual.conActividad(confirmacion));
                    Optional<ActividadNoLectiva> anterior =
                            actual.actividadDeUnidad(
                                    unidad,
                                    docente.identificacion(),
                                    delCatalogo.codigo(),
                                    proyecto.codigo());
                    // Con las mismas horas nada cambia: no se guarda ni se registra (D-94).
                    if (anterior.filter(confirmacion::mismasHorasQue).isPresent()) {
                        return new ActividadGuardada(anterior.get());
                    }
                    UUID destino = modo.destino(actual);
                    if (actual.planificacionDe(unidad).isEmpty()) {
                        distributivos.agregarPlanificacion(
                                destino, new PlanificacionDeUnidad(unidad));
                    }
                    distributivos.guardarActividad(destino, confirmacion);
                    modo.registrar(cambioGuardado(periodo, confirmacion, anterior));
                    return new ActividadGuardada(confirmacion);
                });
    }

    @Override
    public void quitar(ConfirmacionQuitada quitada) {
        quitar(quitada, Optional.empty());
    }

    /** Quita con un modo de edición: el de la unidad, o el del ajuste del Vicerrector (D-127). */
    void quitar(ConfirmacionQuitada quitada, Optional<ModoDeEdicion> ajuste) {
        String periodo = quitada.periodo();
        exigirSuUnidad(quitada.unidad(), quitada.unidadPropia());
        exigirPeriodoAbierto(periodo);
        ModoDeEdicion modo = ajuste.orElseGet(() -> deLaUnidad(periodo));
        VersionDistributivo version =
                distributivos.vigenteDe(periodo).orElseThrow(ActividadNoEncontrada::new);
        modo.exigirAntes(version);
        ActividadNoLectiva anterior =
                version.actividadDeUnidad(
                                quitada.unidad(),
                                quitada.docente(),
                                quitada.actividad(),
                                quitada.proyecto())
                        .orElseThrow(ActividadNoEncontrada::new);
        Instant ahora = reloj.instant();
        transaccion.ejecutar(
                () -> {
                    VersionDistributivo bloqueada =
                            distributivos
                                    .bloquearVigente(periodo)
                                    .orElseThrow(ActividadNoEncontrada::new);
                    modo.exigir(bloqueada);
                    if (!distributivos.quitarActividadDeUnidad(
                            modo.destino(bloqueada),
                            quitada.unidad(),
                            quitada.docente(),
                            quitada.actividad(),
                            quitada.proyecto())) {
                        throw new ActividadNoEncontrada();
                    }
                    modo.registrar(cambioQuitado(quitada, anterior, ahora));
                    return quitada;
                });
    }

    /**
     * El proyecto de la confirmación: uno del docente, del tipo de la actividad (RN-25) y de la
     * unidad (D-124). Uno de otra unidad no se distingue de uno que no existe.
     */
    private static ProyectoDelDocente proyectoDeLaUnidad(
            ActividadDelCatalogo delCatalogo,
            SolicitudDeConfirmacion solicitud,
            ProyectosYCargosDelDocente delDocente) {
        ProyectoDelDocente proyecto =
                delCatalogo
                        .exigir(solicitud.proyecto(), delDocente)
                        .orElseThrow(ProyectoNoValido::new);
        if (!solicitud.unidad().equals(proyecto.unidad())) {
            throw new ProyectoNoValido();
        }
        return proyecto;
    }

    /** La edición de la unidad: la versión editable y, con ella bloqueada, BORRADOR_UNIDADES. */
    private ModoDeEdicion deLaUnidad(String periodo) {
        return new ModoDeLaCarrera(
                VersionDistributivo::exigirVersionEditable,
                version -> {
                    version.exigirVersionEditable();
                    exigirLaEtapa(
                            periodo,
                            distributivos.creadoEn(periodo).orElseThrow(SinDistributivo::new));
                },
                registro);
    }

    private void exigirLaEtapa(String periodo, Instant creadoEn) {
        String etapa = etapas.etapa(periodo, creadoEn);
        if (!ETAPA_DE_UNIDADES.equals(etapa)) {
            throw new FueraDeLaEtapaDeUnidades(etapa);
        }
    }

    private static void exigirSuUnidad(String unidad, Optional<String> unidadPropia) {
        if (unidadPropia.isPresent() && !unidadPropia.get().equals(unidad)) {
            throw new OtraUnidad();
        }
    }

    private void exigirPeriodoAbierto(String periodo) {
        if (datos.periodoListo(periodo).orElseThrow(PeriodoNoEncontrado::new).cerrado()) {
            throw new PeriodoCerrado();
        }
    }

    private static CambioDeDistributivo cambioGuardado(
            String periodo,
            ActividadNoLectiva confirmacion,
            Optional<ActividadNoLectiva> anterior) {
        Map<String, Object> detalle =
                detalle(
                        periodo,
                        confirmacion.unidad(),
                        confirmacion.docente(),
                        confirmacion.actividad(),
                        confirmacion.proyecto());
        detalle.put("horas", texto(confirmacion.horas()));
        anterior.ifPresent(una -> detalle.put("horasAnteriores", texto(una.horas())));
        return new CambioDeDistributivo(
                confirmacion.asignadaEn(),
                confirmacion.asignadaPor(),
                CambioDeDistributivo.Accion.ACTIVIDAD_GUARDADA,
                detalle,
                anterior.map(ConfirmarHorasDeUnidadServicio::valores).orElse(Map.of()),
                valores(confirmacion));
    }

    private static CambioDeDistributivo cambioQuitado(
            ConfirmacionQuitada quitada, ActividadNoLectiva anterior, Instant ahora) {
        Map<String, Object> detalle =
                detalle(
                        quitada.periodo(),
                        quitada.unidad(),
                        quitada.docente(),
                        quitada.actividad(),
                        quitada.proyecto());
        detalle.put("horasAnteriores", texto(anterior.horas()));
        return new CambioDeDistributivo(
                ahora,
                quitada.quien(),
                CambioDeDistributivo.Accion.ACTIVIDAD_QUITADA,
                detalle,
                valores(anterior),
                Map.of());
    }

    /** Lo que cambia de una confirmación: sus horas (F17-H01). */
    private static Map<String, Object> valores(ActividadNoLectiva actividad) {
        return Map.of("horas", texto(actividad.horas()));
    }

    // El detalle de la bitácora: con la unidad en lugar de la carrera (FR-011).
    private static Map<String, Object> detalle(
            String periodo, String unidad, String docente, String actividad, String proyecto) {
        Map<String, Object> detalle = new HashMap<>();
        detalle.put("periodo", periodo);
        detalle.put("unidad", unidad);
        detalle.put("docente", docente);
        detalle.put("actividad", actividad);
        detalle.put("proyecto", proyecto);
        return detalle;
    }

    private static String texto(BigDecimal horas) {
        return horas.stripTrailingZeros().toPlainString();
    }
}
