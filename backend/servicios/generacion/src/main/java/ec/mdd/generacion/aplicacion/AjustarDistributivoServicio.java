package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.EntradaDelPanel;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.TipoDeInconsistencia;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.ActividadQuitada;
import ec.mdd.generacion.puertos.entrada.Ajustado;
import ec.mdd.generacion.puertos.entrada.AjustarDistributivo;
import ec.mdd.generacion.puertos.entrada.AjusteHecho;
import ec.mdd.generacion.puertos.entrada.AjustesDeLaVersion;
import ec.mdd.generacion.puertos.entrada.ConfirmacionQuitada;
import ec.mdd.generacion.puertos.entrada.ResultadoDePropuesta;
import ec.mdd.generacion.puertos.entrada.SinDistributivo;
import ec.mdd.generacion.puertos.entrada.SolicitudDeActividad;
import ec.mdd.generacion.puertos.entrada.SolicitudDeAjuste;
import ec.mdd.generacion.puertos.entrada.SolicitudDeConfirmacion;
import ec.mdd.generacion.puertos.entrada.SolicitudDeJustificacion;
import ec.mdd.generacion.puertos.entrada.SolicitudDePropuesta;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

/**
 * El ajuste del Vicerrector en la revisión (F11-H01, D-127). No valida nada por su cuenta: usa las
 * operaciones de las carreras con el modo del ajuste, así que un ajuste cumple las mismas reglas
 * (RF-28). El motivo se exige primero, antes de consultar a nadie.
 */
public final class AjustarDistributivoServicio implements AjustarDistributivo {

    private final ProponerDocenteServicio propuestas;
    private final AsignarActividadServicio actividades;
    private final ConfirmarHorasDeUnidadServicio unidades;
    private final JustificarInconsistenciaServicio justificaciones;
    private final RepositorioDistributivos distributivos;
    private final RegistroDeCambios registro;
    private final EtapaDelConsolidado etapas;
    private final Clock reloj;

    /** Recibe las operaciones de las carreras, los puertos y el reloj. */
    public AjustarDistributivoServicio(
            ProponerDocenteServicio propuestas,
            AsignarActividadServicio actividades,
            ConfirmarHorasDeUnidadServicio unidades,
            JustificarInconsistenciaServicio justificaciones,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            EtapaDelConsolidado etapas,
            Clock reloj) {
        this.propuestas = propuestas;
        this.actividades = actividades;
        this.unidades = unidades;
        this.justificaciones = justificaciones;
        this.distributivos = distributivos;
        this.registro = registro;
        this.etapas = etapas;
        this.reloj = reloj;
    }

    @Override
    public Ajustado<ResultadoDePropuesta> proponer(
            SolicitudDeAjuste ajuste,
            String asignatura,
            String paralelo,
            String docente,
            String texto) {
        ModoDelAjuste modo = modo(ajuste);
        ResultadoDePropuesta resultado =
                propuestas.proponer(
                        new SolicitudDePropuesta(
                                ajuste.periodo(),
                                asignatura,
                                paralelo,
                                docente,
                                texto,
                                Optional.empty(),
                                ajuste.quien()),
                        Optional.of(modo));
        return new Ajustado<>(resultado, modo.hecho());
    }

    @Override
    public AjusteHecho quitarPropuesta(
            SolicitudDeAjuste ajuste, String asignatura, String paralelo) {
        ModoDelAjuste modo = modo(ajuste);
        propuestas.quitar(
                ajuste.periodo(),
                asignatura,
                paralelo,
                Optional.empty(),
                ajuste.quien(),
                Optional.of(modo));
        return hecho(modo);
    }

    @Override
    public Ajustado<ActividadGuardada> asignarActividad(
            SolicitudDeAjuste ajuste,
            String carrera,
            String docente,
            String actividad,
            BigDecimal horas,
            String proyecto) {
        ModoDelAjuste modo = modo(ajuste);
        ActividadGuardada guardada =
                actividades.asignar(
                        new SolicitudDeActividad(
                                ajuste.periodo(),
                                carrera,
                                docente,
                                actividad,
                                horas,
                                proyecto,
                                Optional.empty(),
                                ajuste.quien()),
                        Optional.of(modo));
        return new Ajustado<>(guardada, modo.hecho());
    }

    @Override
    public AjusteHecho quitarActividad(
            SolicitudDeAjuste ajuste,
            String carrera,
            String docente,
            String actividad,
            String proyecto) {
        ModoDelAjuste modo = modo(ajuste);
        actividades.quitar(
                new ActividadQuitada(
                        ajuste.periodo(),
                        carrera,
                        docente,
                        actividad,
                        proyecto,
                        Optional.empty(),
                        ajuste.quien()),
                Optional.of(modo));
        return hecho(modo);
    }

    @Override
    public Ajustado<ActividadGuardada> confirmarHorasDeUnidad(
            SolicitudDeAjuste ajuste,
            String unidad,
            String docente,
            String actividad,
            BigDecimal horas,
            String proyecto) {
        ModoDelAjuste modo = modo(ajuste);
        ActividadGuardada guardada =
                unidades.confirmar(
                        new SolicitudDeConfirmacion(
                                ajuste.periodo(),
                                unidad,
                                docente,
                                actividad,
                                horas,
                                proyecto,
                                Optional.empty(),
                                ajuste.quien()),
                        Optional.of(modo));
        return new Ajustado<>(guardada, modo.hecho());
    }

    @Override
    public AjusteHecho quitarHorasDeUnidad(
            SolicitudDeAjuste ajuste,
            String unidad,
            String docente,
            String actividad,
            String proyecto) {
        ModoDelAjuste modo = modo(ajuste);
        unidades.quitar(
                new ConfirmacionQuitada(
                        ajuste.periodo(),
                        unidad,
                        docente,
                        actividad,
                        proyecto,
                        Optional.empty(),
                        ajuste.quien()),
                Optional.of(modo));
        return hecho(modo);
    }

    @Override
    public Ajustado<EntradaDelPanel> justificar(
            SolicitudDeAjuste ajuste, TipoDeInconsistencia tipo, String objeto) {
        ModoDelAjuste modo = modo(ajuste);
        EntradaDelPanel entrada =
                justificaciones.justificar(
                        new SolicitudDeJustificacion(
                                ajuste.periodo(), tipo, objeto, ajuste.motivo(), ajuste.quien()),
                        Optional.of(modo));
        return new Ajustado<>(entrada, modo.hecho());
    }

    @Override
    public AjustesDeLaVersion ajustes(String periodo) {
        VersionDistributivo vigente =
                distributivos.vigenteDe(periodo).orElseThrow(SinDistributivo::new);
        return new AjustesDeLaVersion(
                vigente.numero(),
                distributivos.motivoDe(periodo, vigente.numero()),
                distributivos.ajustesDe(vigente.id()));
    }

    // El motivo primero: un motivo inválido no consulta a nadie (D-127).
    private ModoDelAjuste modo(SolicitudDeAjuste ajuste) {
        return new ModoDelAjuste(
                ajuste.periodo(),
                ajuste.quien(),
                ajuste.roles(),
                new MotivoDelAjuste(ajuste.motivo()),
                distributivos,
                registro,
                etapas,
                reloj.instant());
    }

    // Quitar siempre cambia algo: si no había qué quitar, la operación ya lanzó su excepción.
    private static AjusteHecho hecho(ModoDelAjuste modo) {
        return modo.hecho().orElseThrow(() -> new IllegalStateException("Sin ajuste"));
    }
}
