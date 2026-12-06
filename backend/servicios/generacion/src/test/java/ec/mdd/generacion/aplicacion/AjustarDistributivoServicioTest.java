package ec.mdd.generacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ec.mdd.generacion.dominio.ActividadDelCatalogo;
import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.Dedicacion;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.EstadoDelParcial;
import ec.mdd.generacion.dominio.FormacionDelDocente;
import ec.mdd.generacion.dominio.HorasNoValidas;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.MotivoInvalido;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.PeriodoListo;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.ReglasDelPeriodo;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.dominio.TipoDeAjuste;
import ec.mdd.generacion.dominio.TipoDeIdentificacion;
import ec.mdd.generacion.dominio.TituloDeTercerNivel;
import ec.mdd.generacion.dominio.VersionCongelada;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ActividadFueraDelCatalogo;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.Ajustado;
import ec.mdd.generacion.puertos.entrada.AjusteDeOtroRol;
import ec.mdd.generacion.puertos.entrada.AjusteHecho;
import ec.mdd.generacion.puertos.entrada.AjustesDeLaVersion;
import ec.mdd.generacion.puertos.entrada.DocenteNoActivo;
import ec.mdd.generacion.puertos.entrada.FueraDeLaRevision;
import ec.mdd.generacion.puertos.entrada.HorasExcedidas;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import ec.mdd.generacion.puertos.entrada.PeriodoCerrado;
import ec.mdd.generacion.puertos.entrada.SolicitudDeAjuste;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.DatosParaActividades;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import ec.mdd.generacion.puertos.salida.Transaccion;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * El ajuste del Vicerrector (F11-H01, D-127), con la asignación de actividades real y los puertos
 * simulados con Mockito: el primer ajuste de la revisión crea la versión, los demás van a ella, y
 * cada uno queda como un ajuste con su motivo y una sola entrada en la bitácora.
 */
class AjustarDistributivoServicioTest {

    private static final String PERIODO = "2026-I";
    private static final String CARRERA = "TDS";
    private static final String DOCENTE = "0109990010";
    private static final String QUIEN = "vicerrectorado.demo";
    private static final Set<String> ROLES = Set.of("VICERRECTOR");
    private static final String MOTIVO = "Corrección pedida por el Consejo";
    private static final Instant CREADO = Instant.parse("2026-10-01T15:00:00Z");
    private static final Instant INICIO = Instant.parse("2026-11-20T15:00:00Z");
    private static final Instant AHORA = Instant.parse("2026-11-21T15:00:00Z");
    private static final UUID VERSION = UUID.randomUUID();
    private static final UUID NUEVA = UUID.randomUUID();
    private static final ActividadDelCatalogo PLANIFICAR =
            new ActividadDelCatalogo(
                    "140-b", "Planificar", Componente.OTRAS_DOCENCIA, List.of(), List.of());

    private final DatosParaSugerencia datos = mock(DatosParaSugerencia.class);
    private final DatosParaActividades actividades = mock(DatosParaActividades.class);
    private final RepositorioDistributivos distributivos = mock(RepositorioDistributivos.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final EtapaDelConsolidado etapas = mock(EtapaDelConsolidado.class);
    private final Transaccion transaccion =
            new Transaccion() {
                @Override
                public <T> T ejecutar(Supplier<T> trabajo) {
                    return trabajo.get();
                }
            };
    private final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);
    private final AsignarActividadServicio asignar =
            new AsignarActividadServicio(
                    datos, actividades, distributivos, registro, transaccion, reloj);
    private final AjustarDistributivoServicio servicio =
            new AjustarDistributivoServicio(
                    mock(ProponerDocenteServicio.class),
                    asignar,
                    mock(ConfirmarHorasDeUnidadServicio.class),
                    mock(JustificarInconsistenciaServicio.class),
                    distributivos,
                    registro,
                    etapas,
                    reloj);

