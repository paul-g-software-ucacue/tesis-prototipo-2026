package ec.mdd.firma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.firma.infraestructura.FirmaFlywayConfig;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Las tablas del PDF del parcial (F09-H01, V8, data-model.md), migradas por un rol del proceso que
 * no es superusuario, como en producción: sus restricciones y que el PDF registrado no se cambia ni
 * se borra (principio VII).
 */
class PdfDelParcialEsquemaIntegrationTest {

    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.7-alpine");
    private static final String ROL = "distributivo_prueba";
    private static final String CLAVE = "clave-de-prueba";
    private static final String HASH = "a".repeat(64);
    private static final String SHA = "b".repeat(64);

    private static JdbcClient comoProceso;

    @BeforeAll
    static void migrar() {
        POSTGRES.start();
        DataSource superusuario =
                new DriverManagerDataSource(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcClient comoSuperusuario = JdbcClient.create(superusuario);
        comoSuperusuario.sql("create role " + ROL + " login password '" + CLAVE + "'").update();
        comoSuperusuario.sql("create schema firma authorization " + ROL).update();
        DataSource proceso = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), ROL, CLAVE);
        new FirmaFlywayConfig().flywayFirma(proceso).migrate();
        comoProceso = JdbcClient.create(proceso);
    }

    @AfterAll
    static void detener() {
        POSTGRES.stop();
    }

    @Test
    void dadaUnaGeneracionYSuPdf_cuandoSeRegistran_entoncesQuedaUnoPorEnvio() {
        UUID envio = UUID.randomUUID();
        generacion(envio, "ISW", HASH, "GENERADA", null);
        pdf(envio);

        assertThat(
                        comoProceso
                                .sql("select count(*) from firma.pdf_parcial where envio = :envio")
                                .param("envio", envio)
                                .query(Integer.class)
                                .single())
                .isEqualTo(1);
        assertThatThrownBy(() -> pdf(envio)).isInstanceOf(DataAccessException.class);
    }

    @Test
    void dadoUnPdfSinSuGeneracion_cuandoSeRegistra_entoncesSeRechaza() {
        assertThatThrownBy(() -> pdf(UUID.randomUUID())).isInstanceOf(DataAccessException.class);
    }

    @Test
    void dadoUnPdfRegistrado_cuandoElProcesoLoCambiaOLoBorra_entoncesSeRechaza() {
        UUID envio = UUID.randomUUID();
        generacion(envio, "ISW", HASH, "GENERADA", null);
        pdf(envio);

        assertThatThrownBy(
                        () ->
                                comoProceso
                                        .sql(
                                                "update firma.pdf_parcial set archivo = 'otro'"
                                                        + " where envio = :envio")
                                        .param("envio", envio)
                                        .update())
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(
                        () ->
                                comoProceso
                                        .sql("delete from firma.pdf_parcial where envio = :envio")
                                        .param("envio", envio)
                                        .update())
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void dadaUnaGeneracionFallida_cuandoNoTieneMotivo_entoncesSeRechaza() {
        assertThatThrownBy(() -> generacion(UUID.randomUUID(), "ISW", HASH, "FALLIDA", null))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(
                        () -> generacion(UUID.randomUUID(), "ISW", HASH, "GENERADA", "Sin motivo."))
                .isInstanceOf(DataAccessException.class);
        generacion(UUID.randomUUID(), "ISW", HASH, "FALLIDA", "Datos no respondió.");
    }

    @Test
    void dadoUnEstadoUnHashOUnaCarreraInvalidos_cuandoSeGuardan_entoncesSeRechazan() {
        assertThatThrownBy(() -> generacion(UUID.randomUUID(), "ISW", HASH, "OTRO", null))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> generacion(UUID.randomUUID(), "ISW", "XYZ", "EN_CURSO", null))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> generacion(UUID.randomUUID(), "isw", HASH, "EN_CURSO", null))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void dadaUnaGeneracion_cuandoElProcesoCambiaSuEstado_entoncesSeAcepta() {
        UUID envio = UUID.randomUUID();
        generacion(envio, "ISW", HASH, "EN_CURSO", null);

        int cambiadas =
                comoProceso
                        .sql(
                                "update firma.generacion_pdf_parcial set estado = 'FALLIDA',"
                                        + " motivo = 'Datos no respondió.' where envio = :envio")
                        .param("envio", envio)
                        .update();

        assertThat(cambiadas).isEqualTo(1);
    }

    private static void generacion(
            UUID envio, String carrera, String hash, String estado, String motivo) {
        comoProceso
                .sql(
                        "insert into firma.generacion_pdf_parcial (envio, periodo, carrera,"
                                + " version, hash_parcial, enviado_por, enviado_en, estado, motivo,"
                                + " pedida_por, actualizada_en) values (:envio, '2026-I', :carrera,"
                                + " 1, :hash, 'coordinacion.demo', now(), :estado, :motivo,"
                                + " 'coordinacion.demo', now())")
                .param("envio", envio)
                .param("carrera", carrera)
                .param("hash", hash)
                .param("estado", estado)
                .param("motivo", motivo)
                .update();
    }

    private static void pdf(UUID envio) {
        comoProceso
                .sql(
                        "insert into firma.pdf_parcial (envio, periodo, carrera, version,"
                                + " hash_parcial, sha256, archivo, tamano, paginas, generado_en)"
                                + " values (:envio, '2026-I', 'ISW', 1, :hash, :sha, :archivo,"
                                + " 1024, 2, now())")
                .param("envio", envio)
                .param("hash", HASH)
                .param("sha", SHA)
                .param("archivo", "documentos/" + SHA + ".pdf")
                .update();
    }
}
