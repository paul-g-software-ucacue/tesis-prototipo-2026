package ec.mdd.dashboard.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Las invariantes del recorrido del periodo para el tablero (D-132). */
class RecorridoDelPeriodoTest {

    private static final Instant AHORA = Instant.parse("2026-12-05T21:00:00Z");
    private static final Instant LLEGADA = Instant.parse("2026-12-01T13:00:00Z");
    private static final Instant SALIDA = Instant.parse("2026-12-03T13:00:00Z");
    private static final List<EtapaDelRecorrido> ETAPAS =
            List.of(new EtapaDelRecorrido("BORRADOR_CARRERA", "Borrador", OptionalInt.of(10)));

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeArma_entoncesTodoVacioYSinSecciones() {
        RecorridoDelPeriodo recorrido = RecorridoDelPeriodo.sinDistributivo("2026-II", AHORA);

        assertThat(recorrido.creado()).isFalse();
        assertThat(recorrido.tramos()).isEmpty();
        assertThat(recorrido.seccionesSinCargar()).isEmpty();
        assertThatThrownBy(
                        () ->
                                new RecorridoDelPeriodo(
                                        "2026-II",
                                        AHORA,
                                        false,
                                        List.of(),
                                        List.of(),
                                        List.of(),
                                        List.of(),
                                        List.of(),
                                        Set.of(SeccionDelRecorrido.RECORRIDO)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadoElRecorridoSinCargar_cuandoTraeTramos_entoncesFalla() {
        assertThatThrownBy(
                        () ->
                                recorrido(
                                        List.of(tramo("BORRADOR_CARRERA", 1, Optional.empty())),
                                        List.of(),
                                        Set.of(SeccionDelRecorrido.RECORRIDO)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(recorrido(List.of(), List.of(), Set.of(SeccionDelRecorrido.RECORRIDO)).tramos())
                .isEmpty();
    }

    @Test
    void dadoElRecorridoSinCargar_cuandoTraeEtapas_entoncesFalla() {
        assertThatThrownBy(
                        () ->
                                new RecorridoDelPeriodo(
                                        "2026-I",
                                        AHORA,
                                        true,
                                        List.of(),
                                        ETAPAS,
                                        List.of(),
                                        List.of(),
                                        List.of(),
                                        Set.of(SeccionDelRecorrido.RECORRIDO)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadasLasFirmasSinCargar_cuandoTraeFirmas_entoncesFalla() {
        List<Tramo> tramos =
                List.of(
                        tramo("EN_REVISION_VRA", 1, Optional.of(SALIDA)),
                        tramo(Tramo.EN_FIRMA, 1, Optional.empty()));

        assertThatThrownBy(
                        () ->
                                recorrido(
                                        tramos,
                                        List.of(firmas(1)),
                                        Set.of(SeccionDelRecorrido.FIRMAS)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(recorrido(tramos, List.of(firmas(1)), Set.of()).firmas()).hasSize(1);
    }

    @Test
    void dadoUnTramoSinSalidaQueNoEsElUltimo_cuandoSeArma_entoncesFalla() {
        assertThatThrownBy(
                        () ->
                                recorrido(
                                        List.of(
                                                tramo("BORRADOR_CARRERA", 1, Optional.empty()),
                                                tramo("EN_CONSOLIDACION", 1, Optional.empty())),
                                        List.of(),
                                        Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadasFirmasDeUnaVersionQueNoLlegoAFirma_cuandoSeArma_entoncesFalla() {
        assertThatThrownBy(
                        () ->
                                recorrido(
                                        List.of(tramo(Tramo.EN_FIRMA, 1, Optional.empty())),
                                        List.of(firmas(2)),
                                        Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadosDosTramosDeFirmaDeLaMismaVersion_cuandoSePidenLasVersiones_entoncesUnaSola() {
        Recorrido recorrido =
                new Recorrido(
                        List.of(),
                        List.of(
                                tramo(Tramo.EN_FIRMA, 2, Optional.of(SALIDA)),
                                tramo(Tramo.EN_FIRMA, 1, Optional.of(SALIDA)),
                                tramo(Tramo.EN_FIRMA, 2, Optional.empty())),
                        List.of(
                                evento("coordinacion.demo"),
                                evento(Evento.SISTEMA),
                                evento("vicerrectorado.demo"),
                                evento("coordinacion.demo")));

        assertThat(recorrido.versionesEnFirma()).containsExactly(1, 2);
        assertThat(recorrido.cuentas()).containsExactly("coordinacion.demo", "vicerrectorado.demo");
    }

    @Test
    void dadoUnPlazo_cuandoTieneDiasVencidosSinEstarVencido_entoncesFalla() {
        LocalDate limite = LocalDate.parse("2026-12-10");

        assertThatThrownBy(() -> new PlazoDelTramo(5, limite, EstadoDelPlazo.A_TIEMPO, 2))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PlazoDelTramo(5, limite, EstadoDelPlazo.VENCIDO, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new PlazoDelTramo(5, limite, EstadoDelPlazo.VENCIDO, 2).diasVencidos())
                .isEqualTo(2);
    }

    @Test
    void dadoUnEvento_cuandoSeLePoneNombre_entoncesConservaLoDemas() {
        Evento evento = evento("vicerrectorado.demo");

        Evento conNombre = evento.conNombre("Vicerrectorado (demo)");

        assertThat(conNombre.nombre()).isEqualTo("Vicerrectorado (demo)");
        assertThat(conNombre.quien()).isEqualTo("vicerrectorado.demo");
        assertThat(conNombre.delSistema()).isFalse();
        assertThat(evento(Evento.SISTEMA).delSistema()).isTrue();
        assertThat(CarreraDelRecorrido.soloCodigo("DSW").nombre()).isEqualTo("DSW");
    }

    private static RecorridoDelPeriodo recorrido(
            List<Tramo> tramos, List<FirmasDeVersion> firmas, Set<SeccionDelRecorrido> sinCargar) {
        return new RecorridoDelPeriodo(
                "2026-I",
                AHORA,
                true,
                List.of(),
                sinCargar.contains(SeccionDelRecorrido.RECORRIDO) ? List.of() : ETAPAS,
                tramos,
                List.of(),
                firmas,
                sinCargar);
    }

    private static Tramo tramo(String etapa, int version, Optional<Instant> salida) {
        return new Tramo(etapa, "Nombre de " + etapa, version, LLEGADA, salida, Optional.empty());
    }

    private static FirmasDeVersion firmas(int version) {
        return new FirmasDeVersion(
                version,
                false,
                false,
                List.of(
                        new PasoDeFirma(
                                1,
                                "Elaborado por",
                                Optional.empty(),
                                EstadoDelPaso.EN_TURNO,
                                Optional.empty())));
    }

    private static Evento evento(String quien) {
        return new Evento(
                TipoDeEvento.PASO_DE_ETAPA,
                "BORRADOR_CARRERA",
                "EN_CONSOLIDACION",
                Optional.empty(),
                1,
                quien,
                quien,
                Optional.empty(),
                LLEGADA,
                Optional.empty());
    }
}
