package ec.mdd.generacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Un ajuste es de una carrera, de una unidad o, si es una justificación, de ninguna (D-127). */
class AjusteTest {

    private static final MotivoDelAjuste MOTIVO = new MotivoDelAjuste("El docente pidió el cambio");

    @Test
    void unaPropuesta_cuandoTieneCarrera_entoncesSeCrea() {
        Ajuste ajuste = ajuste(TipoDeAjuste.PROPUESTA_GUARDADA, "CAR", null);

        assertThat(ajuste.laCarrera()).contains("CAR");
        assertThat(ajuste.laUnidad()).isEmpty();
    }

    @Test
    void unaPropuesta_sinCarreraOConUnidad_entoncesLaRechaza() {
        assertThatThrownBy(() -> ajuste(TipoDeAjuste.PROPUESTA_QUITADA, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ajuste(TipoDeAjuste.PROPUESTA_GUARDADA, null, "G-INV"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unaActividad_cuandoTieneLaCarreraOLaUnidad_entoncesSeCrea() {
        assertThat(ajuste(TipoDeAjuste.ACTIVIDAD_GUARDADA, "CAR", null).laCarrera())
                .contains("CAR");
        assertThat(ajuste(TipoDeAjuste.ACTIVIDAD_QUITADA, null, "G-INV").laUnidad())
                .contains("G-INV");
    }

    @Test
    void unaActividad_conLasDosONinguna_entoncesLaRechaza() {
        assertThatThrownBy(() -> ajuste(TipoDeAjuste.ACTIVIDAD_GUARDADA, "CAR", "G-INV"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ajuste(TipoDeAjuste.ACTIVIDAD_QUITADA, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void unaJustificacion_sinCarreraNiUnidad_entoncesSeCrea() {
        Ajuste ajuste = ajuste(TipoDeAjuste.INCONSISTENCIA_JUSTIFICADA, null, null);

        assertThat(ajuste.laCarrera()).isEmpty();
        assertThat(ajuste.laUnidad()).isEmpty();
    }

    @Test
    void sinObjeto_cuandoSeCrea_entoncesLoRechaza() {
        assertThatThrownBy(
                        () ->
                                new Ajuste(
                                        UUID.randomUUID(),
                                        TipoDeAjuste.PROPUESTA_GUARDADA,
                                        "CAR",
                                        null,
                                        "0109990010",
                                        Map.of(),
                                        Map.of(),
                                        Map.of("docente", "0109990010"),
                                        MOTIVO,
                                        "vicerrectorado.demo",
                                        Instant.EPOCH))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static Ajuste ajuste(TipoDeAjuste tipo, String carrera, String unidad) {
        return new Ajuste(
                UUID.randomUUID(),
                tipo,
                carrera,
                unidad,
                "0109990010",
                Map.of("asignatura", "MAT-101"),
                Map.of(),
                Map.of("docente", "0109990010"),
                MOTIVO,
                "vicerrectorado.demo",
                Instant.EPOCH);
    }
}
