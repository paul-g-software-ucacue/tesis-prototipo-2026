package ec.mdd.dashboard.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** La carga docente del tablero (D-134): la carga o su aviso, nunca las dos. */
class CargaDocenteDelTableroTest {

    private static final Instant AHORA = Instant.parse("2026-12-06T15:00:00Z");
    private static final CargaDocente CARGA =
            new CargaDocente(
                    2,
                    List.of(
                            new CargaDeDocente(
                                    "PEREZ ANA",
                                    Optional.of(
                                            new CargaDeDocente.Contrato(
                                                    "TC",
                                                    40,
                                                    new BigDecimal("40"),
                                                    new BigDecimal("4"),
                                                    BigDecimal.ZERO,
                                                    "TDS")),
                                    List.of(new HorasEnCarrera("TDS", new BigDecimal("20"))),
                                    new BigDecimal("36"),
                                    new BigDecimal("16"))));

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeArma_entoncesNiCargaNiAviso() {
        CargaDocenteDelTablero vacia = CargaDocenteDelTablero.sinDistributivo("2026-II", AHORA);

        assertThat(vacia.creado()).isFalse();
        assertThat(vacia.carga()).isEmpty();
        assertThat(vacia.seccionesSinCargar()).isEmpty();
        assertThatThrownBy(
                        () ->
                                new CargaDocenteDelTablero(
                                        "2026-II", AHORA, false, Optional.of(CARGA), Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadaLaCargaSinCargar_cuandoSeArma_entoncesNoTieneDatos() {
        CargaDocenteDelTablero sinCargar =
                new CargaDocenteDelTablero(
                        "2026-I", AHORA, true, Optional.empty(), Set.of(SeccionDeLaCarga.CARGA));

        assertThat(sinCargar.seccionesSinCargar()).containsExactly(SeccionDeLaCarga.CARGA);
        assertThatThrownBy(
                        () ->
                                new CargaDocenteDelTablero(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        Optional.of(CARGA),
                                        Set.of(SeccionDeLaCarga.CARGA)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new CargaDocenteDelTablero(
                                        "2026-I", AHORA, true, Optional.empty(), Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadasHorasInvalidas_cuandoSeArma_entoncesFalla() {
        assertThatThrownBy(() -> new HorasEnCarrera("TDS", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CargaDocente(0, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
