package ec.mdd.generacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.generacion.adaptadores.salida.RepositorioDistributivosJdbc;
import ec.mdd.generacion.adaptadores.salida.TransaccionSpring;
import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.TipoDeAjuste;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.infraestructura.GeneracionFlywayConfig;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
 * El ajuste del Vicerrector contra PostgreSQL real (F11-H01, D-127, V13): la versión de antes queda
 * EDITABLE y sin tocar, los ajustes no cambian ni se borran, y dos ajustes a la vez dejan una sola
 * versión nueva con los dos.
 */
class AjusteIntegrationTest {

    private static final Instant CREADO = Instant.parse("2026-10-01T15:00:00Z");
    private static final Instant INICIO = Instant.parse("2026-11-20T15:00:00Z");
    private static final Instant AHORA = Instant.parse("2026-11-21T15:00:00Z");
    private static final String QUIEN = "vicerrectorado.demo";
    private static final MotivoDelAjuste MOTIVO =
            new MotivoDelAjuste("Corrección pedida por el Consejo");

    /** Aprobación, siempre en la revisión que empezó en INICIO. */
    private static final EtapaDelConsolidado EN_REVISION =
            new EtapaDelConsolidado() {
                @Override
                public boolean admiteCambios(String periodo, Instant distributivoCreadoEn) {
                    return false;
                }

                @Override
                public String etapa(String periodo, Instant distributivoCreadoEn) {
                    return "EN_REVISION_VRA";
                }

                @Override
                public RevisionParaAjustar revisionParaAjustar(
                        String periodo, Instant distributivoCreadoEn, Set<String> roles) {
                    return new RevisionParaAjustar.Permitida(INICIO);
                }
            };

    private static PostgreSQLContainer postgres;
    private static JdbcClient jdbc;
    private static RepositorioDistributivosJdbc repositorio;
    private static TransaccionSpring transaccion;

