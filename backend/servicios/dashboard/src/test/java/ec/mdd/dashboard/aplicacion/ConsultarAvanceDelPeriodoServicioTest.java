package ec.mdd.dashboard.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.dashboard.dominio.AvanceDelPeriodo;
import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelParcial;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.InconsistenciasPorCarrera;
import ec.mdd.dashboard.dominio.ParcialDeCarrera;
import ec.mdd.dashboard.dominio.Plazo;
import ec.mdd.dashboard.dominio.SeccionDelAvance;
import ec.mdd.dashboard.puertos.salida.FlujoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.dashboard.puertos.salida.InconsistenciasDeCadaCarrera;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** El avance por carrera, con las dos fuentes en paralelo (D-133). */
class ConsultarAvanceDelPeriodoServicioTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T14:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);
    private static final List<ParcialDeCarrera> PARCIALES =
            List.of(
                    new ParcialDeCarrera("DSW", "DSW", EstadoDelParcial.ENVIADO),
                    new ParcialDeCarrera("CON", "CON", EstadoDelParcial.EN_ELABORACION));
    private static final DistributivoDelPeriodo DISTRIBUTIVO =
            new DistributivoDelPeriodo(
                    "BORRADOR_CARRERA",
                    "Elaboración",
                    1,
                    Optional.of(new Plazo(LocalDate.parse("2026-12-11"), EstadoDelPlazo.A_TIEMPO)),
                    PARCIALES,
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty());
    private static final InconsistenciasPorCarrera CUENTAS =
            new InconsistenciasPorCarrera(
                    1,
                    List.of(new InconsistenciasPorCarrera.DeCarrera(Optional.of("DSW"), 1, 0, 0)));

    @Test
    void dadasLasDosFuentes_cuandoSeConsulta_entoncesParcialesYCuentas() {
        AvanceDelPeriodo avance =
                servicio(periodo -> Optional.of(DISTRIBUTIVO), periodo -> Optional.of(CUENTAS))
                        .avance("2026-I");

        assertThat(avance.creado()).isTrue();
        assertThat(avance.consultadoEn()).isEqualTo(AHORA);
        assertThat(avance.parciales()).containsExactlyInAnyOrderElementsOf(PARCIALES);
        assertThat(avance.inconsistencias()).contains(CUENTAS);
        assertThat(avance.seccionesSinCargar()).isEmpty();
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeConsulta_entoncesNoCreado() {
        AvanceDelPeriodo avance =
                servicio(periodo -> Optional.empty(), periodo -> Optional.empty())
                        .avance("2026-II");

        assertThat(avance).isEqualTo(AvanceDelPeriodo.sinDistributivo("2026-II", AHORA));
    }

    @Test
    void dadoQueElFlujoFalla_cuandoSeConsulta_entoncesParcialesSinCargarYLasCuentasIgual() {
        AvanceDelPeriodo avance =
                servicio(
                                periodo -> {
                                    throw new FuenteNoDisponible("Aprobación", null);
                                },
                                periodo -> Optional.of(CUENTAS))
                        .avance("2026-I");

        assertThat(avance.creado()).isTrue();
        assertThat(avance.seccionesSinCargar()).containsExactly(SeccionDelAvance.PARCIALES);
        assertThat(avance.parciales()).isEmpty();
        assertThat(avance.inconsistencias()).contains(CUENTAS);
    }

    @Test
    void dadoQueGeneracionFallaODiceQueNoHayDistributivo_cuandoSeConsulta_entoncesSinCargar() {
        AvanceDelPeriodo falla =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                periodo -> {
                                    throw new FuenteNoDisponible("Generación", null);
                                })
                        .avance("2026-I");
        AvanceDelPeriodo sinDistributivo =
                servicio(periodo -> Optional.of(DISTRIBUTIVO), periodo -> Optional.empty())
                        .avance("2026-I");

        assertThat(falla.seccionesSinCargar()).isEqualTo(Set.of(SeccionDelAvance.INCONSISTENCIAS));
        assertThat(falla.parciales()).hasSize(2);
        assertThat(sinDistributivo.seccionesSinCargar())
                .isEqualTo(Set.of(SeccionDelAvance.INCONSISTENCIAS));
    }

    @Test
    void dadoUnErrorQueNoEsDeLaFuente_cuandoSeConsulta_entoncesSePropaga() {
        ConsultarAvanceDelPeriodoServicio servicio =
                servicio(
                        periodo -> Optional.of(DISTRIBUTIVO),
                        periodo -> {
                            throw new IllegalStateException("Respuesta sin version");
                        });

        assertThatThrownBy(() -> servicio.avance("2026-I"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Respuesta sin version");
    }

    @Test
    void dadasLasDosFuentesLentas_cuandoSeConsulta_entoncesSeEsperanEnParalelo() {
        long inicio = System.nanoTime();

        AvanceDelPeriodo avance =
                servicio(
                                periodo -> {
                                    dormir();
                                    return Optional.of(DISTRIBUTIVO);
                                },
                                periodo -> {
                                    dormir();
                                    return Optional.of(CUENTAS);
                                })
                        .avance("2026-I");

        assertThat(Duration.ofNanos(System.nanoTime() - inicio))
                .isLessThan(Duration.ofMillis(1900));
        assertThat(avance.seccionesSinCargar()).isEmpty();
    }

    private static ConsultarAvanceDelPeriodoServicio servicio(
            FlujoDelPeriodo flujo, InconsistenciasDeCadaCarrera inconsistencias) {
        return new ConsultarAvanceDelPeriodoServicio(flujo, inconsistencias, RELOJ);
    }

    private static void dormir() {
        try {
            Thread.sleep(Duration.ofSeconds(1));
        } catch (InterruptedException interrumpido) {
            Thread.currentThread().interrupt();
        }
    }
}