    @Test
    void dadoElPrimerAjusteDeLaRevision_cuandoSeAjusta_entoncesCreaLaVersionYGuardaEnElla() {
        // El parcial ya se envió: el ajuste no exige el parcial editable, solo la versión.
        conTodo(vigente(2), Optional.empty(), Optional.empty());

        Ajustado<ActividadGuardada> ajustado = ajustarActividad("4");

        verify(distributivos).crearVersionNueva(VERSION, MotivoDeVersion.AJUSTE, QUIEN, AHORA);
        verify(distributivos).guardarActividad(eq(NUEVA), any());
        assertThat(ajustado.ajuste()).map(AjusteHecho::version).contains(3);
        assertThat(ajustado.ajuste()).map(AjusteHecho::versionCreada).contains(true);
        Ajuste ajuste = ajusteGuardado(NUEVA);
        assertThat(ajuste.tipo()).isEqualTo(TipoDeAjuste.ACTIVIDAD_GUARDADA);
        assertThat(ajuste.laCarrera()).contains(CARRERA);
        assertThat(ajuste.laUnidad()).isEmpty();
        assertThat(ajuste.docente()).isEqualTo(DOCENTE);
        assertThat(ajuste.objeto()).isEqualTo(Map.of("actividad", "140-b"));
        assertThat(ajuste.anterior()).isEmpty();
        assertThat(ajuste.nuevo()).isEqualTo(Map.of("horas", "4"));
        assertThat(ajuste.motivo()).isEqualTo(new MotivoDelAjuste(MOTIVO));
        assertThat(ajuste.por()).isEqualTo(QUIEN);
        assertThat(ajuste.en()).isEqualTo(AHORA);
        assertThat(ajusteHecho(ajustado).id()).isEqualTo(ajuste.id());
        CambioDeDistributivo entrada = unaEntrada();
        assertThat(entrada.accion()).isEqualTo(CambioDeDistributivo.Accion.DISTRIBUTIVO_AJUSTADO);
        assertThat(entrada.detalle())
                .containsEntry("version", 3)
                .containsEntry("versionCreada", true)
                .containsEntry("tipo", "ACTIVIDAD_GUARDADA")
                .containsEntry("carrera", CARRERA)
                .containsEntry("motivo", MOTIVO);
        assertThat(entrada.nuevo()).isEqualTo(Map.of("horas", "4"));
        verify(etapas).revisionParaAjustar(PERIODO, CREADO, ROLES);
    }

    @Test
    void dadoUnAjusteDeLaMismaRevision_cuandoSeAjusta_entoncesVaALaVigente() {
        conTodo(
                vigente(3),
                Optional.of(MotivoDeVersion.AJUSTE),
                Optional.of(INICIO.plusSeconds(3600)));

        Ajustado<ActividadGuardada> ajustado = ajustarActividad("4");

        verify(distributivos, never()).crearVersionNueva(any(), any(), any(), any());
        verify(distributivos).guardarActividad(eq(VERSION), any());
        ajusteGuardado(VERSION);
        assertThat(ajusteHecho(ajustado)).extracting(AjusteHecho::version).isEqualTo(3);
        assertThat(ajusteHecho(ajustado).versionCreada()).isFalse();
        assertThat(unaEntrada().detalle()).containsEntry("versionCreada", false);
    }

    @Test
    void dadoUnAjusteDeUnaRevisionAnterior_cuandoSeAjusta_entoncesCreaOtraVersion() {
        conTodo(
                vigente(3),
                Optional.of(MotivoDeVersion.AJUSTE),
                Optional.of(INICIO.minusSeconds(3600)));

        Ajustado<ActividadGuardada> ajustado = ajustarActividad("4");

        verify(distributivos).crearVersionNueva(VERSION, MotivoDeVersion.AJUSTE, QUIEN, AHORA);
        assertThat(ajusteHecho(ajustado).version()).isEqualTo(4);
    }

    @Test
    void dadaUnaVigenteDeRechazo_cuandoSeAjusta_entoncesCreaLaVersion() {
        conTodo(
                vigente(3),
                Optional.of(MotivoDeVersion.RECHAZO_EN_FIRMA),
                Optional.of(INICIO.plusSeconds(3600)));

        ajustarActividad("4");

        verify(distributivos).crearVersionNueva(VERSION, MotivoDeVersion.AJUSTE, QUIEN, AHORA);
    }

