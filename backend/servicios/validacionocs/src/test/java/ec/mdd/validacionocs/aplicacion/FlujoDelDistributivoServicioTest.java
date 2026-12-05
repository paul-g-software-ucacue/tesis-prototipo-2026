package ec.mdd.validacionocs.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.mdd.validacionocs.adaptadores.salida.LectorYaml;
import ec.mdd.validacionocs.adaptadores.salida.PlantillaSinUnidades;
import ec.mdd.validacionocs.dominio.AccionDelProceso;
import ec.mdd.validacionocs.dominio.CargaGuardada;
import ec.mdd.validacionocs.dominio.CondicionesDeRevision;
import ec.mdd.validacionocs.dominio.DevolucionDeParcial;
import ec.mdd.validacionocs.dominio.EstadoDeEnvio;
import ec.mdd.validacionocs.dominio.EstadoDelPeriodo;
import ec.mdd.validacionocs.dominio.EtapaConOperacionPropia;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteAprobacion;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteDevolucion;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteRevision;
import ec.mdd.validacionocs.dominio.ParcialNoEncontrado;
import ec.mdd.validacionocs.dominio.ParcialYaEnviado;
import ec.mdd.validacionocs.dominio.ParcialesPendientes;
import ec.mdd.validacionocs.dominio.ProcesoAprobacion;
import ec.mdd.validacionocs.dominio.RolDeOtraEtapa;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.dominio.TipoDeTransicion;
import ec.mdd.validacionocs.dominio.Transicion;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo;
import ec.mdd.validacionocs.puertos.entrada.PeriodoCerrado;
import ec.mdd.validacionocs.puertos.entrada.SinDistributivo;
import ec.mdd.validacionocs.puertos.salida.AvisoDeFirma;
import ec.mdd.validacionocs.puertos.salida.AvisoDeParcialEnviado;
import ec.mdd.validacionocs.puertos.salida.CambioDeFlujo;
import ec.mdd.validacionocs.puertos.salida.DatosDelPeriodo;
import ec.mdd.validacionocs.puertos.salida.Distributivo;
import ec.mdd.validacionocs.puertos.salida.Distributivo.DistributivoActual;
import ec.mdd.validacionocs.puertos.salida.Distributivo.ParcialEnviadoEnGeneracion;
import ec.mdd.validacionocs.puertos.salida.Distributivo.VersionCongeladaEnAprobacion;
import ec.mdd.validacionocs.puertos.salida.NotificacionDeTransiciones;
import ec.mdd.validacionocs.puertos.salida.RegistroDeCambios;
import ec.mdd.validacionocs.puertos.salida.RepositorioConfiguracion;
import ec.mdd.validacionocs.puertos.salida.RepositorioProceso;
import ec.mdd.validacionocs.puertos.salida.Transaccion;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * El flujo del distributivo (F12-H02, US1 a US3): consultar, enviar el parcial y el avance
 * genérico, con Generación y la bitácora reemplazadas, y los procesos en memoria.
 */
class FlujoDelDistributivoServicioTest {

