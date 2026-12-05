package ec.mdd.dashboard.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** El distributivo del periodo: sus parciales, su plazo y los nombres de las carreras. */
class DistributivoDelPeriodoTest {

    private static final Optional<Plazo> PLAZO =
            Optional.of(new Plazo(LocalDate.parse("2026-12-12"), EstadoDelPlazo.A_TIEMPO));

    private static DistributivoDelPeriodo con(String etapa, Optional<Plazo> plazo) {
        return new DistributivoDelPeriodo(
                etapa,
                "Nombre",
                2,
                plazo,
                List.of(
                        new ParcialDeCarrera("RED", "RED", EstadoDelParcial.ENVIADO),
                        new ParcialDeCarrera("CON", "CON", EstadoDelParcial.DEVUELTO),
                        new ParcialDeCarrera("DSW", "DSW", EstadoDelParcial.ENVIADO)),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    @Test
    void dadosLosParciales_cuandoSeCuentanPorEstado_entoncesDaCuantosHayEnCadaUno() {
        DistributivoDelPeriodo distributivo = con("BORRADOR_CARRERA", PLAZO);

        assertThat(distributivo.parcialesPor(EstadoDelParcial.ENVIADO)).isEqualTo(2);
        assertThat(distributivo.parcialesPor(EstadoDelParcial.DEVUELTO)).isEqualTo(1);
        assertThat(distributivo.parcialesPor(EstadoDelParcial.EN_ELABORACION)).isZero();
    }

    @Test
    void dadosLosNombresDeLasCarreras_cuandoSeAplican_entoncesOrdenaPorNombreYConservaElCodigo() {
        DistributivoDelPeriodo distributivo =
                con("BORRADOR_CARRERA", PLAZO)
                        .conNombres(
                                Map.of(
                                        "RED", "Redes y Telecomunicaciones",
                                        "CON", "Contabilidad",
                                        "DSW", "Desarrollo de Software"));

        assertThat(distributivo.parciales())
                .extracting(ParcialDeCarrera::nombre)
                .containsExactly(
                        "Contabilidad", "Desarrollo de Software", "Redes y Telecomunicaciones");
        assertThat(distributivo.parciales())
                .extracting(ParcialDeCarrera::carrera)
                .containsExactly("CON", "DSW", "RED");
    }

    @Test
    void dadaUnaCarreraSinNombre_cuandoSeAplicanLosNombres_entoncesQuedaConSuCodigo() {
        DistributivoDelPeriodo distributivo =
                con("BORRADOR_CARRERA", PLAZO).conNombres(Map.of("RED", "Redes"));

        assertThat(distributivo.parciales())
                .extracting(ParcialDeCarrera::nombre)
                .containsExactly("CON", "DSW", "Redes");
    }

    @Test
    void dadaUnaVersionMenorAUno_cuandoSeArma_entoncesEsInvalido() {
        assertThatThrownBy(
                        () ->
                                new DistributivoDelPeriodo(
                                        "BORRADOR_CARRERA",
                                        "Nombre",
                                        0,
                                        PLAZO,
                                        List.of(),
                                        Optional.empty(),
                                        Optional.empty(),
                                        Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadoUnDistributivoSinPlazo_cuandoNoEstaPublicado_entoncesEsInvalido() {
        assertThat(con("PUBLICADO", Optional.empty()).plazo()).isEmpty();
        assertThatThrownBy(() -> con("EN_CONSOLIDACION", Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
