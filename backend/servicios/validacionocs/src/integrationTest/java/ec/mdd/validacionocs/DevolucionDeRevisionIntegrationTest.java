package ec.mdd.validacionocs;

import static org.assertj.core.api.Assertions.assertThat;

import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.validacionocs.adaptadores.entrada.EtapaParaGeneracion;
import ec.mdd.validacionocs.adaptadores.salida.LectorYaml;
import ec.mdd.validacionocs.adaptadores.salida.RepositorioConfiguracionJdbc;
import ec.mdd.validacionocs.adaptadores.salida.RepositorioProcesoJdbc;
import ec.mdd.validacionocs.adaptadores.salida.TransaccionSpring;
import ec.mdd.validacionocs.aplicacion.EtapaDelConsolidadoServicio;
import ec.mdd.validacionocs.aplicacion.EtapasAlCrearse;
import ec.mdd.validacionocs.aplicacion.FlujoDelDistributivoServicio;
import ec.mdd.validacionocs.dominio.CondicionesDeRevision;
import ec.mdd.validacionocs.dominio.DevolucionFueraDeLaRevision;
import ec.mdd.validacionocs.dominio.EstadoDelPeriodo;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteAprobacion;
import ec.mdd.validacionocs.dominio.Firmantes;
import ec.mdd.validacionocs.dominio.Observacion;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.infraestructura.ValidacionocsFlywayConfig;
import ec.mdd.validacionocs.puertos.salida.CambioDeFlujo;
import ec.mdd.validacionocs.puertos.salida.DatosDelPeriodo;
import ec.mdd.validacionocs.puertos.salida.Distributivo;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * La devolución desde la revisión contra PostgreSQL real (F11-H02, D-129): deja su transición y su
 * observación; con el proceso bloqueado (D-83), de dos salidas simultáneas de EN_REVISION_VRA queda
 * una sola (SC-005), y el bloqueo compartido de un ajuste la hace esperar (D-127).
 */
class DevolucionDeRevisionIntegrationTest {

    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");
    private static final Solicitante RESPONSABLE =
            new Solicitante(
                    "consolidacion.demo", Set.of("RESPONSABLE_CONSOLIDACION"), Optional.empty());
    private static final CondicionesDeRevision LISTO =
            new CondicionesDeRevision(true, false, Optional.of("c".repeat(64)), 0, 0);

    private static PostgreSQLContainer postgres;
    private static JdbcClient jdbc;
    private static TransactionTemplate transacciones;
    private static FlujoDelDistributivoServicio servicio;
    private static EtapaParaGeneracion etapa;
    private static final List<CambioDeFlujo> REGISTRADOS =
            Collections.synchronizedList(new ArrayList<>());
    private static final Map<String, Map<String, Boolean>> ENVIADOS = new ConcurrentHashMap<>();

