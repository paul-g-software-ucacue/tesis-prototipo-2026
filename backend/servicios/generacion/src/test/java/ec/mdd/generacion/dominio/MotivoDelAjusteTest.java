package ec.mdd.generacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** El motivo de un ajuste tiene de 10 a 500 caracteres, sin contar los extremos (D-127). */
class MotivoDelAjusteTest {

    @Test
    void conEspaciosEnLosExtremos_cuandoSeCrea_entoncesLosQuita() {
        assertThat(new MotivoDelAjuste("  El docente pidió el cambio  ").texto())
                .isEqualTo("El docente pidió el cambio");
    }

    @Test
    void dadosLosLimites_cuandoSeCrea_entoncesDiezYQuinientosPasan() {
        assertThat(new MotivoDelAjuste("x".repeat(10)).texto()).hasSize(10);
        assertThat(new MotivoDelAjuste("x".repeat(500)).texto()).hasSize(500);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9, 501})
    void conOtroLargo_cuandoSeCrea_entoncesLoRechaza(int largo) {
        assertThatThrownBy(() -> new MotivoDelAjuste("x".repeat(largo)))
                .isInstanceOf(MotivoInvalido.class);
    }

    @Test
    void conNueveCaracteresYEspacios_cuandoSeCrea_entoncesLoRechaza() {
        assertThatThrownBy(() -> new MotivoDelAjuste("   xxxxxxxxx    "))
                .isInstanceOf(MotivoInvalido.class);
    }

    @Test
    void sinTexto_cuandoSeCrea_entoncesLoRechaza() {
        assertThatThrownBy(() -> new MotivoDelAjuste(null)).isInstanceOf(MotivoInvalido.class);
    }
}
