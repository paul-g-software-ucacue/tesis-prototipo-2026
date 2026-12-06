package ec.mdd.dashboard.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;

import ec.mdd.dashboard.dominio.CargaDocente;
import ec.mdd.dashboard.dominio.CargaDocenteDelTablero;
import ec.mdd.dashboard.dominio.SeccionDeLaCarga;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** La carga docente del tablero, de Generación (D-134). */
class ConsultarCargaDocenteServicioTest {

    private static final Instant AHORA = Instant.parse("2026-12-06T15:00:00Z");
    private static final Clock RELOJ = Clock.fixed(AHORA, ZoneOffset.UTC);
    private static final CargaDocente CARGA = new CargaDocente(2, List.of());

    @Test
    void dadaLaCarga_cuandoSeConsulta_entoncesCreadaConLaCarga() {
        CargaDocenteDelTablero carga =
                new ConsultarCargaDocenteServicio(periodo -> Optional.of(CARGA), RELOJ)
                        .carga("2026-I");

        assertThat(carga.creado()).isTrue();
        assertThat(carga.consultadoEn()).isEqualTo(AHORA);
        assertThat(carga.carga()).contains(CARGA);
        assertThat(carga.seccionesSinCargar()).isEmpty();
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeConsulta_entoncesNoCreado() {
        CargaDocenteDelTablero carga =
                new ConsultarCargaDocenteServicio(periodo -> Optional.empty(), RELOJ)
                        .carga("2026-II");

        assertThat(carga).isEqualTo(CargaDocenteDelTablero.sinDistributivo("2026-II", AHORA));
    }

    @Test
    void dadoQueGeneracionFalla_cuandoSeConsulta_entoncesLaCargaSinCargar() {
        CargaDocenteDelTablero carga =
                new ConsultarCargaDocenteServicio(
                                periodo -> {
                                    throw new FuenteNoDisponible("Generación", null);
                                },
                                RELOJ)
                        .carga("2026-I");

        assertThat(carga.creado()).isTrue();
        assertThat(carga.carga()).isEmpty();
        assertThat(carga.seccionesSinCargar()).containsExactly(SeccionDeLaCarga.CARGA);
    }
}