    @BeforeAll
    static void levantar() {
        postgres = new PostgreSQLContainer("postgres:18.7-alpine");
        postgres.start();
        DataSource dataSource =
                new DriverManagerDataSource(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        new ValidacionocsFlywayConfig().flywayValidacionocs(dataSource).migrate();
        jdbc = JdbcClient.create(dataSource);
        transacciones = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        RepositorioProcesoJdbc procesos = new RepositorioProcesoJdbc(jdbc);
        etapa = new EtapaParaGeneracion(new EtapaDelConsolidadoServicio(procesos));
        servicio =
                new FlujoDelDistributivoServicio(
                        generacion(),
                        procesos,
                        new EtapasAlCrearse(
                                new RepositorioConfiguracionJdbc(jdbc),
                                new LectorYaml(),
                                new PlantillaSinUnidades()),
                        datos(),
                        REGISTRADOS::add,
                        new TransaccionSpring(transacciones),
                        Clock.systemUTC(),
                        aviso -> {},
                        (sinUso, nuevas) -> {},
                        envio -> {});
    }

    @AfterAll
    static void apagar() {
        postgres.stop();
    }

    private static final Solicitante VICERRECTOR =
            new Solicitante("vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty());
    private static final Observacion OBSERVACION =
            new Observacion("Rehaz la justificación de Software.");

    @Test
    void dadoElDistributivoEnRevision_cuandoSeDevuelve_entoncesQuedaLaTransicionYSuObservacion() {
        String periodo = enRevision();

        servicio.devolverDesdeLaRevision(periodo, OBSERVACION, VICERRECTOR);

        assertThat(
                        jdbc.sql(
                                        "select d.observacion from validacionocs.transicion t"
                                                + " join validacionocs.devolucion_de_revision d"
                                                + " on d.transicion_id = t.id"
                                                + " where t.periodo = ? and t.tipo ="
                                                + " 'DEVOLUCION_DE_REVISION' and t.desde ="
                                                + " 'EN_REVISION_VRA' and t.hacia ="
                                                + " 'EN_CONSOLIDACION' and t.carrera is null")
                                .param(periodo)
                                .query(String.class)
                                .list())
                .containsExactly("Rehaz la justificación de Software.");
        assertThat(
                        servicio.flujo(periodo, RESPONSABLE)
                                .devolucionDeRevision()
                                .orElseThrow()
                                .observacion())
                .isEqualTo("Rehaz la justificación de Software.");
    }

    // SC-005: dos devoluciones a la vez; la segunda espera el bloqueo y encuentra
    // EN_CONSOLIDACION.
    @Test
    void dadasDosDevolucionesALaVez_cuandoSeHacen_entoncesQuedaUnaSalidaYLaOtraSeRechaza()
            throws Exception {
        String periodo = enRevision();

        List<Throwable> rechazos =
                aLaVez(
                        () -> servicio.devolverDesdeLaRevision(periodo, OBSERVACION, VICERRECTOR),
                        () -> servicio.devolverDesdeLaRevision(periodo, OBSERVACION, VICERRECTOR));

        assertThat(rechazos).singleElement().isInstanceOf(DevolucionFueraDeLaRevision.class);
        assertThat(salidasDeLaRevision(periodo)).containsExactly("DEVOLUCION_DE_REVISION");
    }

    // SC-005: una devolución y una aprobación a la vez; sale una sola.
    @Test
    void dadaUnaDevolucionYUnaAprobacionALaVez_cuandoSeHacen_entoncesSaleUnaSola()
            throws Exception {
        String periodo = enRevision();

        List<Throwable> rechazos =
                aLaVez(
                        () -> servicio.devolverDesdeLaRevision(periodo, OBSERVACION, VICERRECTOR),
                        () -> servicio.aprobarContenido(periodo, VICERRECTOR));

        assertThat(rechazos)
                .singleElement()
                .isInstanceOfAny(DevolucionFueraDeLaRevision.class, EtapaNoAdmiteAprobacion.class);
        assertThat(salidasDeLaRevision(periodo)).hasSize(1);
    }

    // Caso límite «ajuste en curso» (D-127): el ajuste pregunta con el bloqueo compartido; la
    // devolución espera a que confirme y queda después. Luego un ajuste ve EN_CONSOLIDACION.
    @Test
    void
            dadoUnAjusteEnCurso_cuandoSeDevuelveALaVez_entoncesLaDevolucionEsperaYElSiguienteSeRechaza()
                    throws Exception {
        String periodo = enRevision();
        CountDownLatch preguntado = new CountDownLatch(1);
        AtomicReference<Instant> antesDeConfirmar = new AtomicReference<>();
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            Future<?> ajuste =
                    hilos.submit(
                            () ->
                                    transacciones.executeWithoutResult(
                                            estado -> {
                                                assertThat(
                                                                etapa.revisionParaAjustar(
                                                                        periodo,
                                                                        CREADO,
                                                                        Set.of("VICERRECTOR")))
                                                        .isInstanceOf(
                                                                RevisionParaAjustar.Permitida
                                                                        .class);
                                                preguntado.countDown();
                                                dormir(1500);
                                                antesDeConfirmar.set(Instant.now());
                                            }));
            preguntado.await();
            Future<?> devolucion =
                    hilos.submit(
                            () ->
                                    servicio.devolverDesdeLaRevision(
                                            periodo, OBSERVACION, VICERRECTOR));
            ajuste.get(30, TimeUnit.SECONDS);
            devolucion.get(30, TimeUnit.SECONDS);
        } finally {
            hilos.shutdownNow();
        }

        Instant momento =
                jdbc.sql(
                                "select momento from validacionocs.transicion where periodo = ?"
                                        + " and tipo = 'DEVOLUCION_DE_REVISION'")
                        .param(periodo)
                        .query(Timestamp.class)
                        .single()
                        .toInstant();
        assertThat(momento).isAfter(antesDeConfirmar.get());
        assertThat(etapa.revisionParaAjustar(periodo, CREADO, Set.of("VICERRECTOR")))
                .isEqualTo(new RevisionParaAjustar.FueraDeLaRevision("EN_CONSOLIDACION"));
    }

    private static List<String> salidasDeLaRevision(String periodo) {
        return jdbc.sql(
                        "select tipo from validacionocs.transicion where periodo = ?"
                                + " and desde = 'EN_REVISION_VRA'")
                .param(periodo)
                .query(String.class)
                .list();
    }

    private static List<Throwable> aLaVez(Runnable una, Runnable otra) throws Exception {
        CountDownLatch salida = new CountDownLatch(1);
        List<Throwable> rechazos = Collections.synchronizedList(new ArrayList<>());
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            List<Future<?>> tareas = new ArrayList<>();
            for (Runnable operacion : List.of(una, otra)) {
                tareas.add(
                        hilos.submit(
                                () -> {
                                    try {
                                        salida.await();
                                        operacion.run();
                                    } catch (InterruptedException e) {
                                        Thread.currentThread().interrupt();
                                    } catch (RuntimeException rechazo) {
                                        rechazos.add(rechazo);
                                    }
                                }));
            }
            salida.countDown();
            for (Future<?> tarea : tareas) {
                tarea.get(30, TimeUnit.SECONDS);
            }
        } finally {
            hilos.shutdownNow();
        }
        return rechazos;
    }

