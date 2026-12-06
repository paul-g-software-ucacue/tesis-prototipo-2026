package ec.mdd.dashboard.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.dashboard.dominio.CarreraDelRecorrido;
import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.EtapaDelRecorrido;
import ec.mdd.dashboard.dominio.Evento;
import ec.mdd.dashboard.dominio.FirmasDeVersion;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.dominio.Recorrido;
import ec.mdd.dashboard.dominio.RecorridoDelPeriodo;
import ec.mdd.dashboard.dominio.SeccionDelRecorrido;
import ec.mdd.dashboard.dominio.TipoDeEvento;
import ec.mdd.dashboard.dominio.Tramo;
import ec.mdd.dashboard.puertos.salida.CarrerasConSede;
import ec.mdd.dashboard.puertos.salida.FirmasDeVersiones;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.dashboard.puertos.salida.NombresDeUsuarios;
import ec.mdd.dashboard.puertos.salida.RecorridoDelFlujo;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * El recorrido del periodo en dos tandas (D-132): sin distributivo no hay segunda tanda; cada
 * fuente que falla deja su sección sin cargar, o la cuenta y el código; los nombres y las firmas se
 * piden en paralelo.
 */
class ConsultarRecorridoDelPeriodoServicioTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T21:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);
    private static final Instant LLEGADA = Instant.parse("2026-12-01T13:00:00Z");
    private static final Instant SALIDA = Instant.parse("2026-12-04T13:00:00Z");
    private static final Recorrido EN_FIRMA =
            new Recorrido(
                    List.of(
                            new EtapaDelRecorrido(
                                    "BORRADOR_CARRERA", "Borrador", OptionalInt.of(10)),
                            new EtapaDelRecorrido("PUBLICADO", "Publicado", OptionalInt.empty())),
                    List.of(
                            tramo("BORRADOR_CARRERA", 1, Optional.of(SALIDA)),
                            tramo(Tramo.EN_FIRMA, 1, Optional.of(SALIDA)),
                            tramo("EN_REVISION_VRA", 2, Optional.of(SALIDA)),
                            tramo(Tramo.EN_FIRMA, 2, Optional.empty())),
                    List.of(
                            evento("coordinacion.demo", Optional.of("DSW")),
                            evento("otra.coordinacion", Optional.of("CON")),
                            evento("vicerrectorado.demo", Optional.empty()),
                            evento(Evento.SISTEMA, Optional.empty())));
    private static final List<CarreraDelRecorrido> CARRERAS =
            List.of(
                    new CarreraDelRecorrido(
                            "DSW",
                            "Desarrollo de Software",
                            Optional.of("S01"),
                            Optional.of("Matriz")));

    private final List<Integer> versionesPedidas = new CopyOnWriteArrayList<>();
    private final List<List<String>> cuentasPedidas = new CopyOnWriteArrayList<>();
    private final AtomicInteger carrerasPedidas = new AtomicInteger();

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeArma_entoncesNoPideNadaMas() {
        RecorridoDelPeriodo recorrido =
                servicio(periodo -> Optional.empty(), carreras(), firmas(), nombres())
                        .recorrido("2026-II");

        assertThat(recorrido.creado()).isFalse();
        assertThat(recorrido.consultadoEn()).isEqualTo(AHORA);
        assertThat(versionesPedidas).isEmpty();
        assertThat(cuentasPedidas).isEmpty();
    }

    @Test
    void dadoTodoDisponible_cuandoSeArma_entoncesJuntaNombresCarrerasYFirmasDeCadaVersion() {
        RecorridoDelPeriodo recorrido =
                servicio(periodo -> Optional.of(EN_FIRMA), carreras(), firmas(), nombres())
                        .recorrido("2026-I");

        assertThat(recorrido.creado()).isTrue();
        assertThat(recorrido.seccionesSinCargar()).isEmpty();
        assertThat(recorrido.carreras()).isEqualTo(CARRERAS);
        assertThat(recorrido.tramos()).isEqualTo(EN_FIRMA.tramos());
        assertThat(recorrido.etapas()).isEqualTo(EN_FIRMA.etapas());
        assertThat(recorrido.eventos())
                .extracting(Evento::nombre)
                .containsExactly(
                        "Coordinación (demo)",
                        "otra.coordinacion",
                        "Vicerrectorado (demo)",
                        "Sistema");
        assertThat(cuentasPedidas)
                .containsExactly(
                        List.of("coordinacion.demo", "otra.coordinacion", "vicerrectorado.demo"));
        assertThat(versionesPedidas).containsExactlyInAnyOrder(1, 2);
        assertThat(recorrido.firmas()).extracting(FirmasDeVersion::version).containsExactly(1, 2);
    }

    @Test
    void dadaUnaVersionSinDocumento_cuandoSeArma_entoncesLaOmiteSinSeccion() {
        FirmasDeVersiones soloLaDos =
                (periodo, version) -> {
                    versionesPedidas.add(version);
                    return version == 2 ? Optional.of(firmasDe(2)) : Optional.empty();
                };

        RecorridoDelPeriodo recorrido =
                servicio(periodo -> Optional.of(EN_FIRMA), carreras(), soloLaDos, nombres())
                        .recorrido("2026-I");

        assertThat(recorrido.seccionesSinCargar()).isEmpty();
        assertThat(recorrido.firmas()).extracting(FirmasDeVersion::version).containsExactly(2);
    }

    @Test
    void dadoElRecorridoQueFalla_cuandoSeArma_entoncesRecorridoSinCargarConLasCarreras() {
        RecorridoDelPeriodo recorrido =
                servicio(
                                periodo -> {
                                    throw new FuenteNoDisponible("caído", null);
                                },
                                carreras(),
                                firmas(),
                                nombres())
                        .recorrido("2026-I");

        assertThat(recorrido.creado()).isTrue();
        assertThat(recorrido.seccionesSinCargar()).containsExactly(SeccionDelRecorrido.RECORRIDO);
        assertThat(recorrido.tramos()).isEmpty();
        assertThat(recorrido.carreras()).isEqualTo(CARRERAS);
        assertThat(versionesPedidas).isEmpty();
    }

    @Test
    void dadasLasFirmasQueFallan_cuandoSeArma_entoncesFirmasSinCargarConLosTramos() {
        FirmasDeVersiones unaFalla =
                (periodo, version) -> {
                    if (version == 1) {
                        throw new FuenteNoDisponible("caído", null);
                    }
                    return Optional.of(firmasDe(version));
                };

        RecorridoDelPeriodo recorrido =
                servicio(periodo -> Optional.of(EN_FIRMA), carreras(), unaFalla, nombres())
                        .recorrido("2026-I");

        assertThat(recorrido.seccionesSinCargar()).containsExactly(SeccionDelRecorrido.FIRMAS);
        assertThat(recorrido.firmas()).isEmpty();
        assertThat(recorrido.tramos()).hasSize(4);
    }

    @Test
    void dadosLosNombresYLasCarrerasQueFallan_cuandoSeArma_entoncesLaCuentaYElCodigoSinSeccion() {
        RecorridoDelPeriodo recorrido =
                servicio(
                                periodo -> Optional.of(EN_FIRMA),
                                () -> {
                                    throw new FuenteNoDisponible("caído", null);
                                },
                                firmas(),
                                cuentas -> {
                                    throw new FuenteNoDisponible("caído", null);
                                })
                        .recorrido("2026-I");

        assertThat(recorrido.seccionesSinCargar()).isEmpty();
        assertThat(recorrido.eventos())
                .extracting(Evento::nombre)
                .containsExactly(
                        "coordinacion.demo", "otra.coordinacion", "vicerrectorado.demo", "Sistema");
        assertThat(recorrido.carreras())
                .containsExactly(
                        CarreraDelRecorrido.soloCodigo("CON"),
                        CarreraDelRecorrido.soloCodigo("DSW"));
    }

    @Test
    void dadoSoloElSistema_cuandoSeArma_entoncesNoPreguntaNombres() {
        Recorrido delSistema =
                new Recorrido(
                        List.of(),
                        List.of(tramo("BORRADOR_CARRERA", 1, Optional.empty())),
                        List.of(evento(Evento.SISTEMA, Optional.empty())));

        RecorridoDelPeriodo recorrido =
                servicio(periodo -> Optional.of(delSistema), carreras(), firmas(), nombres())
                        .recorrido("2026-I");

        assertThat(cuentasPedidas).isEmpty();
        assertThat(recorrido.eventos().getFirst().nombre()).isEqualTo("Sistema");
    }

    @Test
    void dadasDosFuentesLentas_cuandoSeArma_entoncesSusEsperasNoSeSuman() {
        Duration espera = Duration.ofMillis(400);
        FirmasDeVersiones lentas =
                (periodo, version) -> {
                    dormir(espera);
                    return Optional.of(firmasDe(version));
                };
        NombresDeUsuarios lentos =
                cuentas -> {
                    dormir(espera);
                    return Map.of();
                };
        long inicio = System.nanoTime();

        servicio(periodo -> Optional.of(EN_FIRMA), carreras(), lentas, lentos).recorrido("2026-I");

        assertThat(Duration.ofNanos(System.nanoTime() - inicio)).isLessThan(espera.multipliedBy(2));
    }

    @Test
    void dadoUnErrorQueNoEsDeUnaFuente_cuandoSeArma_entoncesSePropaga() {
        assertThatThrownBy(
                        () ->
                                servicio(
                                                periodo -> {
                                                    throw new IllegalStateException(
                                                            "error del MDD");
                                                },
                                                carreras(),
                                                firmas(),
                                                nombres())
                                        .recorrido("2026-I"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("error del MDD");
    }

    private ConsultarRecorridoDelPeriodoServicio servicio(
            RecorridoDelFlujo flujo,
            CarrerasConSede carreras,
            FirmasDeVersiones firmas,
            NombresDeUsuarios nombres) {
        return new ConsultarRecorridoDelPeriodoServicio(flujo, carreras, firmas, nombres, RELOJ);
    }

    private CarrerasConSede carreras() {
        return () -> {
            carrerasPedidas.incrementAndGet();
            return CARRERAS;
        };
    }

    private FirmasDeVersiones firmas() {
        return (periodo, version) -> {
            versionesPedidas.add(version);
            return Optional.of(firmasDe(version));
        };
    }

    private NombresDeUsuarios nombres() {
        return cuentas -> {
            cuentasPedidas.add(new ArrayList<>(cuentas));
            return Map.of(
                    "coordinacion.demo", "Coordinación (demo)",
                    "vicerrectorado.demo", "Vicerrectorado (demo)");
        };
    }

    private static FirmasDeVersion firmasDe(int version) {
        return new FirmasDeVersion(
                version,
                version == 1,
                false,
                List.of(
                        new PasoDeFirma(
                                1,
                                "Elaborado por",
                                Optional.of("Nombre de prueba"),
                                EstadoDelPaso.FIRMADO,
                                Optional.of(SALIDA))));
    }

    private static Tramo tramo(String etapa, int version, Optional<Instant> salida) {
        return new Tramo(etapa, "Nombre de " + etapa, version, LLEGADA, salida, Optional.empty());
    }

    private static Evento evento(String quien, Optional<String> carrera) {
        return new Evento(
                TipoDeEvento.ENVIO_PARCIAL,
                "BORRADOR_CARRERA",
                "BORRADOR_CARRERA",
                carrera,
                1,
                quien,
                quien,
                Optional.empty(),
                LLEGADA,
                Optional.empty());
    }

    private static void dormir(Duration espera) {
        try {
            Thread.sleep(espera);
        } catch (InterruptedException interrumpido) {
            Thread.currentThread().interrupt();
        }
    }
}
