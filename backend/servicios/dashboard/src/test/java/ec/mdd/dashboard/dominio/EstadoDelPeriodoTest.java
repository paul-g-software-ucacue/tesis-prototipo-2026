package ec.mdd.dashboard.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Las invariantes del estado del periodo (F02-H03, D-130, data-model). */
class EstadoDelPeriodoTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T16:40:00Z");

    private static DistributivoDelPeriodo distributivo() {
        return new DistributivoDelPeriodo(
                "PUBLICADO",
                "Publicado",
                1,
                Optional.empty(),
                List.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeArma_entoncesNoTieneSecciones() {
        EstadoDelPeriodo estado = EstadoDelPeriodo.sinDistributivo("2026-I", AHORA);

        assertThat(estado.creado()).isFalse();
        assertThat(estado.distributivo()).isEmpty();
        assertThat(estado.firmas()).isEmpty();
        assertThat(estado.inconsistencias()).isEmpty();
        assertThat(estado.seccionesSinCargar()).isEmpty();
        assertThat(estado.consultadoEn()).isEqualTo(AHORA);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoTraeSeccionesOFallas_entoncesEsInvalido() {
        assertThatThrownBy(
                        () ->
                                new EstadoDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        false,
                                        Optional.of(distributivo()),
                                        Optional.empty(),
                                        Optional.empty(),
                                        Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new EstadoDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        false,
                                        Optional.empty(),
                                        Optional.empty(),
                                        Optional.empty(),
                                        Set.of(Seccion.FIRMAS)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadaUnaSeccionConDatos_cuandoTambienEstaSinCargar_entoncesEsInvalido() {
        assertThatThrownBy(
                        () ->
                                new EstadoDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        Optional.of(distributivo()),
                                        Optional.empty(),
                                        Optional.empty(),
                                        Set.of(Seccion.FLUJO)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new EstadoDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        Optional.empty(),
                                        Optional.empty(),
                                        Optional.of(new InconsistenciasAbiertas(1, 0, 0)),
                                        Set.of(Seccion.INCONSISTENCIAS)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadoUnDistributivoConUnaSeccionSinCargar_cuandoSeArma_entoncesLaConserva() {
        EstadoDelPeriodo estado =
                new EstadoDelPeriodo(
                        "2026-I",
                        AHORA,
                        true,
                        Optional.of(distributivo()),
                        Optional.empty(),
                        Optional.of(new InconsistenciasAbiertas(1, 2, 3)),
                        Set.of(Seccion.FIRMAS));

        assertThat(estado.seccionesSinCargar()).containsExactly(Seccion.FIRMAS);
        assertThat(estado.inconsistencias()).map(InconsistenciasAbiertas::total).contains(5);
    }

    @Test
    void dadoUnPeriodoOUnaHoraFaltante_cuandoSeArma_entoncesEsInvalido() {
        assertThatThrownBy(() -> EstadoDelPeriodo.sinDistributivo(null, AHORA))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> EstadoDelPeriodo.sinDistributivo("2026-I", null))
                .isInstanceOf(NullPointerException.class);
    }
}
