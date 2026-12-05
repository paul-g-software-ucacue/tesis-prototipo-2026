package ec.mdd.validacionocs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.validacionocs.adaptadores.salida.RepositorioProcesoJdbc;
import ec.mdd.validacionocs.dominio.EstadoDeEnvio;
import ec.mdd.validacionocs.dominio.EtapaDelProceso;
import ec.mdd.validacionocs.dominio.Observacion;
import ec.mdd.validacionocs.dominio.ProcesoAprobacion;
import ec.mdd.validacionocs.dominio.RechazoDelFirmante;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.dominio.TipoDeTransicion;
import ec.mdd.validacionocs.dominio.Transicion;
import ec.mdd.validacionocs.infraestructura.ValidacionocsFlywayConfig;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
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
 * El proceso de aprobación contra PostgreSQL real (F12-H02): se guarda con su copia de etapas, sus
 * parciales y sus transiciones en orden; un proceso de un distributivo anterior se reemplaza; y dos
 * envíos simultáneos de los dos últimos parciales pasan de etapa una sola vez (SC-004).
 */
class RepositorioProcesoIntegrationTest {

    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");
    private static final Instant AHORA = Instant.parse("2026-11-07T15:00:00Z");
    private static final String HASH = "a".repeat(64);

    private static PostgreSQLContainer postgres;
    private static JdbcClient jdbc;
    private static RepositorioProcesoJdbc repositorio;
    private static TransactionTemplate transaccion;

    @BeforeAll
    static void levantar() {
        postgres = new PostgreSQLContainer("postgres:18.7-alpine");
        postgres.start();
        DataSource dataSource =
                new DriverManagerDataSource(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        new ValidacionocsFlywayConfig().flywayValidacionocs(dataSource).migrate();
        jdbc = JdbcClient.create(dataSource);
        repositorio = new RepositorioProcesoJdbc(jdbc);
        transaccion = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    @AfterAll
    static void apagar() {
        postgres.stop();
    }

    @Test
    void dadoUnProcesoNuevo_cuandoSeGuarda_entoncesSeLeeConSuCopiaDeEtapasYSusParciales() {
        String periodo = periodo();
        ProcesoAprobacion nuevo = nuevo(periodo, "DS", "TDS");

        repositorio.crear(nuevo, AHORA);

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.BORRADOR_CARRERA);
        assertThat(leido.etapas()).isEqualTo(nuevo.etapas());
        assertThat(leido.distributivoCreadoEn()).isEqualTo(CREADO);
        assertThat(leido.parciales())
                .containsEntry("DS", EstadoDeEnvio.PENDIENTE)
                .containsEntry("TDS", EstadoDeEnvio.PENDIENTE);
        assertThat(leido.transiciones()).isEmpty();
        assertThat(repositorio.de(periodo())).isEmpty();
    }

    @Test
    void dadosDosEnvios_cuandoSeGuardan_entoncesQuedanLosParcialesLaEtapaYLasTransicionesEnOrden() {
        String periodo = periodo();
        repositorio.crear(nuevo(periodo, "DS", "TDS"), AHORA);

        enviarEnUnaTransaccion(periodo, "DS", "coordinacion.demo");
        enviarEnUnaTransaccion(periodo, "TDS", "otra.coordinacion");

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(leido.parciales()).containsEntry("TDS", EstadoDeEnvio.ENVIADO);
        assertThat(leido.transiciones())
                .extracting(Transicion::tipo, Transicion::carrera, Transicion::quien)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                TipoDeTransicion.ENVIO_PARCIAL,
                                Optional.of("DS"),
                                "coordinacion.demo"),
                        org.assertj.core.groups.Tuple.tuple(
                                TipoDeTransicion.ENVIO_PARCIAL,
                                Optional.of("TDS"),
                                "otra.coordinacion"),
                        org.assertj.core.groups.Tuple.tuple(
                                TipoDeTransicion.PASO_DE_ETAPA,
                                Optional.empty(),
                                "otra.coordinacion"));
        assertThat(leido.transiciones().get(2).hacia()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
    }

