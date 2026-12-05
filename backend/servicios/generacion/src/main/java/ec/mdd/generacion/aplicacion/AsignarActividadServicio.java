package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.ActividadDelCatalogo;
import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.ProyectoDelDocente;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ActividadFueraDelCatalogo;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.ActividadNoEncontrada;
import ec.mdd.generacion.puertos.entrada.ActividadQuitada;
import ec.mdd.generacion.puertos.entrada.AsignarActividad;
import ec.mdd.generacion.puertos.entrada.DocenteNoActivo;
import ec.mdd.generacion.puertos.entrada.OtraCarrera;
import ec.mdd.generacion.puertos.entrada.PeriodoCerrado;
import ec.mdd.generacion.puertos.entrada.PeriodoNoEncontrado;
import ec.mdd.generacion.puertos.entrada.PeriodoSinAbrir;
import ec.mdd.generacion.puertos.entrada.SinDistributivo;
import ec.mdd.generacion.puertos.entrada.SolicitudDeActividad;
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
 * Asigna y quita actividades no lectivas. Lo que exige cada una lo decide el dominio, con los datos
 * de sus dueños. Sin horas suficientes se guarda igual, con un aviso, hasta F07-H02 (D-78). Primero
 * consulta y después guarda, para no abrir una transacción durante una llamada a otro proceso. Con
 * las mismas horas no guarda ni registra (D-94).
 */
public final class AsignarActividadServicio implements AsignarActividad {

    private final DatosParaSugerencia datos;
    private final DatosParaActividades actividades;
    private final RepositorioDistributivos distributivos;
    private final RegistroDeCambios registro;
    private final Transaccion transaccion;
    private final Clock reloj;

    /** Recibe los puertos de salida y el reloj. */
    public AsignarActividadServicio(
            DatosParaSugerencia datos,
            DatosParaActividades actividades,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            Transaccion transaccion,
            Clock reloj) {
        this.datos = datos;
        this.actividades = actividades;
        this.distributivos = distributivos;
        this.registro = registro;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    @Override
    public ActividadGuardada asignar(SolicitudDeActividad solicitud) {
        return asignar(solicitud, Optional.empty());
    }

    /**
     * Asigna con un modo de edición: el de la carrera, o el del ajuste del Vicerrector (D-127), que
     * pasa por las mismas reglas.
     */
    ActividadGuardada asignar(SolicitudDeActividad solicitud, Optional<ModoDeEdicion> ajuste) {
        String periodo = solicitud.periodo();
        String carrera = solicitud.carrera();
        exigirSuCarrera(carrera, solicitud.carreraPropia());
        exigirPeriodoAbierto(periodo);
        ModoDeEdicion modo = ajuste.orElseGet(() -> deLaCarrera(carrera));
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
        Optional<ProyectoDelDocente> proyecto =
                delCatalogo.exigir(solicitud.proyecto(), delDocente);
        Instant ahora = reloj.instant();
        ActividadNoLectiva actividad =
                new ActividadNoLectiva(
                        carrera,
                        docente.identificacion(),
                        docente.nombre(),
                        delCatalogo.codigo(),
                        delCatalogo.nombre(),
                        delCatalogo.componente(),
                        proyecto.map(ProyectoDelDocente::codigo).orElse(null),
                        proyecto.map(ProyectoDelDocente::nombre).orElse(null),
                        solicitud.horas(),
                        ahora,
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
                    // F08-H02, D-125: el tope común de las horas aprobadas del participante,
                    // con lo que confirmó la unidad.
                    proyecto.ifPresent(uno -> actual.exigirTopeDelProyecto(uno, actividad));
                    reglas.exigir(actual, actual.conActividad(actividad));
                    Optional<ActividadNoLectiva> anterior =
                            actual.actividadDe(
                                    carrera,
                                    docente.identificacion(),
                                    delCatalogo.codigo(),
                                    actividad.proyecto());
                    // Con las mismas horas nada cambia: no se guarda ni se registra (D-94).
                    if (anterior.filter(actividad::mismasHorasQue).isPresent()) {
                        return new ActividadGuardada(anterior.get());
                    }
                    UUID destino = modo.destino(actual);
                    if (actual.parcialDe(carrera).isEmpty()) {
                        distributivos.agregarParcial(destino, ParcialCarrera.nuevo(carrera));
                    }
                    distributivos.guardarActividad(destino, actividad);
                    modo.registrar(cambioGuardado(periodo, actividad, anterior));
                    return new ActividadGuardada(actividad);
                });
    }

