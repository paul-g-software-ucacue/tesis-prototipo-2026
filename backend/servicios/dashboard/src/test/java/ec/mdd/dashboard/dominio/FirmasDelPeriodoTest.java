package ec.mdd.dashboard.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Las firmas del periodo: la cadena y las firmas pendientes (FR-004, FR-005). */
class FirmasDelPeriodoTest {

    private static final Instant FIRMADO_EN = Instant.parse("2026-12-03T15:00:00Z");

    private static List<PasoDeFirma> cadena() {
        return List.of(
                new PasoDeFirma(
                        1,
                        "Elaborado por",
                        Optional.of("Omar Guillén"),
                        EstadoDelPaso.FIRMADO,
                        Optional.of(FIRMADO_EN)),
                new PasoDeFirma(
                        2,
                        "Revisado por",
                        Optional.empty(),
                        EstadoDelPaso.EN_TURNO,
                        Optional.empty()),
                new PasoDeFirma(
                        3,
                        "Aprobado por",
                        Optional.empty(),
                        EstadoDelPaso.PENDIENTE,
                        Optional.empty()));
    }

    @Test
    void dadaLaCadenaConF1Firmada_cuandoSeCuentanLasPendientes_entoncesSonLaEnTurnoYLaPendiente() {
        FirmasDelPeriodo firmas =
                new FirmasDelPeriodo(EstadoDelDocumento.GENERADO, Optional.of(1), false, cadena());

        assertThat(firmas.pendientes()).isEqualTo(2);
    }

    @Test
    void dadoUnDocumentoSinGenerar_cuandoSeArma_entoncesNoTieneCadenaNiPendientes() {
        FirmasDelPeriodo firmas =
                new FirmasDelPeriodo(
                        EstadoDelDocumento.SIN_GENERAR, Optional.empty(), false, List.of());

        assertThat(firmas.cadena()).isEmpty();
        assertThat(firmas.pendientes()).isZero();
    }

    @Test
    void dadaUnaCadenaSinDocumentoGeneradoOAnulada_cuandoSeArma_entoncesEsInvalido() {
        assertThatThrownBy(
                        () ->
                                new FirmasDelPeriodo(
                                        EstadoDelDocumento.FALLIDA,
                                        Optional.of(1),
                                        false,
                                        cadena()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new FirmasDelPeriodo(
                                        EstadoDelDocumento.GENERADO,
                                        Optional.of(1),
                                        true,
                                        cadena()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadoUnPasoNoFirmadoConFecha_cuandoSeArma_entoncesEsInvalido() {
        assertThatThrownBy(
                        () ->
                                new PasoDeFirma(
                                        2,
                                        "Revisado por",
                                        Optional.empty(),
                                        EstadoDelPaso.EN_TURNO,
                                        Optional.of(FIRMADO_EN)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
