package ec.mdd.generacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/**
 * Una versión es de la revisión en curso si es de ajuste y se creó desde que empezó la revisión
 * (D-127): si no, el primer ajuste crea otra.
 */
class RevisionEnCursoTest {

    private static final Instant INICIO = Instant.parse("2026-12-05T10:00:00Z");
    private final RevisionEnCurso revision = new RevisionEnCurso(INICIO);

    @Test
    void unaVersionDeAjusteCreadaDespues_entoncesLaIncluye() {
        assertThat(revision.incluye(true, INICIO.plusSeconds(60))).isTrue();
        assertThat(revision.incluye(true, INICIO)).isTrue();
    }

    @Test
    void unaVersionDeAjusteDeUnaRevisionAnterior_entoncesNoLaIncluye() {
        assertThat(revision.incluye(true, INICIO.minusSeconds(1))).isFalse();
    }

    @Test
    void unaVersionQueNoEsDeAjuste_entoncesNoLaIncluye() {
        // Por ejemplo, la del rechazo en firma (D-106), aunque se creó después.
        assertThat(revision.incluye(false, INICIO.plusSeconds(60))).isFalse();
    }

    @Test
    void laVersionUno_sinMomentoDeCreacion_entoncesNoLaIncluye() {
        assertThat(revision.incluye(false, null)).isFalse();
        assertThat(revision.incluye(true, null)).isFalse();
    }
}
