package ec.mdd.firma.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** El estado de la generación del PDF de un envío del parcial (F09-H01, data-model.md). */
class GeneracionDelPdfDelParcialTest {

    private static final Instant ANTES = Instant.parse("2026-12-04T15:32:10Z");
    private static final Instant AHORA = Instant.parse("2026-12-04T15:40:00Z");
    private static final EnvioDelParcial ENVIO =
            new EnvioDelParcial(
                    UUID.randomUUID(), "2026-I", "ISW", 1, "a".repeat(64), "coord", ANTES);

    @Test
    void dadoUnEnvioNuevo_cuandoSeCreaSuGeneracion_entoncesEstaEnCursoANombreDeQuienEnvio() {
        GeneracionDelPdfDelParcial generacion = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);

        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.EN_CURSO);
        assertThat(generacion.motivo()).isEmpty();
        assertThat(generacion.pedidaPor()).isEqualTo("coord");
        assertThat(generacion.envio()).isEqualTo(ENVIO);
    }

    @Test
    void dadaUnaGeneracionEnCursoDeUnaCaida_cuandoSeVuelveAPreparar_entoncesEmpiezaOtraVez() {
        GeneracionDelPdfDelParcial generacion = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);

        assertThat(generacion.puedeEmpezar()).isTrue();
        assertThat(generacion.iniciar("coord", AHORA)).isTrue();
        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.EN_CURSO);
        assertThat(generacion.actualizadaEn()).isEqualTo(AHORA);
    }

    @Test
    void dadaUnaGeneracionFallida_cuandoSeVuelveAEmpezar_entoncesQuedaEnCursoSinMotivo() {
        GeneracionDelPdfDelParcial generacion = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);
        generacion.fallar("Datos no respondió.", ANTES);

        assertThat(generacion.puedeEmpezar()).isTrue();
        assertThat(generacion.iniciar("otra.coord", AHORA)).isTrue();
        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.EN_CURSO);
        assertThat(generacion.motivo()).isEmpty();
        assertThat(generacion.pedidaPor()).isEqualTo("otra.coord");
    }

    @Test
    void dadaUnaGeneracionGenerada_cuandoSePideEmpezar_entoncesNoCambiaNada() {
        GeneracionDelPdfDelParcial generacion = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);
        generacion.completar(ANTES);

        assertThat(generacion.puedeEmpezar()).isFalse();
        assertThat(generacion.iniciar("coord", AHORA)).isFalse();
        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.GENERADA);
        assertThat(generacion.actualizadaEn()).isEqualTo(ANTES);
    }

    @Test
    void dadoCadaEstado_cuandoSePreguntaSiSeReintenta_entoncesSoloConFallida() {
        GeneracionDelPdfDelParcial enCurso = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);
        GeneracionDelPdfDelParcial fallida = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);
        fallida.fallar("Datos no respondió.", ANTES);
        GeneracionDelPdfDelParcial generada = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);
        generada.completar(ANTES);

        assertThat(enCurso.puedeReintentar()).isFalse();
        assertThat(fallida.puedeReintentar()).isTrue();
        assertThat(generada.puedeReintentar()).isFalse();
    }

    @Test
    void dadaUnaGeneracionEnCurso_cuandoFallaConUnMotivoLargo_entoncesSeCortaA200Caracteres() {
        GeneracionDelPdfDelParcial generacion = GeneracionDelPdfDelParcial.nueva(ENVIO, ANTES);

        generacion.fallar("x".repeat(500), AHORA);

        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.FALLIDA);
        assertThat(generacion.motivo().orElseThrow()).hasSize(200).endsWith("…");
    }

    @Test
    void dadoUnEstadoGuardado_cuandoNoCuadraConElMotivo_entoncesSeRechaza() {
        assertThatThrownBy(
                        () ->
                                GeneracionDelPdfDelParcial.de(
                                        ENVIO,
                                        EstadoDeGeneracion.FALLIDA,
                                        Optional.empty(),
                                        "coord",
                                        ANTES))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                GeneracionDelPdfDelParcial.de(
                                        ENVIO,
                                        EstadoDeGeneracion.GENERADA,
                                        Optional.of("motivo"),
                                        "coord",
                                        ANTES))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
