package ec.mdd.firma.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** El envío del parcial del que se genera un PDF (F09-H01, data-model.md). */
class EnvioDelParcialTest {

    private static final UUID ENVIO = UUID.fromString("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
    private static final String HASH = "a".repeat(64);
    private static final Instant CUANDO = Instant.parse("2026-12-04T15:32:10Z");

    @Test
    void dadosTodosLosDatos_cuandoSeCrea_entoncesLosConserva() {
        EnvioDelParcial envio =
                new EnvioDelParcial(ENVIO, "2026-I", "ISW", 2, HASH, "coordinacion.demo", CUANDO);

        assertThat(envio.envio()).isEqualTo(ENVIO);
        assertThat(envio.carrera()).isEqualTo("ISW");
        assertThat(envio.version()).isEqualTo(2);
        assertThat(envio.hashParcial()).isEqualTo(HASH);
    }

    @Test
    void dadoUnDatoNulo_cuandoSeCrea_entoncesSeRechaza() {
        assertThatThrownBy(
                        () -> new EnvioDelParcial(null, "2026-I", "ISW", 1, HASH, "quien", CUANDO))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EnvioDelParcial(ENVIO, "2026-I", null, 1, HASH, "q", CUANDO))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EnvioDelParcial(ENVIO, "2026-I", "ISW", 1, HASH, "q", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void dadoUnHashQueNoEsDe64HexadecimalesEnMinusculas_cuandoSeCrea_entoncesSeRechaza() {
        assertThatThrownBy(
                        () ->
                                new EnvioDelParcial(
                                        ENVIO, "2026-I", "ISW", 1, "A".repeat(64), "q", CUANDO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new EnvioDelParcial(
                                        ENVIO, "2026-I", "ISW", 1, "a".repeat(63), "q", CUANDO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadaUnaVersionMenorQueUno_cuandoSeCrea_entoncesSeRechaza() {
        assertThatThrownBy(() -> new EnvioDelParcial(ENVIO, "2026-I", "ISW", 0, HASH, "q", CUANDO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