    @Test
    void dadasLasMismasHoras_cuandoSeAjusta_entoncesNoCreaNiGuardaNiRegistra() {
        // D-94: lo mismo no cambia nada.
        conTodo(vigente(2, actividad("4")), Optional.empty(), Optional.empty());

        Ajustado<ActividadGuardada> ajustado = ajustarActividad("4");

        assertThat(ajustado.ajuste()).isEmpty();
        assertNoCambioNada();
    }

    @Test
    void dadasHorasNoValidas_cuandoSeAjusta_entoncesNoCreaVersion() {
        // RF-28: las mismas reglas que la carrera, antes de crear la versión.
        conTodo(vigente(2), Optional.empty(), Optional.empty());

        assertThatThrownBy(() -> ajustarActividad("41")).isInstanceOf(HorasNoValidas.class);
        assertNoCambioNada();
    }

    @Test
    void dadasHorasQueNoCaben_cuandoSeAjusta_entoncesHorasExcedidasSinCrearVersion() {
        // RF-28: 38 h en otra carrera y 4 más pasan las 40 contratadas.
        conTodo(
                vigente(
                        2,
                        new ActividadNoLectiva(
                                "OTRA",
                                DOCENTE,
                                "PEREZ LUIS",
                                "140-b",
                                "Planificar",
                                Componente.OTRAS_DOCENCIA,
                                null,
                                null,
                                new BigDecimal("38"),
                                INICIO,
                                "coordinacion.demo")),
                Optional.empty(),
                Optional.empty());

        assertThatThrownBy(() -> ajustarActividad("4")).isInstanceOf(HorasExcedidas.class);
        assertNoCambioNada();
    }

    @Test
    void dadaUnaActividadFueraDelCatalogo_cuandoSeAjusta_entoncesNoCreaVersion() {
        conTodo(vigente(2), Optional.empty(), Optional.empty());

        assertThatThrownBy(
                        () ->
                                servicio.asignarActividad(
                                        solicitud(MOTIVO),
                                        CARRERA,
                                        DOCENTE,
                                        "143-i",
                                        new BigDecimal("4"),
                                        null))
                .isInstanceOf(ActividadFueraDelCatalogo.class);
        assertNoCambioNada();
    }

    @Test
    void dadoUnDocenteQueNoEstaActivo_cuandoSeAjusta_entoncesNoCreaVersion() {
        conTodo(vigente(2), Optional.empty(), Optional.empty());
        when(datos.docentesActivos()).thenReturn(List.of());

        assertThatThrownBy(() -> ajustarActividad("4")).isInstanceOf(DocenteNoActivo.class);
        assertNoCambioNada();
    }

    @Test
    void dadaUnaActividad_cuandoSeQuitaEnAjuste_entoncesLaQuitaDeLaNuevaConLoAnterior() {
        conTodo(vigente(2, actividad("4")), Optional.empty(), Optional.empty());
        when(distributivos.quitarActividad(NUEVA, CARRERA, DOCENTE, "140-b", null))
                .thenReturn(true);

        AjusteHecho hecho =
                servicio.quitarActividad(solicitud(MOTIVO), CARRERA, DOCENTE, "140-b", null);

        assertThat(hecho.versionCreada()).isTrue();
        Ajuste ajuste = ajusteGuardado(NUEVA);
        assertThat(ajuste.tipo()).isEqualTo(TipoDeAjuste.ACTIVIDAD_QUITADA);
        assertThat(ajuste.anterior()).isEqualTo(Map.of("horas", "4"));
        assertThat(ajuste.nuevo()).isEmpty();
        assertThat(unaEntrada().anterior()).isEqualTo(Map.of("horas", "4"));
    }