    @BeforeAll
    static void levantar() {
        postgres = new PostgreSQLContainer("postgres:18.7-alpine");
        postgres.start();
        DataSource dataSource =
                new DriverManagerDataSource(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        new GeneracionFlywayConfig().flywayGeneracion(dataSource).migrate();
        jdbc = JdbcClient.create(dataSource);
        repositorio = new RepositorioDistributivosJdbc(jdbc);
        transaccion =
                new TransaccionSpring(
                        new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
    }

    @AfterAll
    static void apagar() {
        postgres.stop();
    }

    @Test
    void dadoUnaVersionEditable_cuandoSeCreaLaDeAjuste_entoncesLaAnteriorQuedaComoEstaba() {
        String periodo = conActividad();
        VersionDistributivo antes = repositorio.vigenteDe(periodo).orElseThrow();

        UUID nueva =
                transaccion.ejecutar(
                        () ->
                                repositorio.crearVersionNueva(
                                        repositorio.bloquearVigente(periodo).orElseThrow().id(),
                                        MotivoDeVersion.AJUSTE,
                                        QUIEN,
                                        AHORA));

        assertThat(repositorio.estadoDe(periodo, 1)).contains(EstadoDeVersion.EDITABLE);
        assertThat(repositorio.estadoDe(periodo, 2)).contains(EstadoDeVersion.EDITABLE);
        assertThat(repositorio.motivoDe(periodo, 2)).contains(MotivoDeVersion.AJUSTE);
        assertThat(repositorio.creadaEn(periodo, 2)).contains(AHORA);
        assertThat(repositorio.creadaEn(periodo, 1)).isEmpty();
        assertThat(repositorio.vigenteDe(periodo).orElseThrow().id()).isEqualTo(nueva);
        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades())
                .isEqualTo(antes.actividades());
    }

    @Test
    void dadosDosAjustes_cuandoSeGuardan_entoncesSeLeenDelMasRecienteSinCopiarse() {
        String periodo = conActividad();
        UUID version = repositorio.vigenteDe(periodo).orElseThrow().id();
        Ajuste primero = ajuste(AHORA, Map.of("horas", "4"));
        Ajuste segundo = ajuste(AHORA.plusSeconds(60), Map.of());

        repositorio.guardarAjuste(version, primero);
        repositorio.guardarAjuste(version, segundo);

        assertThat(repositorio.ajustesDe(version)).containsExactly(segundo, primero);
        UUID otra =
                transaccion.ejecutar(
                        () ->
                                repositorio.crearVersionNueva(
                                        version, MotivoDeVersion.AJUSTE, QUIEN, AHORA));
        assertThat(repositorio.ajustesDe(otra)).isEmpty();
    }

    @Test
    void dadoUnAjusteGuardado_cuandoSeCambiaOSeBorra_entoncesFalla() {
        String periodo = conActividad();
        UUID version = repositorio.vigenteDe(periodo).orElseThrow().id();
        Ajuste uno = ajuste(AHORA, Map.of("horas", "4"));
        repositorio.guardarAjuste(version, uno);

        assertThatThrownBy(
                        () ->
                                jdbc.sql("update generacion.ajuste set motivo = :m where id = :id")
                                        .param("m", "Otro motivo cualquiera")
                                        .param("id", uno.id())
                                        .update())
                .rootCause()
                .hasMessageContaining("no se puede modificar ni borrar");
        assertThatThrownBy(
                        () ->
                                jdbc.sql("delete from generacion.ajuste where id = :id")
                                        .param("id", uno.id())
                                        .update())
                .rootCause()
                .hasMessageContaining("no se puede modificar ni borrar");
        assertThat(repositorio.ajustesDe(version)).containsExactly(uno);
    }

    @Test
    void
            dadoUnMotivoSinRecortarOUnaPropuestaSinCarrera_cuandoSeGuarda_entoncesElEsquemaLoRechaza() {
        String periodo = conActividad();
        UUID version = repositorio.vigenteDe(periodo).orElseThrow().id();

        assertThatThrownBy(
                        () ->
                                jdbc.sql(
                                                "insert into generacion.ajuste (id, version_id,"
                                                        + " tipo, objeto, motivo, ajustado_por,"
                                                        + " ajustado_en) values (gen_random_uuid(),"
                                                        + " :v, 'PROPUESTA_GUARDADA', '{}', :m,"
                                                        + " 'x', now())")
                                        .param("v", version)
                                        .param("m", "Corrección pedida por el Consejo")
                                        .update())
                .hasMessageContaining("ajuste_de_su_dueno");
        assertThatThrownBy(
                        () ->
                                jdbc.sql(
                                                "insert into generacion.ajuste (id, version_id,"
                                                        + " tipo, carrera, objeto, motivo,"
                                                        + " ajustado_por, ajustado_en) values"
                                                        + " (gen_random_uuid(), :v,"
                                                        + " 'PROPUESTA_GUARDADA', 'TDS', '{}', :m,"
                                                        + " 'x', now())")
                                        .param("v", version)
                                        .param("m", " Corrección pedida por el Consejo")
                                        .update())
                .hasMessageContaining("ajuste_motivo_check");
    }

    @Test
    void dadosDosAjustesALaVez_cuandoSeGuardan_entoncesUnaSolaVersionNuevaConLosDos()
            throws Exception {
        String periodo = conActividad();
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        try {
            List<Future<?>> tareas = new ArrayList<>();
            for (String horas : List.of("5", "6")) {
                tareas.add(
                        hilos.submit(
                                () -> {
                                    salida.await();
                                    return ajustar(periodo, horas);
                                }));
            }
            salida.countDown();
            for (Future<?> tarea : tareas) {
                tarea.get(30, TimeUnit.SECONDS);
            }
        } finally {
            hilos.shutdownNow();
        }

        VersionDistributivo vigente = repositorio.vigenteDe(periodo).orElseThrow();
        assertThat(vigente.numero()).isEqualTo(2);
        assertThat(repositorio.ajustesDe(vigente.id())).hasSize(2);
        assertThat(
                        jdbc.sql(
                                        "select count(*) from generacion.registro_cambio where"
                                                + " accion = 'DISTRIBUTIVO_AJUSTADO' and"
                                                + " detalle ->> 'periodo' = :p")
                                .param("p", periodo)
                                .query(Integer.class)
                                .single())
                .isEqualTo(2);
    }

    // Lo que hace AsignarActividadServicio con el modo del ajuste, sin sus reglas.
    private static Ajuste ajustar(String periodo, String horas) {
        ModoDelAjuste modo =
                new ModoDelAjuste(
                        periodo,
                        QUIEN,
                        Set.of("VICERRECTOR"),
                        MOTIVO,
                        repositorio,
                        cambio ->
                                jdbc.sql(
                                                "insert into generacion.registro_cambio (id,"
                                                        + " momento, usuario, accion, detalle)"
                                                        + " values (gen_random_uuid(), now(), :u,"
                                                        + " :a, cast(:d as jsonb))")
                                        .param("u", cambio.usuario())
                                        .param("a", cambio.accion().name())
                                        .param(
                                                "d",
                                                "{\"periodo\":\""
                                                        + cambio.detalle().get("periodo")
                                                        + "\"}")
                                        .update(),
                        EN_REVISION,
                        AHORA);
        return transaccion.ejecutar(
                () -> {
                    VersionDistributivo bloqueada =
                            repositorio.bloquearVigente(periodo).orElseThrow();
                    modo.exigir(bloqueada);
                    repositorio.guardarActividad(modo.destino(bloqueada), actividad(horas));
                    modo.registrar(
                            new CambioDeDistributivo(
                                    AHORA,
                                    QUIEN,
                                    CambioDeDistributivo.Accion.ACTIVIDAD_GUARDADA,
                                    Map.of(
                                            "periodo", periodo,
                                            "carrera", "TDS",
                                            "docente", "0109990010",
                                            "actividad", "140-b"),
                                    Map.of(),
                                    Map.of("horas", horas)));
                    return null;
                });
    }

    private static String conActividad() {
        String periodo = "P-" + UUID.randomUUID().toString().substring(0, 8);
        VersionDistributivo version =
                VersionDistributivo.primera(UUID.randomUUID(), List.of("TDS"));
        repositorio.crear(periodo, version, QUIEN, CREADO);
        repositorio.guardarActividad(version.id(), actividad("4"));
        return periodo;
    }

    private static ActividadNoLectiva actividad(String horas) {
        return new ActividadNoLectiva(
                "TDS",
                "0109990010",
                "PEREZ LUIS",
                "140-b",
                "Planificar",
                Componente.OTRAS_DOCENCIA,
                null,
                null,
                new BigDecimal(horas),
                CREADO,
                "coordinacion.demo");
    }

    private static Ajuste ajuste(Instant en, Map<String, String> nuevo) {
        return new Ajuste(
                UUID.randomUUID(),
                nuevo.isEmpty() ? TipoDeAjuste.ACTIVIDAD_QUITADA : TipoDeAjuste.ACTIVIDAD_GUARDADA,
                "TDS",
                null,
                "0109990010",
                Map.of("actividad", "140-b"),
                Map.of("horas", "3"),
                nuevo,
                MOTIVO,
                QUIEN,
                en);
    }
}
