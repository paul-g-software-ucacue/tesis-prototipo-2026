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
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.Dedicacion;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.FormacionDelDocente;
import ec.mdd.generacion.dominio.HorasDelProyectoExcedidas;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.PeriodoListo;
import ec.mdd.generacion.dominio.PlanificacionDeUnidad;
import ec.mdd.generacion.dominio.ProyectoDelDocente;
import ec.mdd.generacion.dominio.ProyectoNoValido;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.ReglasDelPeriodo;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.dominio.TipoDeIdentificacion;
import ec.mdd.generacion.dominio.TituloDeTercerNivel;
import ec.mdd.generacion.dominio.VersionCongelada;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.ActividadGuardada;
import ec.mdd.generacion.puertos.entrada.ActividadNoEncontrada;
import ec.mdd.generacion.puertos.entrada.ConfirmacionQuitada;
import ec.mdd.generacion.puertos.entrada.FueraDeLaEtapaDeUnidades;
import ec.mdd.generacion.puertos.entrada.HorasExcedidas;
import ec.mdd.generacion.puertos.entrada.OtraUnidad;
import ec.mdd.generacion.puertos.entrada.PeriodoCerrado;
import ec.mdd.generacion.puertos.entrada.SinDistributivo;
import ec.mdd.generacion.puertos.entrada.SolicitudDeConfirmacion;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.DatosParaActividades;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import ec.mdd.generacion.puertos.salida.Transaccion;
import ec.mdd.plataforma.eventos.ProcesoConError;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Confirmar y quitar las horas de un participante en la planificación de la unidad (F08-H02,
 * D-125), con los puertos simulados con Mockito.
 */
class ConfirmarHorasDeUnidadServicioTest {

    private static final String PERIODO = "2026-I";
    private static final String UNIDAD = "G-INV";
    private static final String DOCENTE = "0109990234";
    private static final String PROYECTO = "INV-2026-02";
    private static final String QUIEN = "gestion.demo";
    private static final Instant AHORA = Instant.parse("2026-12-03T15:00:00Z");
    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");
    private static final UUID VERSION = UUID.randomUUID();
    private static final PeriodoListo ABIERTO = new PeriodoListo(true, false, true);

    private static final ActividadDelCatalogo INVESTIGAR =
            new ActividadDelCatalogo(
                    "141-a",
                    "Investigar",
                    Componente.INVESTIGACION,
                    List.of("INVESTIGACION"),
                    List.of());
    private static final ActividadDelCatalogo VINCULAR =
            new ActividadDelCatalogo(
                    "142-a", "Vincular", Componente.VINCULACION, List.of("VINCULACION"), List.of());
    private static final ActividadDelCatalogo PLANIFICAR =
            new ActividadDelCatalogo(
                    "140-b", "Planificar", Componente.OTRAS_DOCENCIA, List.of(), List.of());
    private static final ProyectoDelDocente DE_LA_UNIDAD =
            new ProyectoDelDocente(
                    PROYECTO,
                    "Eficiencia energética",
                    "INVESTIGACION",
                    new BigDecimal("10"),
                    UNIDAD);
    private static final ProyectoDelDocente DE_OTRA_UNIDAD =
            new ProyectoDelDocente(
                    "VIN-2026-01", "Mantenimiento", "VINCULACION", new BigDecimal("8"), "G-VIN");