    @Test
    void dadaUnaCarreraNueva_cuandoSeGuardaElProceso_entoncesSuParcialSeAgrega() {
        String periodo = periodo();
        repositorio.crear(nuevo(periodo, "DS"), AHORA);
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();
        proceso.sumarParciales(List.of("TDS"));

        repositorio.guardar(proceso, List.of());

        assertThat(repositorio.de(periodo).orElseThrow().parciales())
                .containsEntry("TDS", EstadoDeEnvio.PENDIENTE);
    }

    @Test
    void dadoElProcesoDeUnDistributivoAnterior_cuandoSeCreaOtro_entoncesLoReemplazaConTodo() {
        String periodo = periodo();
        repositorio.crear(nuevo(periodo, "DS"), AHORA);
        enviarEnUnaTransaccion(periodo, "DS", "coordinacion.demo");
        Instant otroDistributivo = CREADO.plusSeconds(86_400);

        repositorio.crear(
                ProcesoAprobacion.nuevo(periodo, etapas(), otroDistributivo, List.of("AGRO")),
                AHORA);

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.distributivoCreadoEn()).isEqualTo(otroDistributivo);
        assertThat(leido.parciales()).containsOnlyKeys("AGRO");
        assertThat(leido.transiciones()).isEmpty();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.BORRADOR_CARRERA);
    }

    @Test
    void dadosDosEnviosALaVezDeLosDosUltimos_cuandoSeGuardan_entoncesPasaDeEtapaUnaSolaVez()
            throws Exception {
        String periodo = periodo();
        repositorio.crear(nuevo(periodo, "DS", "TDS"), AHORA);
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            Future<?> uno =
                    hilos.submit(
                            () -> {
                                esperar(salida);
                                enviarEnUnaTransaccion(periodo, "DS", "coordinacion.demo");
                            });
            Future<?> otro =
                    hilos.submit(
                            () -> {
                                esperar(salida);
                                enviarEnUnaTransaccion(periodo, "TDS", "otra.coordinacion");
                            });
            salida.countDown();
            uno.get(30, TimeUnit.SECONDS);
            otro.get(30, TimeUnit.SECONDS);
        } finally {
            hilos.shutdownNow();
        }

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(leido.transiciones())
                .filteredOn(una -> una.tipo() == TipoDeTransicion.PASO_DE_ETAPA)
                .hasSize(1);
        assertThat(leido.transiciones()).hasSize(3);
    }

    // Como lo hará el caso de uso: bloquear, cambiar el agregado y guardar, en una transacción.
    private static void enviarEnUnaTransaccion(String periodo, String carrera, String quien) {
        transaccion.executeWithoutResult(
                estado -> {
                    ProcesoAprobacion proceso = repositorio.bloquear(periodo).orElseThrow();
                    List<Transicion> nuevas =
                            proceso.enviarParcial(
                                    carrera,
                                    new Solicitante(
                                            quien, Set.of("COORDINADOR_CARRERA"), Optional.empty()),
                                    1,
                                    HASH,
                                    "b".repeat(64),
                                    AHORA);
                    repositorio.guardar(proceso, nuevas);
                });
    }

    // F09-H01, D-126: cada envío con con_pdf, y el último por carrera con su id.
    @Test
    void dadosDosEnvios_cuandoSeLeenLosUltimos_entoncesUnoPorCarreraConSuIdYConPdf() {
        String periodo = periodo();
        repositorio.crear(nuevo(periodo, "DS", "TDS"), AHORA);
        assertThat(repositorio.ultimosEnvios(periodo)).isEmpty();

        enviarEnUnaTransaccion(periodo, "DS", "coordinacion.demo");
        enviarEnUnaTransaccion(periodo, "TDS", "otra.coordinacion");

        java.util.Map<String, ec.mdd.validacionocs.puertos.salida.RepositorioProceso.UltimoEnvio>
                ultimos = repositorio.ultimosEnvios(periodo);
        assertThat(ultimos).containsOnlyKeys("DS", "TDS");
        assertThat(ultimos.get("DS").conPdf()).isTrue();
        assertThat(ultimos.get("DS").id())
                .isEqualTo(
                        jdbc.sql(
                                        "SELECT id FROM validacionocs.transicion WHERE periodo ="
                                                + " :periodo AND carrera = 'DS'")
                                .param("periodo", periodo)
                                .query(java.util.UUID.class)
                                .single());
        // El paso de etapa no lleva PDF; la restricción lo exige.
        assertThat(
                        jdbc.sql(
                                        "SELECT count(*) FROM validacionocs.transicion WHERE"
                                                + " periodo = :periodo AND con_pdf")
                                .param("periodo", periodo)
                                .query(Integer.class)
                                .single())
                .isEqualTo(2);
        assertThatThrownBy(
                        () ->
                                jdbc.sql(
                                                "UPDATE validacionocs.transicion SET con_pdf = true"
                                                        + " WHERE periodo = :periodo AND tipo ="
                                                        + " 'PASO_DE_ETAPA'")
                                        .param("periodo", periodo)
                                        .update())
                .isInstanceOf(org.springframework.dao.DataAccessException.class);
    }

    @Test
    void dadoUnRechazoEnFirma_cuandoSeGuarda_entoncesSeLeeConSuRechazoYQuedaPendiente() {
        String periodo = periodo();
        ProcesoAprobacion enRevision =
                ProcesoAprobacion.de(
                        periodo,
                        etapas(),
                        TipoDeEtapa.EN_REVISION_VRA,
                        CREADO,
                        java.util.Map.of("DS", EstadoDeEnvio.ENVIADO),
                        List.of());
        repositorio.crear(enRevision, AHORA);
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();
        repositorio.guardar(
                proceso,
                proceso.aprobarContenido(
                        new Solicitante(
                                "vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty()),
                        1,
                        HASH,
                        AHORA));
        RechazoDelFirmante rechazo =
                new RechazoDelFirmante(
                        3,
                        "RECTOR",
                        "rectorado.demo",
                        AHORA.plusSeconds(60),
                        new Observacion("Falta la carga de un docente de Software."));
        ProcesoAprobacion enFirma = repositorio.de(periodo).orElseThrow();

        repositorio.guardar(enFirma, enFirma.rechazarEnFirma(1, rechazo, AHORA.plusSeconds(61)));

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        assertThat(leido.transiciones().getLast().tipo())
                .isEqualTo(TipoDeTransicion.RECHAZO_EN_FIRMA);
        assertThat(leido.transiciones().getLast().quien()).isEqualTo("sistema");
        assertThat(leido.transiciones().getLast().rechazo()).contains(rechazo);
        assertThat(leido.rechazoPendiente()).isPresent();
    }

    // F12-H04: el rechazo y la versión nueva se guardan juntos y se leen en orden.
    @Test
    void dadoUnRechazoConSuVersionNueva_cuandoSeGuardan_entoncesSeLeenYYaNoHayRechazoPendiente() {
        String periodo = periodo();
        repositorio.crear(
                ProcesoAprobacion.de(
                        periodo,
                        etapas(),
                        TipoDeEtapa.EN_REVISION_VRA,
                        CREADO,
                        java.util.Map.of("DS", EstadoDeEnvio.ENVIADO),
                        List.of()),
                AHORA);
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();
        repositorio.guardar(
                proceso,
                proceso.aprobarContenido(
                        new Solicitante(
                                "vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty()),
                        1,
                        HASH,
                        AHORA));
        RechazoDelFirmante rechazo =
                new RechazoDelFirmante(
                        2,
                        "VICERRECTOR",
                        "vicerrectorado.demo",
                        AHORA.plusSeconds(60),
                        new Observacion("Falta la carga de un docente de Software."));
        ProcesoAprobacion enFirma = repositorio.de(periodo).orElseThrow();
        List<ec.mdd.validacionocs.dominio.Transicion> nuevas =
                new java.util.ArrayList<>(
                        enFirma.rechazarEnFirma(1, rechazo, AHORA.plusSeconds(61)));
        nuevas.addAll(enFirma.registrarVersionNueva(1, 2, "e".repeat(64), AHORA.plusSeconds(61)));

        repositorio.guardar(enFirma, nuevas);

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        assertThat(leido.transiciones())
                .extracting(ec.mdd.validacionocs.dominio.Transicion::tipo)
                .containsExactly(
                        TipoDeTransicion.PASO_DE_ETAPA,
                        TipoDeTransicion.RECHAZO_EN_FIRMA,
                        TipoDeTransicion.VERSION_NUEVA);
        assertThat(leido.transiciones().getLast().version()).isEqualTo(2);
        assertThat(leido.transiciones().getLast().quien()).isEqualTo("sistema");
        assertThat(leido.rechazoPendiente()).isEmpty();
        assertThat(leido.rechazoVigente()).contains(leido.transiciones().get(1));
    }

    // F15-H01: el paso a APROBADO con su resolución se guarda y se lee.
    @Test
    void dadaLaResolucionDelOcs_cuandoSeGuarda_entoncesSeLeeConSuTransicion() {
        String periodo = periodo();
        repositorio.crear(
                ProcesoAprobacion.de(
                        periodo,
                        etapas(),
                        TipoDeEtapa.EN_REVISION_VRA,
                        CREADO,
                        java.util.Map.of("DS", EstadoDeEnvio.ENVIADO),
                        List.of()),
                AHORA);
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();
        repositorio.guardar(
                proceso,
                proceso.aprobarContenido(
                        new Solicitante(
                                "vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty()),
                        1,
                        HASH,
                        AHORA));
        ProcesoAprobacion enFirma = repositorio.de(periodo).orElseThrow();
        repositorio.guardar(enFirma, enFirma.completarFirmas(1, AHORA.plusSeconds(60)));
        ProcesoAprobacion enOcs = repositorio.de(periodo).orElseThrow();
        ec.mdd.validacionocs.dominio.ResolucionOcs resolucion =
                new ec.mdd.validacionocs.dominio.ResolucionOcs(
                        "RPC-SO-12-No.123-2026",
                        java.time.LocalDate.ofInstant(AHORA, ProcesoAprobacion.ZONA),
                        "b".repeat(64),
                        "resolucion.pdf",
                        2048);

        repositorio.guardar(
                enOcs,
                // En las etapas de esta prueba, EN_OCS es del VICERRECTOR.
                enOcs.registrarResolucion(
                        new Solicitante("secretaria.demo", Set.of("VICERRECTOR"), Optional.empty()),
                        resolucion,
                        AHORA.plusSeconds(120)));

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.APROBADO);
        assertThat(leido.resolucion())
                .get()
                .satisfies(
                        una -> {
                            assertThat(una.quien()).isEqualTo("secretaria.demo");
                            assertThat(una.resolucion()).contains(resolucion);
                        });
    }

    // F15-H01, FR-010: dos registros a la vez; el segundo espera el bloqueo y encuentra APROBADO.
    @Test
    void dadosDosRegistrosDeLaResolucionALaVez_cuandoSeGuardan_entoncesQuedaUnaSola()
            throws Exception {
        String periodo = enOcs();
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Throwable> rechazos =
                java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        try {
            List<Future<?>> tareas = new java.util.ArrayList<>();
            for (String numero : List.of("RPC-SO-12-No.123-2026", "RPC-SO-12-No.124-2026")) {
                tareas.add(
                        hilos.submit(
                                () -> {
                                    esperar(salida);
                                    try {
                                        registrarEnUnaTransaccion(periodo, numero);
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

        assertThat(rechazos)
                .singleElement()
                .isInstanceOf(ec.mdd.validacionocs.dominio.EtapaNoAdmiteResolucion.class);
        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.APROBADO);
        assertThat(leido.transiciones()).filteredOn(una -> una.resolucion().isPresent()).hasSize(1);
    }

    // F18-H01, FR-004: dos publicaciones a la vez; la segunda espera el bloqueo y encuentra
    // PUBLICADO.
    @Test
    void dadasDosPublicacionesALaVez_cuandoSeGuardan_entoncesQuedaUnaSola() throws Exception {
        String periodo = enOcs();
        registrarEnUnaTransaccion(periodo, "RPC-SO-12-No.123-2026");
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Throwable> rechazos =
                java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        try {
            List<Future<?>> tareas = new java.util.ArrayList<>();
            for (int i = 0; i < 2; i++) {
                tareas.add(
                        hilos.submit(
                                () -> {
                                    esperar(salida);
                                    try {
                                        publicarEnUnaTransaccion(periodo);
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

        assertThat(rechazos)
                .singleElement()
                .isInstanceOf(ec.mdd.validacionocs.dominio.EtapaNoAdmitePublicacion.class);
        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.PUBLICADO);
        assertThat(leido.transiciones())
                .filteredOn(una -> una.hacia() == TipoDeEtapa.PUBLICADO)
                .hasSize(1);
        assertThat(leido.publicacion()).isPresent();
    }

    // Como PublicarDistributivoServicio: el proceso bloqueado, el agregado decide y se guarda.
    private static void publicarEnUnaTransaccion(String periodo) {
        transaccion.executeWithoutResult(
                estado -> {
                    ProcesoAprobacion bloqueado = repositorio.bloquear(periodo).orElseThrow();
                    pausa();
                    repositorio.guardar(
                            bloqueado,
                            bloqueado.publicar(
                                    // En las etapas de esta prueba, APROBADO es del VICERRECTOR.
                                    new Solicitante(
                                            "secretaria.demo",
                                            Set.of("VICERRECTOR"),
                                            Optional.empty()),
                                    AHORA.plusSeconds(180)));
                });
    }

    // F18-H02: la reforma se guarda con su motivo y se lee igual; la publicada sigue vigente.
    @Test
    void dadaUnaReforma_cuandoSeGuarda_entoncesSeLeeConSuMotivoYLaPublicadaVigente() {
        String periodo = publicado();
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();
        Transicion publicacion = proceso.publicacion().orElseThrow();

        List<Transicion> nuevas =
                proceso.iniciarReforma(
                        VICERRECTOR_EN_REVISION, MOTIVO, 2, "e".repeat(64), AHORA.plusSeconds(300));
        repositorio.guardar(proceso, nuevas);

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(leido.reformaEnCurso()).contains(nuevas.getFirst());
        assertThat(leido.reformaEnCurso().orElseThrow().reforma())
                .contains(new ec.mdd.validacionocs.dominio.Reforma(1, MOTIVO));
        assertThat(leido.publicacion()).contains(publicacion);
    }

    // F18-H02, FR-008: dos reformas a la vez; la segunda espera el bloqueo y encuentra la etapa
    // de llegada.
    @Test
    void dadasDosReformasALaVez_cuandoSeGuardan_entoncesQuedaUnaSola() throws Exception {
        String periodo = publicado();
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        List<Throwable> rechazos =
                java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        try {
            List<Future<?>> tareas = new java.util.ArrayList<>();
            for (int i = 0; i < 2; i++) {
                tareas.add(
                        hilos.submit(
                                () -> {
                                    esperar(salida);
                                    try {
                                        reformarEnUnaTransaccion(periodo);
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

        assertThat(rechazos)
                .singleElement()
                .isInstanceOf(ec.mdd.validacionocs.dominio.EtapaNoAdmiteReforma.class);
        assertThat(repositorio.de(periodo).orElseThrow().transiciones())
                .filteredOn(
                        una -> una.tipo() == ec.mdd.validacionocs.dominio.TipoDeTransicion.REFORMA)
                .hasSize(1);
    }

    // F11-H02, D-129: la devolución desde la revisión se guarda con su observación y se lee igual.
    @Test
    void dadaUnaDevolucionDesdeLaRevision_cuandoSeGuarda_entoncesSeLeeConSuObservacion() {
        String periodo = periodo();
        repositorio.crear(
                ProcesoAprobacion.de(
                        periodo,
                        etapas().stream()
                                .map(
                                        una ->
                                                una.tipo() == TipoDeEtapa.EN_REVISION_VRA
                                                        ? new EtapaDelProceso(
                                                                una.tipo(),
                                                                true,
                                                                una.nombre(),
                                                                una.rol(),
                                                                true)
                                                        : una)
                                .toList(),
                        TipoDeEtapa.EN_REVISION_VRA,
                        CREADO,
                        java.util.Map.of("DS", EstadoDeEnvio.ENVIADO),
                        List.of()),
                AHORA);
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();

        List<Transicion> nuevas =
                proceso.devolverDeRevision(
                        VICERRECTOR_EN_REVISION, MOTIVO, 1, HASH, AHORA.plusSeconds(60));
        repositorio.guardar(proceso, nuevas);

        ProcesoAprobacion leido = repositorio.de(periodo).orElseThrow();
        assertThat(leido.estado()).isEqualTo(TipoDeEtapa.EN_CONSOLIDACION);
        assertThat(leido.devolucionDeRevisionVigente()).contains(nuevas.getFirst());
        assertThat(leido.devolucionDeRevisionVigente().orElseThrow().observacionDeRevision())
                .contains(MOTIVO);
    }

    // En las etapas de esta prueba, EN_REVISION_VRA es del VICERRECTOR.
    private static final Solicitante VICERRECTOR_EN_REVISION =
            new Solicitante("vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty());
    private static final ec.mdd.validacionocs.dominio.Observacion MOTIVO =
            new ec.mdd.validacionocs.dominio.Observacion(
                    "Cambia el docente de Software por una licencia.");

    private String publicado() {
        String periodo = enOcs();
        registrarEnUnaTransaccion(periodo, "RPC-SO-12-No.123-2026");
        publicarEnUnaTransaccion(periodo);
        return periodo;
    }

    // Como IniciarReformaServicio: el proceso bloqueado, el agregado decide y se guarda.
    private static void reformarEnUnaTransaccion(String periodo) {
        transaccion.executeWithoutResult(
                estado -> {
                    ProcesoAprobacion bloqueado = repositorio.bloquear(periodo).orElseThrow();
                    pausa();
                    repositorio.guardar(
                            bloqueado,
                            bloqueado.iniciarReforma(
                                    VICERRECTOR_EN_REVISION,
                                    MOTIVO,
                                    2,
                                    "e".repeat(64),
                                    AHORA.plusSeconds(300)));
                });
    }

    private String enOcs() {
        String periodo = periodo();
        repositorio.crear(
                ProcesoAprobacion.de(
                        periodo,
                        etapas(),
                        TipoDeEtapa.EN_REVISION_VRA,
                        CREADO,
                        java.util.Map.of("DS", EstadoDeEnvio.ENVIADO),
                        List.of()),
                AHORA);
        ProcesoAprobacion proceso = repositorio.de(periodo).orElseThrow();
        repositorio.guardar(
                proceso,
                proceso.aprobarContenido(
                        new Solicitante(
                                "vicerrectorado.demo", Set.of("VICERRECTOR"), Optional.empty()),
                        1,
                        HASH,
                        AHORA));
        ProcesoAprobacion enFirma = repositorio.de(periodo).orElseThrow();
        repositorio.guardar(enFirma, enFirma.completarFirmas(1, AHORA.plusSeconds(60)));
        return periodo;
    }

    // Como RegistrarResolucionServicio: el proceso bloqueado, el agregado decide y se guarda.
    private static void registrarEnUnaTransaccion(String periodo, String numero) {
        transaccion.executeWithoutResult(
                estado -> {
                    ProcesoAprobacion bloqueado = repositorio.bloquear(periodo).orElseThrow();
                    pausa();
                    repositorio.guardar(
                            bloqueado,
                            bloqueado.registrarResolucion(
                                    // En las etapas de esta prueba, EN_OCS es del VICERRECTOR.
                                    new Solicitante(
                                            "secretaria.demo",
                                            Set.of("VICERRECTOR"),
                                            Optional.empty()),
                                    new ec.mdd.validacionocs.dominio.ResolucionOcs(
                                            numero,
                                            java.time.LocalDate.ofInstant(
                                                    AHORA, ProcesoAprobacion.ZONA),
                                            "b".repeat(64),
                                            "resolucion.pdf",
                                            2048),
                                    AHORA.plusSeconds(120)));
                });
    }

    private static void pausa() {
        try {
            Thread.sleep(300);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(error);
        }
    }

    private static void esperar(CountDownLatch salida) {
        try {
            salida.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // F12-H03: la revisión diaria de plazos recorre los procesos que no están en PUBLICADO.
    @Test
    void dadosProcesosEnCursoYPublicados_cuandoSePidenLosEnCurso_entoncesNoEstanLosPublicados() {
        String enCurso = periodo();
        String publicado = periodo();
        repositorio.crear(nuevo(enCurso, "DS"), AHORA);
        repositorio.crear(nuevo(publicado, "DS"), AHORA);
        jdbc.sql(
                        "update validacionocs.proceso_aprobacion set estado = 'PUBLICADO'"
                                + " where periodo = :periodo")
                .param("periodo", publicado)
                .update();

        assertThat(repositorio.enCurso()).contains(enCurso).doesNotContain(publicado);
    }

    // F20-H01: Reporting lee los periodos con una transición a PUBLICADO, aunque una reforma los
    // haya devuelto a consolidación.
    @Test
    void dadosProcesosConYSinPublicacion_cuandoSePidenLosPublicados_entoncesSoloLosQueTienenUna() {
        String publicado = periodo();
        String sinPublicar = periodo();
        repositorio.crear(nuevo(publicado, "DS"), AHORA);
        repositorio.crear(nuevo(sinPublicar, "DS"), AHORA);
        jdbc.sql(
                        "insert into validacionocs.transicion (id, periodo, tipo, desde, hacia,"
                                + " version, hash, quien, momento) values (gen_random_uuid(),"
                                + " :periodo, 'PASO_DE_ETAPA', 'APROBADO', 'PUBLICADO', 1,"
                                + " repeat('d', 64), 'secretaria.demo', now())")
                .param("periodo", publicado)
                .update();

        assertThat(repositorio.conPublicacion()).contains(publicado).doesNotContain(sinPublicar);
    }

    private static ProcesoAprobacion nuevo(String periodo, String... carreras) {
        return ProcesoAprobacion.nuevo(periodo, etapas(), CREADO, List.of(carreras));
    }

    private static List<EtapaDelProceso> etapas() {
        return Arrays.stream(TipoDeEtapa.values())
                .map(
                        tipo ->
                                new EtapaDelProceso(
                                        tipo,
                                        tipo != TipoDeEtapa.BORRADOR_UNIDADES
                                                && tipo != TipoDeEtapa.REMITIDO_ZONAL,
                                        "Nombre de " + tipo,
                                        tipo == TipoDeEtapa.BORRADOR_CARRERA
                                                ? "COORDINADOR_CARRERA"
                                                : "VICERRECTOR",
                                        // Distinto por etapa, para ver que se guarda (F12-H05).
                                        tipo == TipoDeEtapa.EN_CONSOLIDACION))
                .toList();
    }

    private static String periodo() {
        return "P-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