    @Test
    void dadoElDistributivoFueraDeLaRevision_cuandoSeAjusta_entoncesFueraSinCambiarNada() {
        conTodo(vigente(2), Optional.empty(), Optional.empty());
        when(etapas.revisionParaAjustar(PERIODO, CREADO, ROLES))
                .thenReturn(new RevisionParaAjustar.FueraDeLaRevision("EN_CONSOLIDACION"));

        assertThatThrownBy(() -> ajustarActividad("4"))
                .isInstanceOfSatisfying(
                        FueraDeLaRevision.class,
                        error -> assertThat(error.etapa()).isEqualTo("EN_CONSOLIDACION"));
        assertNoCambioNada();
    }

    @Test
    void dadoOtroRol_cuandoSeAjusta_entoncesAjusteDeOtroRolSinCambiarNada() {
        conTodo(vigente(2), Optional.empty(), Optional.empty());
        when(etapas.revisionParaAjustar(PERIODO, CREADO, ROLES))
                .thenReturn(new RevisionParaAjustar.RolDeOtraEtapa());

        assertThatThrownBy(() -> ajustarActividad("4")).isInstanceOf(AjusteDeOtroRol.class);
        assertNoCambioNada();
    }

    @Test
    void dadaLaVersionCongelada_cuandoSeAjusta_entoncesCongeladaSinPreguntarAAprobacion() {
        conTodo(
                new VersionDistributivo(
                        VERSION,
                        2,
                        EstadoDeVersion.CONGELADA,
                        List.of(new ParcialCarrera(CARRERA, EstadoDelParcial.ENVIADO)),
                        List.of()),
                Optional.empty(),
                Optional.empty());

        assertThatThrownBy(() -> ajustarActividad("4")).isInstanceOf(VersionCongelada.class);
        verifyNoInteractions(etapas);
        assertNoCambioNada();
    }

    @Test
    void dadoElPeriodoCerrado_cuandoSeAjusta_entoncesCerradoAntesQueLoDemas() {
        conTodo(vigente(2), Optional.empty(), Optional.empty());
        when(datos.periodoListo(PERIODO))
                .thenReturn(Optional.of(new PeriodoListo(true, true, true)));

        assertThatThrownBy(() -> ajustarActividad("4")).isInstanceOf(PeriodoCerrado.class);
        verifyNoInteractions(etapas);
        assertNoCambioNada();
    }

    @Test
    void dadoUnMotivoCorto_cuandoSeAjusta_entoncesMotivoInvalidoSinConsultarANadie() {
        assertThatThrownBy(
                        () ->
                                servicio.asignarActividad(
                                        solicitud("  corto   "),
                                        CARRERA,
                                        DOCENTE,
                                        "140-b",
                                        new BigDecimal("4"),
                                        null))
                .isInstanceOf(MotivoInvalido.class);
        verifyNoInteractions(etapas, distributivos, registro, datos);
    }

    @Test
    void dadaUnaVersionConAjustes_cuandoSeConsultan_entoncesConSuNumeroYMotivo() {
        Ajuste uno =
                new Ajuste(
                        UUID.randomUUID(),
                        TipoDeAjuste.ACTIVIDAD_GUARDADA,
                        CARRERA,
                        null,
                        DOCENTE,
                        Map.of("actividad", "140-b"),
                        Map.of(),
                        Map.of("horas", "4"),
                        new MotivoDelAjuste(MOTIVO),
                        QUIEN,
                        AHORA);
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.of(vigente(3)));
        when(distributivos.motivoDe(PERIODO, 3)).thenReturn(Optional.of(MotivoDeVersion.AJUSTE));
        when(distributivos.ajustesDe(VERSION)).thenReturn(List.of(uno));

        AjustesDeLaVersion ajustes = servicio.ajustes(PERIODO);

