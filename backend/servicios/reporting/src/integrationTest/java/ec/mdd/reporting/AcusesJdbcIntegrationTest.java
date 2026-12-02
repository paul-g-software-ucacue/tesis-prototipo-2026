package ec.mdd.reporting;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.reporting.adaptadores.salida.AcusesJdbc;
import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.infraestructura.ReportingFlywayConfig;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Los acuses en PostgreSQL real (F21-H02, D-123, principio VII): uno por docente, periodo y versión
 * aunque dos pedidos lleguen a la vez, y no se modifican ni se borran.
 */
class AcusesJdbcIntegrationTest {

    private static final Instant MOMENTO = Instant.parse("2026-12-01T15:00:00Z");
    private static final String HASH = "a".repeat(64);

    private static PostgreSQLContainer postgres;
    private static JdbcClient jdbc;
    private static AcusesJdbc acuses;

    @BeforeAll
    static void levantar() {
        postgres = new PostgreSQLContainer("postgres:18.7-alpine");
        postgres.start();
        DataSource dataSource =
                new DriverManagerDataSource(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        new ReportingFlywayConfig().flywayReporting(dataSource).migrate();
        jdbc = JdbcClient.create(dataSource);
        acuses = new AcusesJdbc(jdbc);
    }

    @AfterAll
    static void apagar() {
        postgres.stop();
    }

    private static Acuse acuse(
            String periodo, int version, String identificacion, Instant momento) {
        return new Acuse(
                UUID.randomUUID(), periodo, version, HASH, identificacion, "docente.demo", momento);
    }

    @Test
    void dadoUnAcuse_cuandoSeGuardaDosVeces_entoncesQuedaElPrimeroYElSegundoLoDevuelve() {
        Acuse primero = acuse("2026-A", 1, "0109990341", MOMENTO);
        Acuse segundo = acuse("2026-A", 1, "0109990341", MOMENTO.plusSeconds(30));

        assertThat(acuses.guardarSiNoExiste(primero)).isEmpty();
        assertThat(acuses.guardarSiNoExiste(segundo)).contains(primero);
        assertThat(acuses.delPeriodo("2026-A")).containsExactly(primero);
    }

    @Test
    void dadaOtraVersionDelMismoDocente_cuandoSeGuarda_entoncesQuedanLasDos() {
        Acuse dela1 = acuse("2026-B", 1, "0109990341", MOMENTO);
        Acuse dela2 = acuse("2026-B", 2, "0109990341", MOMENTO.plusSeconds(60));
        Acuse deOtro = acuse("2026-B", 2, "0109990010", MOMENTO);

        acuses.guardarSiNoExiste(dela1);
        acuses.guardarSiNoExiste(dela2);
        acuses.guardarSiNoExiste(deOtro);

        assertThat(acuses.delDocente("2026-B", "0109990341")).containsExactly(dela2, dela1);
        assertThat(acuses.delPeriodo("2026-B")).containsExactlyInAnyOrder(dela1, dela2, deOtro);
        assertThat(acuses.delPeriodo("2026-Z")).isEmpty();
    }

    @Test
    void dadosDosPedidosALaVez_cuandoSeGuardan_entoncesUnaSolaFilaYUnoRecibeElExistente() {
        CountDownLatch salida = new CountDownLatch(1);
        List<CompletableFuture<Optional<Acuse>>> guardados =
                List.of(0, 1).stream()
                        .map(
                                segundos ->
                                        CompletableFuture.supplyAsync(
                                                () -> {
                                                    try {
                                                        salida.await();
                                                    } catch (InterruptedException interrumpido) {
                                                        Thread.currentThread().interrupt();
                                                    }
                                                    return acuses.guardarSiNoExiste(
                                                            acuse(
                                                                    "2026-C",
                                                                    1,
                                                                    "0109990341",
                                                                    MOMENTO.plusSeconds(segundos)));
                                                }))
                        .toList();

        salida.countDown();
        List<Optional<Acuse>> resultados = guardados.stream().map(CompletableFuture::join).toList();

        assertThat(acuses.delPeriodo("2026-C")).hasSize(1);
        assertThat(resultados).filteredOn(Optional::isPresent).hasSize(1);
        assertThat(resultados.stream().flatMap(Optional::stream).findFirst())
                .contains(acuses.delPeriodo("2026-C").getFirst());
    }

    @Test
    void dadoUnAcuseGuardado_cuandoSeModificaOSeBorra_entoncesLaBaseLoRechaza() {
        acuses.guardarSiNoExiste(acuse("2026-D", 1, "0109990341", MOMENTO));

        assertThatThrownBy(() -> jdbc.sql("UPDATE reporting.acuse SET version = 2").update())
                .rootCause()
                .hasMessageContaining("no se puede modificar ni borrar");
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM reporting.acuse").update())
                .rootCause()
                .hasMessageContaining("no se puede modificar ni borrar");
        assertThat(acuses.delPeriodo("2026-D"))
                .singleElement()
                .extracting(Acuse::version)
                .isEqualTo(1);
    }
}