    private static final String PERIODO = "2026-I";
    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");
    private static final Instant AHORA = Instant.parse("2026-11-07T15:00:00Z");
    private static final String HASH_DS = "a".repeat(64);
    private static final String HASH_TDS = "c".repeat(64);
    private static final String HASH_TODO = "b".repeat(64);
    private static final Solicitante COORDINADOR_DS =
            new Solicitante("coordinacion.demo", Set.of("COORDINADOR_CARRERA"), Optional.of("DS"));
    private static final Solicitante COORDINADOR_TDS =
            new Solicitante("otra.coordinacion", Set.of("COORDINADOR_CARRERA"), Optional.of("TDS"));
    private static final Solicitante VICERRECTOR =
            new Solicitante("vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty());

    private final Distributivo distributivo = mock(Distributivo.class);
    private final RepositorioConfiguracion configuraciones = mock(RepositorioConfiguracion.class);
    private final DatosDelPeriodo datos = mock(DatosDelPeriodo.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final ProcesosEnMemoria procesos = new ProcesosEnMemoria();
    private final List<String> eventos = new ArrayList<>();
    private final Transaccion transaccion =
            new Transaccion() {
                @Override
                public <T> T ejecutar(Supplier<T> trabajo) {
                    eventos.add("transaccion");
                    return trabajo.get();
                }
            };
    private final AvisoDeFirma aviso = mock(AvisoDeFirma.class);
    private final List<AvisoDeParcialEnviado.ParcialEnviado> envios = new ArrayList<>();
    private final AvisoDeParcialEnviado avisoDeEnvio = envios::add;
    private final List<List<Transicion>> notificadas = new ArrayList<>();
    private final NotificacionDeTransiciones notificacion =
            (proceso, nuevas) -> notificadas.add(List.copyOf(nuevas));
    private final FlujoDelDistributivoServicio servicio =
            new FlujoDelDistributivoServicio(
                    distributivo,
                    procesos,
                    new EtapasAlCrearse(
                            configuraciones, new LectorYaml(), new PlantillaSinUnidades()),
                    datos,
                    registro,
                    transaccion,
                    Clock.fixed(AHORA, ZoneOffset.UTC),
                    aviso,
                    notificacion,
                    avisoDeEnvio);

    private final Map<String, Boolean> enviadosEnGeneracion = new LinkedHashMap<>();

    @BeforeEach
    void conDosCarreras() {
        enviadosEnGeneracion.put("DS", false);
        enviadosEnGeneracion.put("TDS", false);
        when(distributivo.actual(PERIODO))
                .thenAnswer(
                        uso ->
                                Optional.of(
                                        new DistributivoActual(1, CREADO, enviadosEnGeneracion)));
        when(distributivo.marcarEnviado(PERIODO, "DS"))
                .thenAnswer(
                        uso -> {
                            eventos.add("marcar DS");
                            enviadosEnGeneracion.put("DS", true);
                            return new ParcialEnviadoEnGeneracion(1, HASH_DS);
                        });
        when(distributivo.marcarEnviado(PERIODO, "TDS"))
                .thenAnswer(
                        uso -> {
                            enviadosEnGeneracion.put("TDS", true);
                            return new ParcialEnviadoEnGeneracion(1, HASH_TDS);
                        });
        when(distributivo.hash(PERIODO)).thenReturn(HASH_TODO);
        when(datos.estado(PERIODO)).thenReturn(Optional.of(new EstadoDelPeriodo("PLANIFICACION")));
        when(configuraciones.vigenteEn(PERIODO, CREADO)).thenReturn(Optional.empty());
    }

    @Test
    void dadoUnDistributivoSinProceso_cuandoSeConsulta_entoncesLoCreaEnBorradorCarrera() {
        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, COORDINADOR_DS);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.BORRADOR_CARRERA);
        assertThat(flujo.nombreDeEtapa()).isEqualTo("Propuesta de carrera");
        assertThat(flujo.version()).isEqualTo(1);
        assertThat(flujo.parciales())
                .extracting(
                        FlujoDelDistributivo.Parcial::carrera,
                        FlujoDelDistributivo.Parcial::enviado)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("DS", false),
                        org.assertj.core.groups.Tuple.tuple("TDS", false));
        assertThat(flujo.acciones()).containsExactly(AccionDelProceso.ENVIAR_PARCIAL);
        assertThat(servicio.flujo(PERIODO, VICERRECTOR).acciones()).isEmpty();
    }

    @Test
    void dadaUnaCargaAnteriorALaCreacion_cuandoSeCreaElProceso_entoncesUsaEsaConfiguracion() {
        // FR-003: la que regía cuando se creó el distributivo, no la de ahora.
        String conUnidades =
                new PlantillaSinUnidades()
                        .texto()
                        .replaceFirst("(BORRADOR_UNIDADES:\\s*\\n\\s*activa:) false", "$1 true");
        when(configuraciones.vigenteEn(PERIODO, CREADO))
                .thenReturn(Optional.of(new CargaGuardada(1, conUnidades, "admin.demo", CREADO)));

        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThat(servicio.flujo(PERIODO, VICERRECTOR).etapa())
                .isEqualTo(TipoDeEtapa.BORRADOR_UNIDADES);
    }

    @Test
    void
            dadoElParcialDeMiCarrera_cuandoLoEnvio_entoncesGeneracionPrimeroYDespuesLaTransicionYLaBitacora() {
        FlujoDelDistributivo flujo = servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        assertThat(eventos).containsSubsequence("marcar DS", "transaccion");
        assertThat(flujo.parciales().getFirst().enviado()).isTrue();
        assertThat(flujo.parciales().getFirst().enviadoPor()).contains("coordinacion.demo");
        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.BORRADOR_CARRERA);
        CambioDeFlujo cambio = registrado().getFirst();
        assertThat(cambio.accion()).isEqualTo(CambioDeFlujo.Accion.PARCIAL_ENVIADO);
        assertThat(cambio.usuario()).isEqualTo("coordinacion.demo");
        assertThat(cambio.momento()).isEqualTo(AHORA);
        assertThat(cambio.detalle())
                .containsEntry("periodo", PERIODO)
                .containsEntry("carrera", "DS")
                .containsEntry("version", 1)
                .containsEntry("hash", HASH_DS);
        assertThat(cambio.anterior())
                .isEqualTo(Map.of("estado", "BORRADOR_CARRERA", "parcial", "PENDIENTE"));
        assertThat(cambio.nuevo())
                .isEqualTo(Map.of("estado", "BORRADOR_CARRERA", "parcial", "ENVIADO"));
    }

    @Test
    void dadoElUltimoParcial_cuandoSeEnvia_entoncesPasaDeEtapaYRegistraLasDosTransiciones() {
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        FlujoDelDistributivo flujo = servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        List<CambioDeFlujo> cambios = registrado();
        assertThat(cambios)
                .extracting(CambioDeFlujo::accion)
                .containsExactly(
                        CambioDeFlujo.Accion.PARCIAL_ENVIADO,
                        CambioDeFlujo.Accion.PARCIAL_ENVIADO,
                        CambioDeFlujo.Accion.ETAPA_AVANZADA);
        CambioDeFlujo paso = cambios.get(2);
        assertThat(paso.usuario()).isEqualTo("otra.coordinacion");
        assertThat(paso.detalle()).containsEntry("hash", HASH_TODO).doesNotContainKey("carrera");
        assertThat(paso.anterior()).isEqualTo(Map.of("estado", "BORRADOR_CARRERA"));
        assertThat(paso.nuevo()).isEqualTo(Map.of("estado", "EN_CONSOLIDACION"));
    }

    @Test
    void dadaLaPlantillaPorDefecto_cuandoSeEnviaElUltimoParcial_entoncesPasaALaEtapaDeUnidades() {
        // F08-H02, D-125: BORRADOR_UNIDADES viene activa; el aviso va al Gestor, a «Proyectos».
        conLaPlantillaReal();
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        FlujoDelDistributivo flujo = servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.BORRADOR_UNIDADES);
        Transicion paso = notificadas.getLast().getLast();
        assertThat(paso.tipo()).isEqualTo(TipoDeTransicion.PASO_DE_ETAPA);
        assertThat(paso.hacia()).isEqualTo(TipoDeEtapa.BORRADOR_UNIDADES);
        assertThat(registrado().getLast().nuevo()).isEqualTo(Map.of("estado", "BORRADOR_UNIDADES"));
    }

    @Test
    void dadaLaPlantillaPorDefecto_cuandoElGestorAvanza_entoncesPasaAConsolidacion() {
        conLaPlantillaReal();
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThatThrownBy(
                        () ->
                                servicio.avanzar(
                                        PERIODO,
                                        new Solicitante(
                                                "coordinacion.demo",
                                                Set.of("COORDINADOR_CARRERA"),
                                                Optional.of("DS"))))
                .isInstanceOf(RolDeOtraEtapa.class);
        FlujoDelDistributivo flujo =
                servicio.avanzar(
                        PERIODO,
                        new Solicitante("gestion.demo", Set.of("GESTOR_UNIDAD"), Optional.empty()));

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
    }

    private void conLaPlantillaReal() {
        when(configuraciones.vigenteEn(PERIODO, CREADO))
                .thenReturn(
                        Optional.of(
                                new CargaGuardada(
                                        1,
                                        new ec.mdd.validacionocs.adaptadores.salida
                                                        .PlantillaEnRecursos()
                                                .texto(),
                                        "admin.demo",
                                        CREADO)));
    }

    @Test
    void dadoUnEnvioRechazado_cuandoSeIntenta_entoncesNoTocaGeneracionNiRegistra() {
        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", VICERRECTOR))
                .isInstanceOf(RolDeOtraEtapa.class);
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", COORDINADOR_DS))
                .isInstanceOf(ParcialYaEnviado.class);

        verify(distributivo, org.mockito.Mockito.times(1)).marcarEnviado(anyString(), anyString());
        assertThat(registrado()).hasSize(1);
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeEnvia_entoncesPeriodoCerradoSinLlamarAGeneracion() {
        when(datos.estado(PERIODO)).thenReturn(Optional.of(new EstadoDelPeriodo("CERRADO")));

        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", COORDINADOR_DS))
                .isInstanceOf(PeriodoCerrado.class);
        verify(distributivo, never()).marcarEnviado(anyString(), anyString());
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeConsulta_entoncesSinDistributivo() {
        when(distributivo.actual(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.flujo(PERIODO, COORDINADOR_DS))
                .isInstanceOf(SinDistributivo.class);
    }

    @Test
    void dadaLaTransicionQueFalloAlRegistrarse_cuandoSeReenvia_entoncesSeCompletaConElMismoHash() {
        // research §2: Generación ya lo marcó; Validación OCS no llegó a registrarlo.
        doThrow(new IllegalStateException("se cayó la base")).when(registro).registrar(any());
        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", COORDINADOR_DS))
                .isInstanceOf(IllegalStateException.class);
        procesos.revertir();
        FlujoDelDistributivo intermedio = servicio.flujo(PERIODO, COORDINADOR_DS);
        assertThat(intermedio.parciales().getFirst().enviado()).isFalse();
        assertThat(intermedio.parciales().getFirst().pendienteDeConfirmar()).isTrue();
        assertThat(intermedio.acciones()).containsExactly(AccionDelProceso.ENVIAR_PARCIAL);
        org.mockito.Mockito.reset(registro);

        FlujoDelDistributivo flujo = servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        assertThat(flujo.parciales().getFirst().enviado()).isTrue();
        assertThat(flujo.parciales().getFirst().pendienteDeConfirmar()).isFalse();
        assertThat(registrado().getFirst().detalle()).containsEntry("hash", HASH_DS);
    }

    // F09-H01, D-126: cada envío pide su PDF a Firma con el id de su transición.

    @Test
    void dadoUnEnvio_cuandoSeRegistra_entoncesAvisaElParcialEnviadoConElIdDeSuTransicion() {
        FlujoDelDistributivo flujo = servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        UUID id = procesos.ultimosEnvios(PERIODO).get("DS").id();
        assertThat(envios)
                .containsExactly(
                        new AvisoDeParcialEnviado.ParcialEnviado(
                                id, PERIODO, "DS", 1, HASH_DS, "coordinacion.demo", AHORA));
        assertThat(flujo.parciales().getFirst().ultimoEnvio())
                .contains(new FlujoDelDistributivo.UltimoEnvio(id, true));
        assertThat(flujo.parciales().getLast().ultimoEnvio()).isEmpty();
    }

    @Test
    void dadoElUltimoParcial_cuandoSeEnvia_entoncesAvisaSuEnvioYLaEntradaEnFirma() {
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThat(envios)
                .extracting(AvisoDeParcialEnviado.ParcialEnviado::carrera)
                .containsExactly("DS", "TDS");
        assertThat(envios.getLast().envio())
                .isEqualTo(procesos.ultimosEnvios(PERIODO).get("TDS").id());
        assertThat(envios.get(0).envio()).isNotEqualTo(envios.get(1).envio());
    }

    @Test
    void dadoUnEnvioPendienteDeConfirmar_cuandoSeCompleta_entoncesAvisaConElIdRegistrado() {
        doThrow(new IllegalStateException("se cayó la base")).when(registro).registrar(any());
        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", COORDINADOR_DS))
                .isInstanceOf(IllegalStateException.class);
        procesos.revertir();
        // La transacción no confirmó: su aviso tampoco sale (ADR-018).
        envios.clear();
        org.mockito.Mockito.reset(registro);

        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);

        assertThat(envios).hasSize(1);
        assertThat(envios.getFirst().envio())
                .isEqualTo(procesos.ultimosEnvios(PERIODO).get("DS").id());
        assertThat(envios.getFirst().hash()).isEqualTo(HASH_DS);
    }

    @Test
    void dadoUnEnvioRepetido_cuandoSeRechaza_entoncesNoAvisaNada() {
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        envios.clear();

        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", COORDINADOR_DS))
                .isInstanceOf(ParcialYaEnviado.class);

        assertThat(envios).isEmpty();
    }

    @Test
    void dadoUnAvanceSinEnvios_cuandoSeRegistra_entoncesNoAvisaNingunEnvio() {
        conLaPlantillaReal();
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);
        envios.clear();

        servicio.avanzar(
                PERIODO,
                new Solicitante("gestion.demo", Set.of("GESTOR_UNIDAD"), Optional.empty()));

        assertThat(envios).isEmpty();
    }

    @Test
    void dadoElProcesoDeUnDistributivoAnterior_cuandoSeConsulta_entoncesSeRecrea() {
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        Instant otro = CREADO.plusSeconds(86_400);
        when(distributivo.actual(PERIODO))
                .thenReturn(
                        Optional.of(
                                new DistributivoActual(
                                        1, otro, Map.of("DS", false, "TDS", false))));
        when(configuraciones.vigenteEn(PERIODO, otro)).thenReturn(Optional.empty());

        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, COORDINADOR_DS);

        assertThat(flujo.parciales()).allMatch(una -> !una.enviado());
        assertThat(flujo.transiciones()).isEmpty();
    }

    @Test
    void dadoBorradorCarrera_cuandoSeUsaElAvanceGenerico_entoncesEtapaConOperacionPropia() {
        assertThatThrownBy(() -> servicio.avanzar(PERIODO, COORDINADOR_DS))
                .isInstanceOf(EtapaConOperacionPropia.class);
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoBorradorUnidades_cuandoElGestorAvanza_entoncesPasaYLoRegistra() {
        String conUnidades =
                new PlantillaSinUnidades()
                        .texto()
                        .replaceFirst("(BORRADOR_UNIDADES:\\s*\\n\\s*activa:) false", "$1 true");
        when(configuraciones.vigenteEn(PERIODO, CREADO))
                .thenReturn(Optional.of(new CargaGuardada(1, conUnidades, "admin.demo", CREADO)));
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);
        Solicitante gestor =
                new Solicitante("gestion.demo", Set.of("GESTOR_UNIDAD"), Optional.empty());

        FlujoDelDistributivo flujo = servicio.avanzar(PERIODO, gestor);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        CambioDeFlujo paso = registrado().getLast();
        assertThat(paso.accion()).isEqualTo(CambioDeFlujo.Accion.ETAPA_AVANZADA);
        assertThat(paso.usuario()).isEqualTo("gestion.demo");
        assertThat(paso.anterior()).isEqualTo(Map.of("estado", "BORRADOR_UNIDADES"));
    }

    // Enviar a revisión (F10-H03, research §2, contracts/bitacora.md).

    private static final Solicitante RESPONSABLE =
            new Solicitante(
                    "consolidacion.demo", Set.of("RESPONSABLE_CONSOLIDACION"), Optional.empty());
    private static final String HUELLA = "d".repeat(64);
    private static final CondicionesDeRevision LISTO =
            new CondicionesDeRevision(true, false, Optional.of(HUELLA), 0, 0);

    private void enConsolidacion() {
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);
        org.mockito.Mockito.clearInvocations(registro);
        eventos.clear();
    }

    private void conCondiciones(CondicionesDeRevision condiciones) {
        when(distributivo.condicionesDeRevision(PERIODO))
                .thenAnswer(
                        uso -> {
                            eventos.add("condiciones");
                            return condiciones;
                        });
    }

    @Test
    void dadoUnConsolidadoListo_cuandoSeEnviaARevision_entoncesPasaYRegistraUnaEntrada() {
        enConsolidacion();
        conCondiciones(LISTO);

        FlujoDelDistributivo flujo = servicio.enviarARevision(PERIODO, RESPONSABLE);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        // Las condiciones, fuera de una transacción; el registro, en la suya (research §2).
        assertThat(eventos.subList(eventos.size() - 2, eventos.size()))
                .containsExactly("condiciones", "transaccion");
        assertThat(registrado()).hasSize(1);
        CambioDeFlujo envio = registrado().getFirst();
        assertThat(envio.accion()).isEqualTo(CambioDeFlujo.Accion.CONSOLIDADO_ENVIADO_A_REVISION);
        assertThat(envio.usuario()).isEqualTo("consolidacion.demo");
        assertThat(envio.momento()).isEqualTo(AHORA);
        assertThat(envio.detalle())
                .isEqualTo(
                        Map.of(
                                "periodo", PERIODO, "version", 1, "hash", HASH_TODO, "informe",
                                HUELLA));
        assertThat(envio.anterior()).isEqualTo(Map.of("estado", "EN_CONSOLIDACION"));
        assertThat(envio.nuevo()).isEqualTo(Map.of("estado", "EN_REVISION_VRA"));
    }

    @Test
    void dadoElDistributivoEnBorradorCarrera_cuandoSeEnviaARevision_entoncesNoPideCondiciones() {
        assertThatThrownBy(() -> servicio.enviarARevision(PERIODO, RESPONSABLE))
                .isInstanceOf(EtapaNoAdmiteRevision.class);
        verify(distributivo, never()).condicionesDeRevision(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeEnviaARevision_entoncesPeriodoCerradoSinPedirCondiciones() {
        enConsolidacion();
        when(datos.estado(PERIODO)).thenReturn(Optional.of(new EstadoDelPeriodo("CERRADO")));

        assertThatThrownBy(() -> servicio.enviarARevision(PERIODO, RESPONSABLE))
                .isInstanceOf(PeriodoCerrado.class);
        verify(distributivo, never()).condicionesDeRevision(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoQueDatosNoResponde_cuandoSeEnviaARevision_entoncesPropagaSinTransicionNiEntrada() {
        enConsolidacion();
        IllegalStateException sinRespuesta = new IllegalStateException("Datos no responde");
        when(distributivo.condicionesDeRevision(PERIODO)).thenThrow(sinRespuesta);

        assertThatThrownBy(() -> servicio.enviarARevision(PERIODO, RESPONSABLE))
                .isSameAs(sinRespuesta);
        assertThat(registrado()).isEmpty();
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
    }

    @Test
    void dadaUnaConsulta_cuandoDespuesSeEnviaARevision_entoncesPideLasCondicionesAlEnviar() {
        enConsolidacion();
        conCondiciones(LISTO);
        servicio.flujo(PERIODO, RESPONSABLE);
        verify(distributivo, never()).condicionesDeRevision(anyString());

        servicio.enviarARevision(PERIODO, RESPONSABLE);

        verify(distributivo, org.mockito.Mockito.times(1)).condicionesDeRevision(PERIODO);
    }

    // Devolver (F12-H05, research §2, contracts/bitacora.md).

    private static final List<DevolucionDeParcial> DEVOLVER_DS_Y_TDS =
            List.of(
                    DevolucionDeParcial.de("DS", "Faltan docentes en primer nivel."),
                    DevolucionDeParcial.de("TDS", "Un docente sin clase en segundo nivel."));

    private void marcarDevueltosEnGeneracion() {
        when(distributivo.marcarDevueltos(anyString(), anyList()))
                .thenAnswer(
                        uso -> {
                            eventos.add("marcar devueltos");
                            List<String> carreras = uso.getArgument(1);
                            carreras.forEach(carrera -> enviadosEnGeneracion.put(carrera, false));
                            return 1;
                        });
    }

    @Test
    void dadoElDistributivoEnConsolidacion_cuandoDevuelvo_entoncesVuelveABorradorConUnaEntrada() {
        enConsolidacion();
        marcarDevueltosEnGeneracion();

        FlujoDelDistributivo flujo = servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS, RESPONSABLE);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.BORRADOR_CARRERA);
        // Primero Generación, después la transacción de Aprobación (research §2).
        assertThat(eventos.subList(eventos.size() - 2, eventos.size()))
                .containsExactly("marcar devueltos", "transaccion");
        verify(distributivo).marcarDevueltos(PERIODO, List.of("DS", "TDS"));
        assertThat(registrado()).hasSize(1);
        CambioDeFlujo devolucion = registrado().getFirst();
        assertThat(devolucion.accion()).isEqualTo(CambioDeFlujo.Accion.DISTRIBUTIVO_DEVUELTO);
        assertThat(devolucion.usuario()).isEqualTo("consolidacion.demo");
        assertThat(devolucion.detalle())
                .isEqualTo(
                        Map.of(
                                "periodo",
                                PERIODO,
                                "version",
                                1,
                                "hash",
                                HASH_TODO,
                                "devueltos",
                                Map.of(
                                        "DS", "Faltan docentes en primer nivel.",
                                        "TDS", "Un docente sin clase en segundo nivel.")));
        assertThat(devolucion.anterior()).isEqualTo(Map.of("estado", "EN_CONSOLIDACION"));
        assertThat(devolucion.nuevo()).isEqualTo(Map.of("estado", "BORRADOR_CARRERA"));
    }

    @Test
    void dadaUnaDevolucion_cuandoSeConsulta_entoncesCadaParcialDevueltoDiceQuienCuandoYPorQue() {
        enConsolidacion();
        marcarDevueltosEnGeneracion();
        servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS.subList(0, 1), RESPONSABLE);

        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, COORDINADOR_DS);

        FlujoDelDistributivo.Parcial ds = parcial(flujo, "DS");
        assertThat(ds.enviado()).isFalse();
        assertThat(ds.pendienteDeConfirmar()).isFalse();
        assertThat(ds.devolucion())
                .contains(
                        new FlujoDelDistributivo.Devolucion(
                                "consolidacion.demo", AHORA, "Faltan docentes en primer nivel."));
        assertThat(parcial(flujo, "TDS").devolucion()).isEmpty();
        assertThat(parcial(flujo, "TDS").enviado()).isTrue();
    }

    @Test
    void dadaUnaDevolucionQueNoCabe_cuandoSeIntenta_entoncesNoTocaGeneracionNiRegistra() {
        assertThatThrownBy(() -> servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS, RESPONSABLE))
                .isInstanceOf(EtapaNoAdmiteDevolucion.class);
        verify(distributivo, never()).marcarDevueltos(anyString(), anyList());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoDevuelvo_entoncesPeriodoCerradoSinTocarGeneracion() {
        enConsolidacion();
        when(datos.estado(PERIODO)).thenReturn(Optional.of(new EstadoDelPeriodo("CERRADO")));

        assertThatThrownBy(() -> servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS, RESPONSABLE))
                .isInstanceOf(PeriodoCerrado.class);
        verify(distributivo, never()).marcarDevueltos(anyString(), anyList());
    }

    @Test
    void dadoQueGeneracionNoEncuentraUnParcial_cuandoDevuelvo_entoncesNoRegistraNada() {
        enConsolidacion();
        when(distributivo.marcarDevueltos(anyString(), anyList()))
                .thenThrow(new ParcialNoEncontrado());

        assertThatThrownBy(() -> servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS, RESPONSABLE))
                .isInstanceOf(ParcialNoEncontrado.class);
        assertThat(registrado()).isEmpty();
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
    }

    // research §2: la devolución que Generación marcó y Aprobación no registró.
    @Test
    void
            dadoUnParcialDevueltoSoloEnGeneracion_cuandoSeEnviaARevision_entoncesParcialesPendientes() {
        enConsolidacion();
        conCondiciones(LISTO);
        enviadosEnGeneracion.put("TDS", false);

        assertThatThrownBy(() -> servicio.enviarARevision(PERIODO, RESPONSABLE))
                .isInstanceOf(ParcialesPendientes.class);
        verify(distributivo, never()).condicionesDeRevision(anyString());
        assertThat(registrado()).isEmpty();
    }

    // Aprobar el contenido y congelar la versión (F13-H01, research §1 y §3, D-100).

    private static final String HASH_CONGELADO = "e".repeat(64);

    private void enRevision() {
        enConsolidacion();
        conCondiciones(LISTO);
        servicio.enviarARevision(PERIODO, RESPONSABLE);
        org.mockito.Mockito.clearInvocations(registro);
        eventos.clear();
    }

    @Test
    void dadasInconsistenciasAbiertas_cuandoElVicerrectorAprueba_entoncesNoCongelaNiRegistra() {
        // F11-H01, D-127: los ajustes pueden dejar blandas sin justificar; MD-07 otra vez.
        enRevision();
        congelaEnGeneracion();
        conCondiciones(new CondicionesDeRevision(true, false, Optional.of(HUELLA), 0, 1));
        // Volver a configurar el doble lo invoca una vez.
        eventos.clear();

        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, VICERRECTOR))
                .isInstanceOf(ec.mdd.validacionocs.dominio.InconsistenciasAbiertas.class);

        verify(distributivo, never()).congelar(PERIODO);
        assertThat(eventos).containsExactly("transaccion", "condiciones");
        assertThat(registrado()).isEmpty();
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
    }

    private void congelaEnGeneracion() {
        when(distributivo.congelar(PERIODO))
                .thenAnswer(
                        uso -> {
                            eventos.add("congelar");
                            return new VersionCongeladaEnAprobacion(1, HASH_CONGELADO);
                        });
    }

    private void conLaConfiguracion(String... desactivadas) {
        String texto = new PlantillaSinUnidades().texto();
        for (String etapa : desactivadas) {
            texto = texto.replaceFirst("(" + etapa + ":\\s*\\n\\s*activa:) true", "$1 false");
        }
        when(configuraciones.vigenteEn(PERIODO, CREADO))
                .thenReturn(Optional.of(new CargaGuardada(1, texto, "admin.demo", CREADO)));
    }

    @Test
    void
            dadoElDistributivoEnRevision_cuandoElVicerrectorAprueba_entoncesCongelaYRegistraUnaEntrada() {
        enRevision();
        congelaEnGeneracion();

        FlujoDelDistributivo flujo = servicio.aprobarContenido(PERIODO, VICERRECTOR);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        // research §1: validar sin cambiar nada, Generación congela, y al final la transición.
        assertThat(eventos)
                .containsExactly("transaccion", "condiciones", "congelar", "transaccion");
        assertThat(registrado()).hasSize(1);
        CambioDeFlujo aprobacion = registrado().getFirst();
        assertThat(aprobacion.accion()).isEqualTo(CambioDeFlujo.Accion.CONTENIDO_APROBADO);
        assertThat(aprobacion.usuario()).isEqualTo("vicerrectorado.demo");
        assertThat(aprobacion.momento()).isEqualTo(AHORA);
        assertThat(aprobacion.detalle())
                .isEqualTo(Map.of("periodo", PERIODO, "version", 1, "hash", HASH_CONGELADO));
        assertThat(aprobacion.anterior()).isEqualTo(Map.of("estado", "EN_REVISION_VRA"));
        assertThat(aprobacion.nuevo()).isEqualTo(Map.of("estado", "CONGELADO_EN_FIRMA"));
        assertThat(flujo.congelacion())
                .contains(
                        new FlujoDelDistributivo.Congelacion(
                                1, HASH_CONGELADO, "vicerrectorado.demo", AHORA));
        assertThat(flujo.acciones()).isEmpty();
    }

    @Test
    void dadoElDistributivoEnRevision_cuandoSeConsulta_entoncesSinCongelacionYConLaAccion() {
        enRevision();

        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, VICERRECTOR);

        assertThat(flujo.congelacion()).isEmpty();
        assertThat(flujo.acciones())
                .containsExactly(
                        AccionDelProceso.APROBAR_CONTENIDO,
                        AccionDelProceso.AJUSTAR,
                        AccionDelProceso.DEVOLVER_CONSOLIDADO);
    }

    @Test
    void dadoOtroRol_cuandoAprueba_entoncesRolDeOtraEtapaSinCongelarNiRegistrar() {
        enRevision();
        congelaEnGeneracion();

        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, RESPONSABLE))
                .isInstanceOf(RolDeOtraEtapa.class);
        verify(distributivo, never()).congelar(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void
            dadoElDistributivoEnConsolidacion_cuandoAprueba_entoncesEtapaNoAdmiteAprobacionSinCongelar() {
        enConsolidacion();
        congelaEnGeneracion();

        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, VICERRECTOR))
                .isInstanceOf(EtapaNoAdmiteAprobacion.class);
        verify(distributivo, never()).congelar(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoAprueba_entoncesPeriodoCerradoSinCongelar() {
        enRevision();
        congelaEnGeneracion();
        when(datos.estado(PERIODO)).thenReturn(Optional.of(new EstadoDelPeriodo("CERRADO")));

        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, VICERRECTOR))
                .isInstanceOf(PeriodoCerrado.class);
        verify(distributivo, never()).congelar(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoAprueba_entoncesSinDistributivoSinCongelar() {
        when(distributivo.actual(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, VICERRECTOR))
                .isInstanceOf(SinDistributivo.class);
        verify(distributivo, never()).congelar(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadaUnaAprobacionQueFalloAlRegistrarse_cuandoSeApruebaOtraVez_entoncesLaCompleta() {
        enRevision();
        congelaEnGeneracion();
        doThrow(new IllegalStateException("se cayó la base")).when(registro).registrar(any());
        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, VICERRECTOR))
                .isInstanceOf(IllegalStateException.class);
        procesos.revertir();
        // La versión quedó congelada y la etapa no avanzó: se sigue ofreciendo aprobar.
        assertThat(servicio.flujo(PERIODO, VICERRECTOR).acciones())
                .containsExactly(
                        AccionDelProceso.APROBAR_CONTENIDO,
                        AccionDelProceso.AJUSTAR,
                        AccionDelProceso.DEVOLVER_CONSOLIDADO);
        org.mockito.Mockito.reset(registro);

        FlujoDelDistributivo flujo = servicio.aprobarContenido(PERIODO, VICERRECTOR);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        verify(distributivo, org.mockito.Mockito.times(2)).congelar(PERIODO);
        assertThat(registrado()).hasSize(1);
        assertThat(registrado().getFirst().detalle()).containsEntry("hash", HASH_CONGELADO);
    }

    @Test
    void dadaLaRevisionActiva_cuandoSeEnviaARevision_entoncesNoCongela() {
        enConsolidacion();
        conCondiciones(LISTO);

        servicio.enviarARevision(PERIODO, RESPONSABLE);

        verify(distributivo, never()).congelar(anyString());
    }

    @Test
    void dadaLaRevisionDesactivada_cuandoSeEnviaARevision_entoncesCongelaAntesDelPasoAFirma() {
        conLaConfiguracion("EN_REVISION_VRA");
        enConsolidacion();
        conCondiciones(LISTO);
        congelaEnGeneracion();

        FlujoDelDistributivo flujo = servicio.enviarARevision(PERIODO, RESPONSABLE);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        assertThat(eventos).containsSubsequence("condiciones", "congelar", "transaccion");
        assertThat(registrado().getFirst().detalle()).containsEntry("hash", HASH_CONGELADO);
        assertThat(flujo.congelacion())
                .contains(
                        new FlujoDelDistributivo.Congelacion(
                                1, HASH_CONGELADO, "consolidacion.demo", AHORA));
    }

    @Test
    void dadaLaRevisionDesactivadaYUnaCondicionQueFalta_cuandoSeEnviaARevision_entoncesNoCongela() {
        conLaConfiguracion("EN_REVISION_VRA");
        enConsolidacion();
        conCondiciones(new CondicionesDeRevision(true, false, Optional.empty(), 0, 0));
        congelaEnGeneracion();

        assertThatThrownBy(() -> servicio.enviarARevision(PERIODO, RESPONSABLE))
                .isInstanceOf(ec.mdd.validacionocs.dominio.SinInforme.class);
        verify(distributivo, never()).congelar(anyString());
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadasConsolidacionYRevisionDesactivadas_cuandoSeEnviaElUltimoParcial_entoncesCongela() {
        conLaConfiguracion("EN_CONSOLIDACION", "EN_REVISION_VRA");
        congelaEnGeneracion();
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        verify(distributivo, never()).congelar(anyString());

        FlujoDelDistributivo flujo = servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        verify(distributivo).congelar(PERIODO);
        assertThat(flujo.congelacion())
                .map(FlujoDelDistributivo.Congelacion::hash)
                .contains(HASH_CONGELADO);
    }

    @Test
    void dadoElAvanceGenericoHaciaLaFirma_cuandoElGestorAvanza_entoncesCongelaAntes() {
        String texto =
                new PlantillaSinUnidades()
                        .texto()
                        .replaceFirst("(BORRADOR_UNIDADES:\\s*\\n\\s*activa:) false", "$1 true")
                        .replaceFirst("(EN_CONSOLIDACION:\\s*\\n\\s*activa:) true", "$1 false")
                        .replaceFirst("(EN_REVISION_VRA:\\s*\\n\\s*activa:) true", "$1 false");
        when(configuraciones.vigenteEn(PERIODO, CREADO))
                .thenReturn(Optional.of(new CargaGuardada(1, texto, "admin.demo", CREADO)));
        congelaEnGeneracion();
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);
        verify(distributivo, never()).congelar(anyString());
        Solicitante gestor =
                new Solicitante("gestion.demo", Set.of("GESTOR_UNIDAD"), Optional.empty());

        assertThatThrownBy(() -> servicio.avanzar(PERIODO, VICERRECTOR))
                .isInstanceOf(RolDeOtraEtapa.class);
        verify(distributivo, never()).congelar(anyString());
        FlujoDelDistributivo flujo = servicio.avanzar(PERIODO, gestor);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        verify(distributivo).congelar(PERIODO);
        assertThat(registrado().getLast().detalle()).containsEntry("hash", HASH_CONGELADO);
        verify(aviso).avisar(any());
    }

    // Entrar en firma: Aprobación le entrega la cadena a Firma (F13-H02, MD-05, D-101).

    private static final List<AvisoDeFirma.Paso> CADENA_POR_DEFECTO =
            List.of(
                    new AvisoDeFirma.Paso(1, "Elaborado", "RESPONSABLE_CONSOLIDACION"),
                    new AvisoDeFirma.Paso(2, "Revisado", "VICERRECTOR"),
                    new AvisoDeFirma.Paso(3, "Aprobado", "RECTOR"));

    @Test
    void dadaLaAprobacion_cuandoEntraEnFirma_entoncesAvisaUnaVezConLaCadenaYElRolDeLaEtapa() {
        enRevision();
        congelaEnGeneracion();

        servicio.aprobarContenido(PERIODO, VICERRECTOR);

        verify(aviso)
                .avisar(
                        new AvisoDeFirma.DistributivoEnFirma(
                                PERIODO,
                                1,
                                HASH_CONGELADO,
                                CADENA_POR_DEFECTO,
                                "RESPONSABLE_CONSOLIDACION",
                                AHORA));
        org.mockito.Mockito.verifyNoMoreInteractions(aviso);
    }

    @Test
    void dadoUnRechazoOUnPasoAOtraEtapa_cuandoSeConsulta_entoncesNoAvisa() {
        enRevision();
        congelaEnGeneracion();
        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, RESPONSABLE))
                .isInstanceOf(RolDeOtraEtapa.class);

        verify(aviso, never()).avisar(any());
    }

    @Test
    void dadaLaRevisionDesactivada_cuandoSeEnviaARevision_entoncesAvisaConElHashCongelado() {
        conLaConfiguracion("EN_REVISION_VRA");
        enConsolidacion();
        conCondiciones(LISTO);
        congelaEnGeneracion();

        servicio.enviarARevision(PERIODO, RESPONSABLE);

        ArgumentCaptor<AvisoDeFirma.DistributivoEnFirma> avisado =
                ArgumentCaptor.forClass(AvisoDeFirma.DistributivoEnFirma.class);
        verify(aviso).avisar(avisado.capture());
        assertThat(avisado.getValue().hash()).isEqualTo(HASH_CONGELADO);
        assertThat(avisado.getValue().cadena()).isEqualTo(CADENA_POR_DEFECTO);
    }

    @Test
    void dadoElUltimoParcialHaciaLaFirma_cuandoSeEnvia_entoncesAvisaUnaVez() {
        conLaConfiguracion("EN_CONSOLIDACION", "EN_REVISION_VRA");
        congelaEnGeneracion();
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        verify(aviso, never()).avisar(any());

        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        verify(aviso).avisar(any());
    }

    private static FlujoDelDistributivo.Parcial parcial(
            FlujoDelDistributivo flujo, String carrera) {
        return flujo.parciales().stream()
                .filter(uno -> uno.carrera().equals(carrera))
                .findFirst()
                .orElseThrow();
    }

    // F11-H02, D-129: la devolución desde la revisión.

    private static final ec.mdd.validacionocs.dominio.Observacion OBSERVACION_DE_REVISION =
            new ec.mdd.validacionocs.dominio.Observacion("Rehaz la justificación de Software.");

    @Test
    void dadoElDistributivoEnRevision_cuandoElVicerrectorLoDevuelve_entoncesVuelveConUnaEntrada() {
        enRevision();
        notificadas.clear();

        FlujoDelDistributivo flujo =
                servicio.devolverDesdeLaRevision(PERIODO, OBSERVACION_DE_REVISION, VICERRECTOR);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(flujo.devolucionDeRevision())
                .contains(
                        new FlujoDelDistributivo.Devolucion(
                                "vicerrectorado.demo",
                                AHORA,
                                "Rehaz la justificación de Software."));
        assertThat(flujo.parciales()).allMatch(FlujoDelDistributivo.Parcial::enviado);
        // Sin órdenes a Generación: ni versión nueva ni parciales que marcar.
        verify(distributivo, never()).marcarDevueltos(anyString(), anyList());
        verify(distributivo, never()).congelar(anyString());
        assertThat(notificadas).singleElement().asList().hasSize(1);
        assertThat(registrado()).hasSize(1);
        CambioDeFlujo devolucion = registrado().getFirst();
        assertThat(devolucion.accion()).isEqualTo(CambioDeFlujo.Accion.DISTRIBUTIVO_DEVUELTO);
        assertThat(devolucion.usuario()).isEqualTo("vicerrectorado.demo");
        assertThat(devolucion.detalle())
                .isEqualTo(
                        Map.of(
                                "periodo",
                                PERIODO,
                                "version",
                                1,
                                "hash",
                                HASH_TODO,
                                "observacion",
                                "Rehaz la justificación de Software."));
        assertThat(devolucion.anterior()).isEqualTo(Map.of("estado", "EN_REVISION_VRA"));
        assertThat(devolucion.nuevo()).isEqualTo(Map.of("estado", "EN_CONSOLIDACION"));
    }

    @Test
    void
            dadoElDistributivoDevuelto_cuandoSeEnviaOtraVezARevision_entoncesLaObservacionSeVaDeLaVista() {
        enRevision();
        servicio.devolverDesdeLaRevision(PERIODO, OBSERVACION_DE_REVISION, VICERRECTOR);

        FlujoDelDistributivo flujo = servicio.enviarARevision(PERIODO, RESPONSABLE);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        assertThat(flujo.devolucionDeRevision()).isEmpty();
        assertThat(flujo.transiciones())
                .anyMatch(una -> una.tipo() == TipoDeTransicion.DEVOLUCION_DE_REVISION);
    }

    @Test
    void dadaUnaDevolucionDeRevisionFueraDeLaRevision_cuandoSeIntenta_entoncesNoGuardaNada() {
        enConsolidacion();
        notificadas.clear();

        assertThatThrownBy(
                        () ->
                                servicio.devolverDesdeLaRevision(
                                        PERIODO, OBSERVACION_DE_REVISION, VICERRECTOR))
                .isInstanceOf(ec.mdd.validacionocs.dominio.DevolucionFueraDeLaRevision.class);
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(notificadas).isEmpty();
        assertThat(registrado()).isEmpty();
    }

    @Test
    void dadoOtroRol_cuandoDevuelveDesdeLaRevision_entoncesNoGuardaNiNotificaNiRegistra() {
        enRevision();
        notificadas.clear();

        assertThatThrownBy(
                        () ->
                                servicio.devolverDesdeLaRevision(
                                        PERIODO, OBSERVACION_DE_REVISION, RESPONSABLE))
                .isInstanceOf(ec.mdd.validacionocs.dominio.RolDeOtraEtapa.class);
        assertThat(procesos.de(PERIODO).orElseThrow().estado())
                .isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        assertThat(notificadas).isEmpty();
        assertThat(registrado()).isEmpty();
    }

    @Test
    void
            dadoUnPeriodoCerrado_cuandoSeDevuelveDesdeLaRevision_entoncesPeriodoCerradoSinLeerElProceso() {
        enRevision();
        when(datos.estado(PERIODO)).thenReturn(Optional.of(new EstadoDelPeriodo("CERRADO")));

        assertThatThrownBy(
                        () ->
                                servicio.devolverDesdeLaRevision(
                                        PERIODO, OBSERVACION_DE_REVISION, VICERRECTOR))
                .isInstanceOf(PeriodoCerrado.class);
        assertThat(eventos).isEmpty();
        assertThat(registrado()).isEmpty();
    }

    private List<CambioDeFlujo> registrado() {
        ArgumentCaptor<CambioDeFlujo> cambios = ArgumentCaptor.forClass(CambioDeFlujo.class);
        verify(registro, org.mockito.Mockito.atLeast(0)).registrar(cambios.capture());
        return cambios.getAllValues();
    }

    /**
     * Los procesos en memoria. {@link #revertir()} deshace lo guardado en la última transacción.
     */
    // F12-H03, D-114: el plazo de la etapa actual y las etapas activas, con el mismo reloj.

    @Test
    void dadoUnDistributivoRecienCreado_cuandoSeConsulta_entoncesTraeSuPlazoYLasEtapasActivas() {
        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, COORDINADOR_DS);

        assertThat(flujo.plazo())
                .contains(
                        new FlujoDelDistributivo.PlazoDeLaEtapa(
                                TipoDeEtapa.BORRADOR_CARRERA,
                                CREADO,
                                15,
                                java.time.LocalDate.of(2026, 11, 16),
                                9,
                                ec.mdd.validacionocs.dominio.EstadoDelPlazo.A_TIEMPO));
        assertThat(flujo.etapas())
                .extracting(
                        FlujoDelDistributivo.EtapaDelDistributivo::etapa,
                        FlujoDelDistributivo.EtapaDelDistributivo::actual)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.BORRADOR_CARRERA, true),
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.EN_CONSOLIDACION, false),
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.EN_REVISION_VRA, false),
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.CONGELADO_EN_FIRMA, false),
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.EN_OCS, false),
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.APROBADO, false),
                        org.assertj.core.groups.Tuple.tuple(TipoDeEtapa.PUBLICADO, false));
        assertThat(flujo.etapas().getFirst().nombre()).isEqualTo("Propuesta de carrera");
        assertThat(flujo.etapas().getFirst().plazoDias()).hasValue(15);
        assertThat(flujo.etapas().getLast().plazoDias()).isEmpty();
    }

    @Test
    void dadoElDiaDeLaFechaLimite_cuandoSeConsulta_entoncesVenceHoy() {
        assertThat(servicioEn(Instant.parse("2026-11-16T20:00:00Z")).flujo(PERIODO, VICERRECTOR))
                .extracting(FlujoDelDistributivo::plazo)
                .satisfies(
                        plazo -> {
                            assertThat(plazo.orElseThrow().estado())
                                    .isEqualTo(
                                            ec.mdd.validacionocs.dominio.EstadoDelPlazo.VENCE_HOY);
                            assertThat(plazo.orElseThrow().diasRestantes()).isZero();
                        });
    }

    @Test
    void dadoElPlazoVencido_cuandoSeConsulta_entoncesDiceCuantoLlevaVencido() {
        FlujoDelDistributivo.PlazoDeLaEtapa plazo =
                servicioEn(Instant.parse("2026-11-19T15:00:00Z"))
                        .flujo(PERIODO, VICERRECTOR)
                        .plazo()
                        .orElseThrow();

        assertThat(plazo.estado()).isEqualTo(ec.mdd.validacionocs.dominio.EstadoDelPlazo.VENCIDO);
        assertThat(plazo.diasRestantes()).isEqualTo(-3);
    }

    @Test
    void dadoElDistributivoPublicado_cuandoSeConsulta_entoncesNoHayPlazo() {
        procesos.crear(
                ProcesoAprobacion.de(
                        PERIODO,
                        new EtapasAlCrearse(
                                        configuraciones,
                                        new LectorYaml(),
                                        new PlantillaSinUnidades())
                                .de(PERIODO, CREADO),
                        TipoDeEtapa.PUBLICADO,
                        CREADO,
                        Map.of("DS", EstadoDeEnvio.ENVIADO, "TDS", EstadoDeEnvio.ENVIADO),
                        List.of()),
                CREADO);

        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, VICERRECTOR);

        assertThat(flujo.plazo()).isEmpty();
        assertThat(flujo.etapas().getLast().actual()).isTrue();
    }

    private FlujoDelDistributivoServicio servicioEn(Instant ahora) {
        return new FlujoDelDistributivoServicio(
                distributivo,
                procesos,
                new EtapasAlCrearse(configuraciones, new LectorYaml(), new PlantillaSinUnidades()),
                datos,
                registro,
                transaccion,
                Clock.fixed(ahora, ZoneOffset.UTC),
                aviso,
                notificacion,
                avisoDeEnvio);
    }

    private static final class ProcesosEnMemoria implements RepositorioProceso {

        private final Map<String, ProcesoAprobacion> guardados = new HashMap<>();
        private final Map<String, ProcesoAprobacion> antes = new HashMap<>();

        @Override
        public Optional<ProcesoAprobacion> de(String periodo) {
            return Optional.ofNullable(guardados.get(periodo)).map(ProcesosEnMemoria::copia);
        }

        @Override
        public Optional<ProcesoAprobacion> bloquear(String periodo) {
            return de(periodo);
        }

        @Override
        public List<String> enCurso() {
            return guardados.values().stream()
                    .filter(
                            uno ->
                                    uno.estado()
                                            != ec.mdd.validacionocs.dominio.TipoDeEtapa.PUBLICADO)
                    .map(ProcesoAprobacion::periodo)
                    .toList();
        }

        @Override
        public List<String> conPublicacion() {
            return guardados.values().stream()
                    .filter(uno -> uno.publicacion().isPresent())
                    .map(ProcesoAprobacion::periodo)
                    .sorted()
                    .toList();
        }

        @Override
        public Optional<RepositorioProceso.EstadoCompartido> estadoCompartido(String periodo) {
            return de(periodo)
                    .map(
                            uno ->
                                    new RepositorioProceso.EstadoCompartido(
                                            uno.estado(), uno.distributivoCreadoEn()));
        }

        @Override
        public void crear(ProcesoAprobacion proceso, Instant ahora) {
            guardados.put(proceso.periodo(), copia(proceso));
        }

        @Override
        public void guardar(ProcesoAprobacion proceso, List<Transicion> nuevas) {
            antes.put(proceso.periodo(), guardados.get(proceso.periodo()));
            guardados.put(proceso.periodo(), copia(proceso));
        }

        @Override
        public Map<String, RepositorioProceso.UltimoEnvio> ultimosEnvios(String periodo) {
            return ec.mdd.validacionocs.adaptadores.entrada.EnviosEnMemoria.ultimos(de(periodo));
        }

        void revertir() {
            guardados.putAll(antes);
        }

        private static ProcesoAprobacion copia(ProcesoAprobacion proceso) {
            return ProcesoAprobacion.de(
                    proceso.periodo(),
                    proceso.etapas(),
                    proceso.estado(),
                    proceso.distributivoCreadoEn(),
                    proceso.parciales(),
                    proceso.transiciones());
        }
    }

    // F18-H01, US3: con el distributivo publicado, ninguna operación del flujo cambia nada.

    private static final Solicitante SECRETARIA =
            new Solicitante("secretaria.demo", Set.of("SECRETARIA_GENERAL"), Optional.empty());

    private void publicado() {
        enRevision();
        congelaEnGeneracion();
        servicio.aprobarContenido(PERIODO, VICERRECTOR);
        ProcesoAprobacion proceso = procesos.de(PERIODO).orElseThrow();
        List<Transicion> nuevas = new ArrayList<>(proceso.completarFirmas(1, AHORA));
        nuevas.addAll(
                proceso.registrarResolucion(
                        SECRETARIA,
                        new ec.mdd.validacionocs.dominio.ResolucionOcs(
                                "RPC-SO-12-No.123-2026",
                                java.time.LocalDate.ofInstant(AHORA, ProcesoAprobacion.ZONA),
                                "f".repeat(64),
                                "resolucion.pdf",
                                2048),
                        AHORA));
        nuevas.addAll(proceso.publicar(SECRETARIA, AHORA));
        procesos.guardar(proceso, nuevas);
        org.mockito.Mockito.clearInvocations(registro, distributivo);
        notificadas.clear();
        eventos.clear();
    }

    @Test
    void dadoElDistributivoPublicado_cuandoSeIntentaCadaOperacion_entoncesSuErrorSinCambiarNada() {
        publicado();
        conCondiciones(LISTO);
        marcarDevueltosEnGeneracion();
        congelaEnGeneracion();

        assertThatThrownBy(() -> servicio.avanzar(PERIODO, SECRETARIA))
                .isInstanceOf(ec.mdd.validacionocs.dominio.EtapaConOperacionPropia.class);
        assertThatThrownBy(() -> servicio.enviarARevision(PERIODO, RESPONSABLE))
                .isInstanceOf(EtapaNoAdmiteRevision.class);
        assertThatThrownBy(() -> servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS, RESPONSABLE))
                .isInstanceOf(EtapaNoAdmiteDevolucion.class);
        assertThatThrownBy(() -> servicio.aprobarContenido(PERIODO, VICERRECTOR))
                .isInstanceOf(EtapaNoAdmiteAprobacion.class);

        assertThat(procesos.de(PERIODO).orElseThrow().estado()).isEqualTo(TipoDeEtapa.PUBLICADO);
        assertThat(registrado()).isEmpty();
        assertThat(notificadas).isEmpty();
        verify(distributivo, never()).congelar(anyString());
        verify(distributivo, never()).condicionesDeRevision(anyString());
        for (Solicitante quien : List.of(SECRETARIA, RESPONSABLE, COORDINADOR_DS)) {
            assertThat(servicio.flujo(PERIODO, quien).acciones()).as(quien.usuario()).isEmpty();
        }
        // F18-H02, D-113: el Vicerrector puede iniciar una reforma, que no edita la publicada.
        assertThat(servicio.flujo(PERIODO, VICERRECTOR).acciones())
                .containsExactly(ec.mdd.validacionocs.dominio.AccionDelProceso.INICIAR_REFORMA);
    }

    // F18-H02, D-113: la reforma en curso, con la publicada vigente; la resolución y la
    // congelación, solo de la versión de trabajo.
    @Test
    void dadaUnaReformaEnCurso_cuandoSeConsulta_entoncesLaMuestraConLaPublicadaVigente() {
        publicado();
        ProcesoAprobacion proceso = procesos.de(PERIODO).orElseThrow();
        procesos.guardar(
                proceso,
                proceso.iniciarReforma(
                        VICERRECTOR,
                        new ec.mdd.validacionocs.dominio.Observacion(
                                "Cambia el docente de Software por una licencia."),
                        2,
                        "f".repeat(64),
                        AHORA.plusSeconds(60)));
        when(distributivo.actual(PERIODO))
                .thenReturn(Optional.of(new DistributivoActual(2, CREADO, enviadosEnGeneracion)));

        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, VICERRECTOR);

        assertThat(flujo.etapa()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(flujo.version()).isEqualTo(2);
        assertThat(flujo.reforma())
                .contains(
                        new FlujoDelDistributivo.ReformaEnCurso(
                                1,
                                2,
                                "Cambia el docente de Software por una licencia.",
                                "vicerrectorado.demo",
                                AHORA.plusSeconds(60)));
        assertThat(flujo.publicacion().orElseThrow().version()).isEqualTo(1);
        // La resolución es de la versión 1, no de la de trabajo.
        assertThat(flujo.resolucion()).isEmpty();
    }

    @Test
    void dadoElDistributivoPublicadoSinReforma_cuandoSeConsulta_entoncesSinReformaYConResolucion() {
        publicado();

        FlujoDelDistributivo flujo = servicio.flujo(PERIODO, SECRETARIA);

        assertThat(flujo.reforma()).isEmpty();
        assertThat(flujo.resolucion()).isPresent();
        assertThat(flujo.publicacion()).isPresent();
    }

    // Cada transición nueva se notifica en su transacción (F16-H01, D-108).

    private List<TipoDeTransicion> notificadasPorTipo() {
        return notificadas.stream().flatMap(List::stream).map(Transicion::tipo).toList();
    }

    @Test
    void dadosLosDosParciales_cuandoSeEnvian_entoncesNotificaCadaEnvioYElPasoDeEtapa() {
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);

        assertThat(notificadas).hasSize(2);
        assertThat(notificadas.get(1))
                .extracting(Transicion::tipo)
                .containsExactly(TipoDeTransicion.ENVIO_PARCIAL, TipoDeTransicion.PASO_DE_ETAPA);
    }

    @Test
    void dadoUnEnvioRechazado_cuandoSeIntenta_entoncesNoNotifica() {
        assertThatThrownBy(() -> servicio.enviar(PERIODO, "DS", VICERRECTOR))
                .isInstanceOf(RolDeOtraEtapa.class);

        assertThat(notificadas).isEmpty();
    }

    @Test
    void dadoElAvanceGenerico_cuandoElGestorAvanza_entoncesNotificaElPaso() {
        String conUnidades =
                new PlantillaSinUnidades()
                        .texto()
                        .replaceFirst("(BORRADOR_UNIDADES:\\s*\\n\\s*activa:) false", "$1 true");
        when(configuraciones.vigenteEn(PERIODO, CREADO))
                .thenReturn(Optional.of(new CargaGuardada(1, conUnidades, "admin.demo", CREADO)));
        servicio.enviar(PERIODO, "DS", COORDINADOR_DS);
        servicio.enviar(PERIODO, "TDS", COORDINADOR_TDS);
        notificadas.clear();

        servicio.avanzar(
                PERIODO,
                new Solicitante("gestion.demo", Set.of("GESTOR_UNIDAD"), Optional.empty()));

        assertThat(notificadasPorTipo()).containsExactly(TipoDeTransicion.PASO_DE_ETAPA);
    }

    @Test
    void dadoElEnvioARevisionLaDevolucionYLaAprobacion_cuandoSeHacen_entoncesCadaUnaNotifica() {
        enConsolidacion();
        marcarDevueltosEnGeneracion();
        notificadas.clear();
        servicio.devolver(PERIODO, DEVOLVER_DS_Y_TDS, RESPONSABLE);
        assertThat(notificadasPorTipo()).containsExactly(TipoDeTransicion.DEVOLUCION);

        notificadas.clear();
        enRevision();
        assertThat(notificadas.getLast())
                .singleElement()
                .satisfies(paso -> assertThat(paso.hacia()).isEqualTo(TipoDeEtapa.EN_REVISION_VRA));

        notificadas.clear();
        congelaEnGeneracion();
        servicio.aprobarContenido(PERIODO, VICERRECTOR);
        assertThat(notificadas)
                .singleElement()
                .satisfies(
                        nuevas ->
                                assertThat(nuevas.getFirst().hacia())
                                        .isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA));
    }
}