        assertThat(ajustes.version()).isEqualTo(3);
        assertThat(ajustes.motivo()).contains(MotivoDeVersion.AJUSTE);
        assertThat(ajustes.ajustes()).containsExactly(uno);
    }

    private Ajustado<ActividadGuardada> ajustarActividad(String horas) {
        return servicio.asignarActividad(
                solicitud(MOTIVO), CARRERA, DOCENTE, "140-b", new BigDecimal(horas), null);
    }

    private static SolicitudDeAjuste solicitud(String motivo) {
        return new SolicitudDeAjuste(PERIODO, QUIEN, ROLES, motivo);
    }

    private void conTodo(
            VersionDistributivo vigente,
            Optional<MotivoDeVersion> motivo,
            Optional<Instant> creadaEn) {
        when(datos.periodoListo(PERIODO))
                .thenReturn(Optional.of(new PeriodoListo(true, false, true)));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of()));
        when(datos.docentesActivos()).thenReturn(List.of(docente()));
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.of(vigente));
        when(distributivos.bloquearVigente(PERIODO)).thenReturn(Optional.of(vigente));
        when(distributivos.creadoEn(PERIODO)).thenReturn(Optional.of(CREADO));
        when(distributivos.motivoDe(PERIODO, vigente.numero())).thenReturn(motivo);
        when(distributivos.creadaEn(PERIODO, vigente.numero())).thenReturn(creadaEn);
        when(distributivos.crearVersionNueva(any(), any(), anyString(), any())).thenReturn(NUEVA);
        when(etapas.revisionParaAjustar(PERIODO, CREADO, ROLES))
                .thenReturn(new RevisionParaAjustar.Permitida(INICIO));
        when(actividades.reglas(PERIODO))
                .thenReturn(
                        Optional.of(
                                new ReglasDelPeriodo(
                                        new BigDecimal("40"),
                                        new BigDecimal("16"),
                                        Severidad.BLANDA)));
        when(actividades.catalogo(PERIODO)).thenReturn(Optional.of(List.of(PLANIFICAR)));
        when(actividades.proyectosYCargos(DOCENTE, PERIODO))
                .thenReturn(Optional.of(new ProyectosYCargosDelDocente(List.of(), List.of())));
    }

    private Ajuste ajusteGuardado(UUID version) {
        ArgumentCaptor<Ajuste> ajuste = ArgumentCaptor.forClass(Ajuste.class);
        verify(distributivos).guardarAjuste(eq(version), ajuste.capture());
        return ajuste.getValue();
    }

    private CambioDeDistributivo unaEntrada() {
        ArgumentCaptor<CambioDeDistributivo> cambio =
                ArgumentCaptor.forClass(CambioDeDistributivo.class);
        verify(registro).registrar(cambio.capture());
        return cambio.getValue();
    }

    private static AjusteHecho ajusteHecho(Ajustado<?> ajustado) {
        return ajustado.ajuste().orElseThrow();
    }

    private void assertNoCambioNada() {
        verify(distributivos, never()).crearVersionNueva(any(), any(), any(), any());
        verify(distributivos, never()).guardarActividad(any(), any());
        verify(distributivos, never()).guardarAjuste(any(), any());
        verify(registro, never()).registrar(any());
    }

    private static VersionDistributivo vigente(int numero, ActividadNoLectiva... actividades) {
        return new VersionDistributivo(
                VERSION,
                numero,
                EstadoDeVersion.EDITABLE,
                List.of(new ParcialCarrera(CARRERA, EstadoDelParcial.ENVIADO)),
                List.of(),
                List.of(actividades));
    }

    private static ActividadNoLectiva actividad(String horas) {
        return new ActividadNoLectiva(
                CARRERA,
                DOCENTE,
                "PEREZ LUIS",
                "140-b",
                "Planificar",
                Componente.OTRAS_DOCENCIA,
                null,
                null,
                new BigDecimal(horas),
                INICIO,
                "coordinacion.demo");
    }

    private static DocenteActivo docente() {
        return new DocenteActivo(
                TipoDeIdentificacion.CEDULA,
                DOCENTE,
                "PEREZ LUIS",
                Dedicacion.TC,
                40,
                "C1",
                new FormacionDelDocente(
                        new TituloDeTercerNivel("Título", "06", "061"),
                        List.of(),
                        List.of(),
                        List.of()));
    }
}