    @Override
    public void quitar(ActividadQuitada quitada) {
        quitar(quitada, Optional.empty());
    }

    /** Quita con un modo de edición: el de la carrera, o el del ajuste del Vicerrector (D-127). */
    void quitar(ActividadQuitada quitada, Optional<ModoDeEdicion> ajuste) {
        String periodo = quitada.periodo();
        exigirSuCarrera(quitada.carrera(), quitada.carreraPropia());
        exigirPeriodoAbierto(periodo);
        ModoDeEdicion modo = ajuste.orElseGet(() -> deLaCarrera(quitada.carrera()));
        VersionDistributivo version =
                distributivos.vigenteDe(periodo).orElseThrow(ActividadNoEncontrada::new);
        modo.exigirAntes(version);
        ActividadNoLectiva anterior =
                version.actividadDe(
                                quitada.carrera(),
                                quitada.docente(),
                                quitada.actividad(),
                                quitada.proyecto())
                        .orElseThrow(ActividadNoEncontrada::new);
        Instant ahora = reloj.instant();
        transaccion.ejecutar(
                () -> {
                    // F13-H01, research §7: con la versión bloqueada, como asignar; si se congeló
                    // o se envió mientras tanto, no se quita.
                    VersionDistributivo bloqueada =
                            distributivos
                                    .bloquearVigente(periodo)
                                    .orElseThrow(ActividadNoEncontrada::new);
                    modo.exigir(bloqueada);
                    if (!distributivos.quitarActividad(
                            modo.destino(bloqueada),
                            quitada.carrera(),
                            quitada.docente(),
                            quitada.actividad(),
                            quitada.proyecto())) {
                        throw new ActividadNoEncontrada();
                    }
                    modo.registrar(cambioQuitado(quitada, anterior, ahora));
                    return quitada;
                });
    }

    // La edición de la carrera: su parcial editable, salvo la versión congelada (F13-H01).
    private ModoDeEdicion deLaCarrera(String carrera) {
        return ModoDeLaCarrera.exigiendo(version -> version.exigirEditable(carrera), registro);
    }

    private static void exigirSuCarrera(String carrera, Optional<String> carreraPropia) {
        if (carreraPropia.isPresent() && !carreraPropia.get().equals(carrera)) {
            throw new OtraCarrera();
        }
    }

    private void exigirPeriodoAbierto(String periodo) {
        if (datos.periodoListo(periodo).orElseThrow(PeriodoNoEncontrado::new).cerrado()) {
            throw new PeriodoCerrado();
        }
    }

    private static CambioDeDistributivo cambioGuardado(
            String periodo, ActividadNoLectiva actividad, Optional<ActividadNoLectiva> anterior) {
        Map<String, Object> detalle =
                detalle(
                        periodo,
                        actividad.carrera(),
                        actividad.docente(),
                        actividad.actividad(),
                        actividad.proyecto());
        detalle.put("horas", texto(actividad.horas()));
        anterior.ifPresent(una -> detalle.put("horasAnteriores", texto(una.horas())));
        return new CambioDeDistributivo(
                actividad.asignadaEn(),
                actividad.asignadaPor(),
                CambioDeDistributivo.Accion.ACTIVIDAD_GUARDADA,
                detalle,
                anterior.map(AsignarActividadServicio::valores).orElse(Map.of()),
                valores(actividad));
    }

    private static CambioDeDistributivo cambioQuitado(
            ActividadQuitada quitada, ActividadNoLectiva anterior, Instant ahora) {
        Map<String, Object> detalle =
                detalle(
                        quitada.periodo(),
                        quitada.carrera(),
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

    /** Lo que cambia de una actividad: sus horas (F17-H01). */
    private static Map<String, Object> valores(ActividadNoLectiva actividad) {
        return Map.of("horas", texto(actividad.horas()));
    }

    private static Map<String, Object> detalle(
            String periodo, String carrera, String docente, String actividad, String proyecto) {
        Map<String, Object> detalle = new HashMap<>();
        detalle.put("periodo", periodo);
        detalle.put("carrera", carrera);
        detalle.put("docente", docente);
        detalle.put("actividad", actividad);
        if (proyecto != null) {
            detalle.put("proyecto", proyecto);
        }
        return detalle;
    }

    private static String texto(BigDecimal horas) {
        return horas.stripTrailingZeros().toPlainString();
    }
}