    private static String enRevision() {
        String periodo = enConsolidacion();
        servicio.enviarARevision(periodo, RESPONSABLE);
        return periodo;
    }

    private static void dormir(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String enConsolidacion() {
        String periodo = "P-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, Boolean> carreras = new LinkedHashMap<>();
        carreras.put("DS", false);
        ENVIADOS.put(periodo, Collections.synchronizedMap(carreras));
        servicio.enviar(
                periodo,
                "DS",
                new Solicitante(
                        "coordinacion.demo", Set.of("COORDINADOR_CARRERA"), Optional.of("DS")));
        return periodo;
    }

    private static Distributivo generacion() {
        return new Distributivo() {
            // F12-H04: estas pruebas no rechazan en firma.
            @Override
            public java.util.Optional<VersionNuevaEnAprobacion> crearVersionNueva(
                    String periodo, int anulada, java.time.Instant momento) {
                return java.util.Optional.empty();
            }

            @Override
            public java.util.Optional<VersionNuevaEnAprobacion> crearVersionDeReforma(
                    String periodo, int publicada, String quien, java.time.Instant momento) {
                throw new UnsupportedOperationException("sin reformas en esta prueba");
            }

            @Override
            public Optional<DistributivoActual> actual(String periodo) {
                return Optional.ofNullable(ENVIADOS.get(periodo))
                        .map(carreras -> new DistributivoActual(1, CREADO, Map.copyOf(carreras)));
            }

            @Override
            public ParcialEnviadoEnGeneracion marcarEnviado(String periodo, String carrera) {
                ENVIADOS.get(periodo).put(carrera, true);
                return new ParcialEnviadoEnGeneracion(1, "a".repeat(64));
            }

            @Override
            public int marcarDevueltos(String periodo, List<String> carreras) {
                carreras.forEach(carrera -> ENVIADOS.get(periodo).put(carrera, false));
                return 1;
            }

            @Override
            public String hash(String periodo) {
                return "b".repeat(64);
            }

            // F13-H01: la aprobación que compite con la devolución congela la versión 1.
            @Override
            public VersionCongeladaEnAprobacion congelar(String periodo) {
                return new VersionCongeladaEnAprobacion(1, "e".repeat(64));
            }

            @Override
            public CondicionesDeRevision condicionesDeRevision(String periodo) {
                return LISTO;
            }
        };
    }

    private static DatosDelPeriodo datos() {
        return new DatosDelPeriodo() {
            @Override
            public Optional<EstadoDelPeriodo> estado(String periodo) {
                return Optional.of(new EstadoDelPeriodo("PLANIFICACION"));
            }

            @Override
            public Firmantes firmantes(String periodo) {
                return new Firmantes(Set.of(), true);
            }
        };
    }
}
