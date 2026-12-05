package ec.mdd.firma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.firma.adaptadores.salida.RepositorioPdfsDelParcialJdbc;
import ec.mdd.firma.dominio.EnvioDelParcial;
import ec.mdd.firma.dominio.EstadoDeGeneracion;
import ec.mdd.firma.dominio.GeneracionDelPdfDelParcial;
import ec.mdd.firma.dominio.PdfDelParcial;
import ec.mdd.firma.infraestructura.FirmaFlywayConfig;
import ec.mdd.firma.puertos.salida.RepositorioPdfsDelParcial.Fila;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
 * Las generaciones y los PDF del parcial contra PostgreSQL (F09-H01, V8): crear si no existe,
 * bloquear, guardar, registrar una vez, la lista del periodo y dos generaciones del mismo envío a
 * la vez.
 */
class RepositorioPdfsDelParcialIntegrationTest {

    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.7-alpine");
    private static final String ROL = "distributivo_prueba";
    private static final String CLAVE = "clave-de-prueba";
    private static final String HASH = "a".repeat(64);
    private static final String SHA = "b".repeat(64);
    private static final Instant AHORA = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    private static RepositorioPdfsDelParcialJdbc repositorio;
    private static TransactionTemplate transaccion;

    @BeforeAll
    static void migrar() {
        POSTGRES.start();
        JdbcClient comoSuperusuario =
                JdbcClient.create(
                        new DriverManagerDataSource(
                                POSTGRES.getJdbcUrl(),
                                POSTGRES.getUsername(),
                                POSTGRES.getPassword()));
        comoSuperusuario.sql("create role " + ROL + " login password '" + CLAVE + "'").update();
        comoSuperusuario.sql("create schema firma authorization " + ROL).update();
        DataSource proceso = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), ROL, CLAVE);
        new FirmaFlywayConfig().flywayFirma(proceso).migrate();
        repositorio = new RepositorioPdfsDelParcialJdbc(JdbcClient.create(proceso));
        transaccion = new TransactionTemplate(new DataSourceTransactionManager(proceso));
    }

    @AfterAll
    static void detener() {
        POSTGRES.stop();
    }

    @Test
    void dadaUnaGeneracion_cuandoSeCreaDosVeces_entoncesQuedaLaPrimera() {
        EnvioDelParcial envio = envio("2026-I", "TDS", AHORA);
        repositorio.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(envio, AHORA));
        GeneracionDelPdfDelParcial fallida =
                repositorio.de(envio.envio()).orElseThrow().generacion();
        fallida.fallar("Datos no respondió", AHORA);
        repositorio.guardar(fallida);

        repositorio.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(envio, AHORA));

        GeneracionDelPdfDelParcial leida = repositorio.de(envio.envio()).orElseThrow().generacion();
        assertThat(leida.estado()).isEqualTo(EstadoDeGeneracion.FALLIDA);
        assertThat(leida.motivo()).contains("Datos no respondió");
        assertThat(leida.envio()).isEqualTo(envio);
    }

    @Test
    void dadaUnaGeneracionConSuPdf_cuandoSeLee_entoncesTraeElPdfConLosDatosDelEnvio() {
        EnvioDelParcial envio = envio("2026-I", "TDS", AHORA);
        repositorio.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(envio, AHORA));
        PdfDelParcial pdf = pdf(envio.envio());

        repositorio.registrar(pdf);

        Fila fila = repositorio.de(envio.envio()).orElseThrow();
        assertThat(fila.pdf()).contains(pdf);
        assertThatThrownBy(() -> repositorio.registrar(pdf)).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> repositorio.registrar(pdf(UUID.randomUUID())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void dadosEnviosDeDosCarreras_cuandoSeListaElPeriodo_entoncesPorCarreraYDelMasReciente() {
        String periodo = "LISTA-1";
        EnvioDelParcial viejo = envio(periodo, "TDS", AHORA.minusSeconds(3600));
        EnvioDelParcial nuevo = envio(periodo, "TDS", AHORA);
        EnvioDelParcial otra = envio(periodo, "ISW", AHORA);
        for (EnvioDelParcial uno : List.of(viejo, nuevo, otra)) {
            repositorio.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(uno, AHORA));
        }
        repositorio.crearSiNoExiste(
                GeneracionDelPdfDelParcial.nueva(envio("OTRO-1", "TDS", AHORA), AHORA));

        assertThat(repositorio.delPeriodo(periodo, Optional.empty()))
                .extracting(fila -> fila.generacion().envio())
                .containsExactly(otra, nuevo, viejo);
        assertThat(repositorio.delPeriodo(periodo, Optional.of("TDS")))
                .extracting(fila -> fila.generacion().envio())
                .containsExactly(nuevo, viejo);
        assertThat(repositorio.delPeriodo("VACIO-1", Optional.empty())).isEmpty();
    }

    @Test
    void dadasDosGeneracionesDelMismoEnvio_cuandoBloqueanALaVez_entoncesSoloUnaRegistra()
            throws Exception {
        EnvioDelParcial envio = envio("2026-I", "TDS", AHORA);
        CountDownLatch listos = new CountDownLatch(2);
        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> resultados = new ArrayList<>();
            for (int vez = 0; vez < 2; vez++) {
                resultados.add(
                        hilos.submit(
                                () -> {
                                    listos.countDown();
                                    listos.await(5, TimeUnit.SECONDS);
                                    return transaccion.execute(estado -> registrarSiFalta(envio));
                                }));
            }
            int registraron = 0;
            for (Future<Boolean> resultado : resultados) {
                registraron += resultado.get(30, TimeUnit.SECONDS) ? 1 : 0;
            }
            assertThat(registraron).isEqualTo(1);
        } finally {
            hilos.shutdownNow();
        }
        assertThat(repositorio.de(envio.envio()).orElseThrow().generacion().estado())
                .isEqualTo(EstadoDeGeneracion.GENERADA);
    }

    // Los pasos 1 y 3 del servicio juntos: crear, bloquear y registrar si no está GENERADA.
    private static boolean registrarSiFalta(EnvioDelParcial envio) {
        repositorio.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(envio, AHORA));
        GeneracionDelPdfDelParcial bloqueada = repositorio.bloquear(envio.envio()).orElseThrow();
        if (bloqueada.estado() == EstadoDeGeneracion.GENERADA) {
            return false;
        }
        repositorio.registrar(pdf(envio.envio()));
        bloqueada.completar(AHORA);
        repositorio.guardar(bloqueada);
        return true;
    }

    private static EnvioDelParcial envio(String periodo, String carrera, Instant cuando) {
        return new EnvioDelParcial(
                UUID.randomUUID(), periodo, carrera, 1, HASH, "coordinacion.demo", cuando);
    }

    private static PdfDelParcial pdf(UUID envio) {
        return new PdfDelParcial(envio, SHA, "documentos/" + SHA + ".pdf", 1234, 2, AHORA);
    }
}