    private final DatosParaSugerencia datos = mock(DatosParaSugerencia.class);
    private final DatosParaActividades actividades = mock(DatosParaActividades.class);
    private final RepositorioDistributivos distributivos = mock(RepositorioDistributivos.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final EtapaDelConsolidado etapas = mock(EtapaDelConsolidado.class);
    private final List<String> pasos = new ArrayList<>();
    private final Transaccion transaccion =
            new Transaccion() {
                @Override
                public <T> T ejecutar(Supplier<T> trabajo) {
                    pasos.add("transaccion");
                    return trabajo.get();
                }
            };
    private final ConfirmarHorasDeUnidadServicio servicio =
            new ConfirmarHorasDeUnidadServicio(
                    datos,
                    actividades,
                    distributivos,
                    registro,
                    transaccion,
                    etapas,
                    Clock.fixed(AHORA, ZoneOffset.UTC));

    // --- US1: confirmar, corregir y quitar ---

    @Test
    void dadoUnParticipante_cuandoSeConfirma_entoncesCreaLaPlanificacionGuardaYRegistra() {
        conTodo(version());

        ActividadGuardada guardada = servicio.confirmar(solicitud("141-a", "4"));

        assertThat(guardada.actividad().unidad()).isEqualTo(UNIDAD);
        assertThat(guardada.actividad().carrera()).isNull();
        assertThat(guardada.actividad().proyecto()).isEqualTo(PROYECTO);
        verify(distributivos).agregarPlanificacion(VERSION, new PlanificacionDeUnidad(UNIDAD));
        ActividadNoLectiva guardadaEnLaBase = guardada();
        assertThat(guardadaEnLaBase.horas()).isEqualByComparingTo("4");
        assertThat(guardadaEnLaBase.asignadaPor()).isEqualTo(QUIEN);
        CambioDeDistributivo cambio = registrado();
        assertThat(cambio.accion()).isEqualTo(CambioDeDistributivo.Accion.ACTIVIDAD_GUARDADA);
        assertThat(cambio.detalle())
                .containsEntry("unidad", UNIDAD)
                .containsEntry("proyecto", PROYECTO)
                .containsEntry("docente", DOCENTE)
                .doesNotContainKey("carrera");
    }

    @Test
    void dadaUnaConfirmacionAnterior_cuandoSeCorrige_entoncesReemplazaYRegistraLasAnteriores() {
        conTodo(version(new PlanificacionDeUnidad(UNIDAD), confirmada("3")));

        servicio.confirmar(solicitud("141-a", "5"));

        verify(distributivos, never()).agregarPlanificacion(any(), any());
        assertThat(registrado().detalle()).containsEntry("horasAnteriores", "3");
    }

    @Test
    void dadaLaMismaConfirmacion_cuandoSeGuardaOtraVez_entoncesNoGuardaNiRegistra() {
        conTodo(version(new PlanificacionDeUnidad(UNIDAD), confirmada("4")));

        servicio.confirmar(solicitud("141-a", "4.00"));

        verify(distributivos, never()).guardarActividad(any(), any());
        verifyNoInteractions(registro);
    }

    @Test
    void dadaUnaConfirmacion_cuandoSeQuita_entoncesLaBorraYRegistra() {
        conTodo(version(new PlanificacionDeUnidad(UNIDAD), confirmada("4")));
        when(distributivos.quitarActividadDeUnidad(VERSION, UNIDAD, DOCENTE, "141-a", PROYECTO))
                .thenReturn(true);

        servicio.quitar(quitada());

        CambioDeDistributivo cambio = registrado();
        assertThat(cambio.accion()).isEqualTo(CambioDeDistributivo.Accion.ACTIVIDAD_QUITADA);
        assertThat(cambio.detalle()).containsEntry("unidad", UNIDAD);
    }

    @Test
    void dadaUnaConfirmacionQueNoExiste_cuandoSeQuita_entoncesActividadNoEncontrada() {
        conTodo(version());

        assertThatThrownBy(() -> servicio.quitar(quitada()))
                .isInstanceOf(ActividadNoEncontrada.class);
    }

    @Test
    void dadaUnaActividadQueNoEsDelTipoDelProyecto_cuandoSeConfirma_entoncesProyectoNoValido() {
        conTodo(version());

        assertThatThrownBy(() -> servicio.confirmar(solicitud("142-a", "4")))
                .isInstanceOf(ProyectoNoValido.class);
        assertThatThrownBy(() -> servicio.confirmar(solicitud("140-b", "4")))
                .isInstanceOf(ProyectoNoValido.class);
        assertNoGuardoNada();
    }

    @Test
    void dadoUnProyectoDeOtraUnidadOEnElQueNoParticipa_cuandoSeConfirma_entoncesProyectoNoValido() {
        conTodo(version());

        assertThatThrownBy(
                        () ->
                                servicio.confirmar(
                                        new SolicitudDeConfirmacion(
                                                PERIODO,
                                                UNIDAD,
                                                DOCENTE,
                                                "142-a",
                                                new BigDecimal("4"),
                                                "VIN-2026-01",
                                                Optional.of(UNIDAD),
                                                QUIEN)))
                .isInstanceOf(ProyectoNoValido.class);
        assertThatThrownBy(
                        () ->
                                servicio.confirmar(
                                        new SolicitudDeConfirmacion(
                                                PERIODO,
                                                UNIDAD,
                                                DOCENTE,
                                                "141-a",
                                                new BigDecimal("4"),
                                                "INV-NINGUNO",
                                                Optional.of(UNIDAD),
                                                QUIEN)))
                .isInstanceOf(ProyectoNoValido.class);
        assertNoGuardoNada();
    }

    @Test
    void dadaOtraUnidadQueLaPropia_cuandoSeConfirma_entoncesOtraUnidadSinConsultarNada() {
        assertThatThrownBy(
                        () ->
                                servicio.confirmar(
                                        new SolicitudDeConfirmacion(
                                                PERIODO,
                                                UNIDAD,
                                                DOCENTE,
                                                "141-a",
                                                new BigDecimal("4"),
                                                PROYECTO,
                                                Optional.of("G-VIN"),
                                                QUIEN)))
                .isInstanceOf(OtraUnidad.class);
        verifyNoInteractions(datos, actividades, distributivos, registro);
    }

    @Test
    void dadoUnPeriodoCerradoOSinDistributivo_cuandoSeConfirma_entoncesNoGuarda() {
        conTodo(version());
        when(datos.periodoListo(PERIODO))
                .thenReturn(Optional.of(new PeriodoListo(true, true, true)));
        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "4")))
                .isInstanceOf(PeriodoCerrado.class);

        when(datos.periodoListo(PERIODO)).thenReturn(Optional.of(ABIERTO));
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "4")))
                .isInstanceOf(SinDistributivo.class);
        assertNoGuardoNada();
    }

    @Test
    void dadaUnaVersionCongelada_cuandoSeConfirma_entoncesVersionCongelada() {
        conTodo(
                new VersionDistributivo(
                        VERSION,
                        1,
                        EstadoDeVersion.CONGELADA,
                        List.of(ParcialCarrera.nuevo("TDS")),
                        List.of()));

        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "4")))
                .isInstanceOf(VersionCongelada.class);
    }

    @Test
    void dadoElDocente_cuandoSeConfirma_entoncesSeConsultaAntesDeLaTransaccion() {
        conTodo(version());
        when(actividades.proyectosYCargos(DOCENTE, PERIODO))
                .thenAnswer(
                        consulta -> {
                            pasos.add("docentes");
                            return Optional.of(
                                    new ProyectosYCargosDelDocente(
                                            List.of(DE_LA_UNIDAD, DE_OTRA_UNIDAD), List.of()));
                        });

        servicio.confirmar(solicitud("141-a", "4"));

        assertThat(pasos).containsExactly("docentes", "transaccion");
    }

    @Test
    void dadoQueDocentesNoResponde_cuandoSeConfirma_entoncesNoGuardaNiRegistra() {
        conTodo(version());
        when(actividades.proyectosYCargos(DOCENTE, PERIODO)).thenThrow(new ProcesoConError("503"));

        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "4")))
                .isInstanceOf(ProcesoConError.class);
        assertNoGuardoNada();
    }

    // --- US2: el tope común ---

    @Test
    void dadasMasHorasQueLasAprobadas_cuandoSeConfirma_entoncesRechazaConLasAprobadas() {
        conTodo(version());

        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "12")))
                .isInstanceOfSatisfying(
                        HorasDelProyectoExcedidas.class,
                        error -> {
                            assertThat(error.aprobadas()).isEqualByComparingTo("10");
                            assertThat(error.asignadas()).isEqualByComparingTo("0");
                        });
        assertNoGuardoNada();
    }

    @Test
    void dadasHorasDeUnaCarreraContraElProyecto_cuandoSeConfirma_entoncesCuentanEnElTope() {
        conTodo(version(deCarrera("4")));

        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "8")))
                .isInstanceOfSatisfying(
                        HorasDelProyectoExcedidas.class,
                        error -> assertThat(error.asignadas()).isEqualByComparingTo("4"));
        servicio.confirmar(solicitud("141-a", "6"));
        assertThat(guardada().horas()).isEqualByComparingTo("6");
    }

    // --- US3: las reglas duras ---

    @Test
    void dadoUnDocenteConSuDedicacionLlena_cuandoSeConfirma_entoncesHorasExcedidas() {
        conTodo(version(otraActividad("38")));

        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "4")))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    // --- US4: solo en la etapa de unidades ---

    @Test
    void dadoElDistributivoFueraDeLaEtapaDeUnidades_cuandoSeConfirma_entoncesRechazaConLaEtapa() {
        conTodo(version());
        when(etapas.etapa(PERIODO, CREADO)).thenReturn("EN_CONSOLIDACION");

        assertThatThrownBy(() -> servicio.confirmar(solicitud("141-a", "4")))
                .isInstanceOfSatisfying(
                        FueraDeLaEtapaDeUnidades.class,
                        error -> assertThat(error.etapa()).isEqualTo("EN_CONSOLIDACION"));
        assertNoGuardoNada();
    }

    @Test
    void dadoElDistributivoFueraDeLaEtapaDeUnidades_cuandoSeQuita_entoncesNoQuita() {
        conTodo(version(new PlanificacionDeUnidad(UNIDAD), confirmada("4")));
        when(etapas.etapa(PERIODO, CREADO)).thenReturn("BORRADOR_CARRERA");

        assertThatThrownBy(() -> servicio.quitar(quitada()))
                .isInstanceOf(FueraDeLaEtapaDeUnidades.class);
        verify(distributivos, never())
                .quitarActividadDeUnidad(any(), anyString(), anyString(), anyString(), anyString());
    }

    // --- Ayudas ---

    private void conTodo(VersionDistributivo version) {
        when(datos.periodoListo(PERIODO)).thenReturn(Optional.of(ABIERTO));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of()));
        when(datos.docentesActivos()).thenReturn(List.of(docente()));
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.of(version));
        when(distributivos.bloquearVigente(PERIODO)).thenReturn(Optional.of(version));
        when(distributivos.creadoEn(PERIODO)).thenReturn(Optional.of(CREADO));
        when(etapas.etapa(PERIODO, CREADO)).thenReturn("BORRADOR_UNIDADES");
        when(actividades.reglas(PERIODO))
                .thenReturn(
                        Optional.of(
                                new ReglasDelPeriodo(
                                        new BigDecimal("40"),
                                        new BigDecimal("16"),
                                        Severidad.BLANDA)));
        when(actividades.catalogo(PERIODO))
                .thenReturn(Optional.of(List.of(INVESTIGAR, VINCULAR, PLANIFICAR)));
        when(actividades.proyectosYCargos(DOCENTE, PERIODO))
                .thenReturn(
                        Optional.of(
                                new ProyectosYCargosDelDocente(
                                        List.of(DE_LA_UNIDAD, DE_OTRA_UNIDAD), List.of())));
    }

    private static VersionDistributivo version(Object... cosas) {
        List<ActividadNoLectiva> deLaVersion = new ArrayList<>();
        List<PlanificacionDeUnidad> planificaciones = new ArrayList<>();
        for (Object una : cosas) {
            if (una instanceof ActividadNoLectiva actividad) {
                deLaVersion.add(actividad);
            } else {
                planificaciones.add((PlanificacionDeUnidad) una);
            }
        }
        return new VersionDistributivo(
                VERSION,
                1,
                EstadoDeVersion.EDITABLE,
                List.of(ParcialCarrera.nuevo("TDS")),
                List.of(),
                deLaVersion,
                planificaciones);
    }

    private static ActividadNoLectiva confirmada(String horas) {
        return ActividadNoLectiva.deUnidad(
                UNIDAD,
                DOCENTE,
                "DOCENTE FICTICIO",
                "141-a",
                "Investigar",
                Componente.INVESTIGACION,
                PROYECTO,
                "Eficiencia energética",
                new BigDecimal(horas),
                AHORA,
                QUIEN);
    }

    private static ActividadNoLectiva deCarrera(String horas) {
        return new ActividadNoLectiva(
                "TDS",
                DOCENTE,
                "DOCENTE FICTICIO",
                "141-b",
                "Investigar en la carrera",
                Componente.INVESTIGACION,
                PROYECTO,
                "Eficiencia energética",
                new BigDecimal(horas),
                AHORA,
                "coordinacion.demo");
    }

    private static ActividadNoLectiva otraActividad(String horas) {
        return new ActividadNoLectiva(
                "TDS",
                DOCENTE,
                "DOCENTE FICTICIO",
                "140-g",
                "Otra",
                Componente.OTRAS_DOCENCIA,
                null,
                null,
                new BigDecimal(horas),
                AHORA,
                "coordinacion.demo");
    }

    private static SolicitudDeConfirmacion solicitud(String actividad, String horas) {
        return new SolicitudDeConfirmacion(
                PERIODO,
                UNIDAD,
                DOCENTE,
                actividad,
                new BigDecimal(horas),
                PROYECTO,
                Optional.of(UNIDAD),
                QUIEN);
    }

    private static ConfirmacionQuitada quitada() {
        return new ConfirmacionQuitada(
                PERIODO, UNIDAD, DOCENTE, "141-a", PROYECTO, Optional.of(UNIDAD), QUIEN);
    }

    private static DocenteActivo docente() {
        return new DocenteActivo(
                TipoDeIdentificacion.CEDULA,
                DOCENTE,
                "DOCENTE FICTICIO",
                Dedicacion.TC,
                40,
                "C1",
                new FormacionDelDocente(
                        new TituloDeTercerNivel("Título", "06", "061"),
                        List.of(),
                        List.of(),
                        List.of()));
    }

    private ActividadNoLectiva guardada() {
        ArgumentCaptor<ActividadNoLectiva> captor =
                ArgumentCaptor.forClass(ActividadNoLectiva.class);
        verify(distributivos, org.mockito.Mockito.atLeastOnce())
                .guardarActividad(eq(VERSION), captor.capture());
        return captor.getValue();
    }

    private CambioDeDistributivo registrado() {
        ArgumentCaptor<CambioDeDistributivo> captor =
                ArgumentCaptor.forClass(CambioDeDistributivo.class);
        verify(registro).registrar(captor.capture());
        return captor.getValue();
    }

    private void assertNoGuardoNada() {
        verify(distributivos, never()).guardarActividad(any(), any());
        verify(distributivos, never()).agregarPlanificacion(any(), any());
        verify(registro, never()).registrar(any());
    }
}
