package ec.mdd.dashboard.dominio;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Las invariantes del avance por carrera (D-133). */
class AvanceDelPeriodoTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T14:00:00Z");
    private static final List<ParcialDeCarrera> PARCIALES =
            List.of(new ParcialDeCarrera("DSW", "DSW", EstadoDelParcial.ENVIADO));
    private static final Optional<InconsistenciasPorCarrera> CUENTAS =
            Optional.of(new InconsistenciasPorCarrera(1, List.of()));

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoTraeDatos_entoncesSeRechaza() {
        assertThatThrownBy(
                        () ->
                                new AvanceDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        false,
                                        PARCIALES,
                                        Optional.empty(),
                                        Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadaUnaSeccionSinCargar_cuandoTraeDatos_entoncesSeRechaza() {
        assertThatThrownBy(
                        () ->
                                new AvanceDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        PARCIALES,
                                        CUENTAS,
                                        Set.of(SeccionDelAvance.PARCIALES)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new AvanceDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        PARCIALES,
                                        CUENTAS,
                                        Set.of(SeccionDelAvance.INCONSISTENCIAS)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadoUnPeriodoConDistributivo_cuandoFaltanLasCuentasSinAviso_entoncesSeRechaza() {
        assertThatThrownBy(
                        () ->
                                new AvanceDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        PARCIALES,
                                        Optional.empty(),
                                        Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadasCuentasInvalidas_cuandoSeArman_entoncesSeRechazan() {
        assertThatThrownBy(() -> new InconsistenciasPorCarrera(0, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () -> new InconsistenciasPorCarrera.DeCarrera(Optional.empty(), -1, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
