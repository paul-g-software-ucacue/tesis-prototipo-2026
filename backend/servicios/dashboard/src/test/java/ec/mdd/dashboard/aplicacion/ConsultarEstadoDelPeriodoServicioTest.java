package ec.mdd.dashboard.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelDocumento;
import ec.mdd.dashboard.dominio.EstadoDelParcial;
import ec.mdd.dashboard.dominio.EstadoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.FirmasDelPeriodo;
import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import ec.mdd.dashboard.dominio.ParcialDeCarrera;
import ec.mdd.dashboard.dominio.Plazo;
import ec.mdd.dashboard.dominio.Seccion;
import ec.mdd.dashboard.puertos.salida.DocumentoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FlujoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.dashboard.puertos.salida.InconsistenciasDelPeriodo;
import ec.mdd.dashboard.puertos.salida.NombresDeCarreras;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** El estado del periodo, armado con las dos tandas de consultas (F02-H03, D-130). */
class ConsultarEstadoDelPeriodoServicioTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T14:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);
    private static final DistributivoDelPeriodo DISTRIBUTIVO =
            new DistributivoDelPeriodo(
                    "BORRADOR_CARRERA",
                    "Elaboración",
                    1,
                    Optional.of(new Plazo(LocalDate.parse("2026-12-11"), EstadoDelPlazo.A_TIEMPO)),
                    List.of(
                            new ParcialDeCarrera("DSW", "DSW", EstadoDelParcial.ENVIADO),
                            new ParcialDeCarrera("CON", "CON", EstadoDelParcial.EN_ELABORACION)),
                    Optional.empty(),
                    Optional.empty(),
                    Optional.empty());
    private static final FirmasDelPeriodo SIN_GENERAR =
            new FirmasDelPeriodo(
                    EstadoDelDocumento.SIN_GENERAR, Optional.empty(), false, List.of());
    private static final InconsistenciasAbiertas ABIERTAS = new InconsistenciasAbiertas(1, 2, 3);

    private final AtomicInteger llamadasAFirma = new AtomicInteger();
    private final AtomicInteger llamadasAGeneracion = new AtomicInteger();

    @Test
    void
            dadoUnPeriodoSinDistributivo_cuandoSeConsulta_entoncesNoCreadoSinPedirAFirmaNiGeneracion() {
        EstadoDelPeriodo estado =
                servicio(periodo -> Optional.empty(), Map::of, firma(), generacion())
                        .estado("2026-I");

        assertThat(estado.creado()).isFalse();
        assertThat(estado.seccionesSinCargar()).isEmpty();
        assertThat(estado.consultadoEn()).isEqualTo(AHORA);
        assertThat(llamadasAFirma).hasValue(0);
        assertThat(llamadasAGeneracion).hasValue(0);
    }

    @Test
    void dadasLasCuatroFuentes_cuandoSeConsulta_entoncesArmaTodoConLosNombres() {
        EstadoDelPeriodo estado =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                () -> Map.of("DSW", "Desarrollo de Software"),
                                firma(),
                                generacion())
                        .estado("2026-I");

        assertThat(estado.creado()).isTrue();
        assertThat(estado.seccionesSinCargar()).isEmpty();
        assertThat(estado.consultadoEn()).isEqualTo(AHORA);
        assertThat(estado.distributivo().orElseThrow().parciales())
                .extracting(ParcialDeCarrera::nombre)
                .containsExactly("CON", "Desarrollo de Software");
        assertThat(estado.firmas()).contains(SIN_GENERAR);
        assertThat(estado.inconsistencias()).contains(ABIERTAS);
    }

    @Test
    void dadoQueElFlujoFalla_cuandoSeConsulta_entoncesFlujoSinCargarYLasDemasIgual() {
        EstadoDelPeriodo estado =
                servicio(
                                periodo -> {
                                    throw new FuenteNoDisponible("Aprobación", null);
                                },
                                Map::of,
                                firma(),
                                generacion())
                        .estado("2026-I");

        assertThat(estado.creado()).isTrue();
        assertThat(estado.seccionesSinCargar()).containsExactly(Seccion.FLUJO);
        assertThat(estado.distributivo()).isEmpty();
        assertThat(estado.firmas()).contains(SIN_GENERAR);
        assertThat(estado.inconsistencias()).contains(ABIERTAS);
    }

    @Test
    void dadoQueLosNombresFallan_cuandoSeConsulta_entoncesElCodigoComoNombreSinSeccionSinCargar() {
        EstadoDelPeriodo estado =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                () -> {
                                    throw new FuenteNoDisponible("Académico", null);
                                },
                                firma(),
                                generacion())
                        .estado("2026-I");

        assertThat(estado.seccionesSinCargar()).isEmpty();
        assertThat(estado.distributivo().orElseThrow().parciales())
                .extracting(ParcialDeCarrera::nombre)
                .containsExactly("CON", "DSW");
    }

    @Test
    void dadoQueFirmaFalla_cuandoSeConsulta_entoncesFirmasSinCargarYLasDemasPresentes() {
        EstadoDelPeriodo estado =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                Map::of,
                                periodo -> {
                                    throw new FuenteNoDisponible("Firma", null);
                                },
                                generacion())
                        .estado("2026-I");

        assertThat(estado.seccionesSinCargar()).containsExactly(Seccion.FIRMAS);
        assertThat(estado.distributivo()).isPresent();
        assertThat(estado.inconsistencias()).contains(ABIERTAS);
    }

    @Test
    void dadoQueGeneracionFalla_cuandoSeConsulta_entoncesInconsistenciasSinCargar() {
        EstadoDelPeriodo estado =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                Map::of,
                                firma(),
                                periodo -> {
                                    throw new FuenteNoDisponible("Generación", null);
                                })
                        .estado("2026-I");

        assertThat(estado.seccionesSinCargar()).containsExactly(Seccion.INCONSISTENCIAS);
        assertThat(estado.distributivo()).isPresent();
        assertThat(estado.firmas()).contains(SIN_GENERAR);
    }

    @Test
    void dadoQueGeneracionNoTieneDistributivo_cuandoElFlujoSi_entoncesSeccionVaciaSinMarcar() {
        EstadoDelPeriodo estado =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                Map::of,
                                firma(),
                                periodo -> Optional.empty())
                        .estado("2026-I");

        assertThat(estado.seccionesSinCargar()).isEmpty();
        assertThat(estado.inconsistencias()).isEmpty();
    }

    @Test
    void dadasFirmaYGeneracionLentas_cuandoSeConsulta_entoncesSeEsperanEnParalelo() {
        long inicio = System.nanoTime();

        EstadoDelPeriodo estado =
                servicio(
                                periodo -> Optional.of(DISTRIBUTIVO),
                                Map::of,
                                periodo -> {
                                    dormir();
                                    return SIN_GENERAR;
                                },
                                periodo -> {
                                    dormir();
                                    return Optional.of(ABIERTAS);
                                })
                        .estado("2026-I");

        assertThat(Duration.ofNanos(System.nanoTime() - inicio))
                .isLessThan(Duration.ofMillis(1900));
        assertThat(estado.seccionesSinCargar()).isEmpty();
    }

    private static ConsultarEstadoDelPeriodoServicio servicio(
            FlujoDelPeriodo flujo,
            NombresDeCarreras nombres,
            DocumentoDelPeriodo documento,
            InconsistenciasDelPeriodo inconsistencias) {
        return new ConsultarEstadoDelPeriodoServicio(
                flujo, nombres, documento, inconsistencias, RELOJ);
    }

    private DocumentoDelPeriodo firma() {
        return periodo -> {
            llamadasAFirma.incrementAndGet();
            return SIN_GENERAR;
        };
    }

    private InconsistenciasDelPeriodo generacion() {
        return periodo -> {
            llamadasAGeneracion.incrementAndGet();
            return Optional.of(ABIERTAS);
        };
    }

    private static void dormir() {
        try {
            Thread.sleep(Duration.ofSeconds(1));
        } catch (InterruptedException interrumpido) {
            Thread.currentThread().interrupt();
        }
    }
}
