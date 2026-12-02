package ec.mdd.reporting.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * El acuse de recibo (F21-H02, RF-51, D-123): el docente, la versión publicada vigente y su hash,
 * la cuenta y el momento, todo del servidor.
 */
class AcuseTest {

    private static final String HASH = "b".repeat(64);
    private static final Instant AHORA = Instant.parse("2026-12-01T15:00:00Z");
    private static final Publicacion PUBLICACION =
            new Publicacion("2026-I", 2, HASH, AHORA, "secretaria.demo", false);

    @Test
    void dadaLaPublicacionVigente_cuandoSeCrea_entoncesTomaSuPeriodoSuVersionYSuHash() {
        Acuse acuse = Acuse.de(PUBLICACION, "0109990341", "docente.demo", AHORA);

        assertThat(acuse.id()).isNotNull();
        assertThat(acuse.periodo()).isEqualTo("2026-I");
        assertThat(acuse.version()).isEqualTo(2);
        assertThat(acuse.hashVersion()).isEqualTo(HASH);
        assertThat(acuse.identificacion()).isEqualTo("0109990341");
        assertThat(acuse.usuario()).isEqualTo("docente.demo");
        assertThat(acuse.registradoEn()).isEqualTo(AHORA);
    }

    @Test
    void dadosDosAcuses_cuandoSeCrean_entoncesTienenDistintoId() {
        assertThat(Acuse.de(PUBLICACION, "0109990341", "docente.demo", AHORA).id())
                .isNotEqualTo(Acuse.de(PUBLICACION, "0109990341", "docente.demo", AHORA).id());
    }

    @Test
    void dadosDatosFueraDeSusReglas_cuandoSeCrea_entoncesSeRechazan() {
        UUID id = UUID.randomUUID();
        for (Runnable invalido :
                List.<Runnable>of(
                        () -> new Acuse(id, "2026 I", 1, HASH, "0109990341", "docente", AHORA),
                        () -> new Acuse(id, "2026-I", 0, HASH, "0109990341", "docente", AHORA),
                        () -> new Acuse(id, "2026-I", 1, "x", "0109990341", "docente", AHORA),
                        () -> new Acuse(id, "2026-I", 1, HASH, " ", "docente", AHORA),
                        () -> new Acuse(id, "2026-I", 1, HASH, "0109990341", "", AHORA),
                        () ->
                                new Acuse(
                                        id,
                                        "2026-I",
                                        1,
                                        HASH,
                                        "0109990341",
                                        "u".repeat(65),
                                        AHORA))) {
            assertThatThrownBy(invalido::run).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> new Acuse(id, "2026-I", 1, HASH, "0109990341", "docente", null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void dadoUnAcuseExistente_cuandoSeRechazaElSegundo_entoncesLlevaElExistente() {
        Acuse existente = Acuse.de(PUBLICACION, "0109990341", "docente.demo", AHORA);

        assertThat(new AcuseYaRegistrado(existente).acuse()).isEqualTo(existente);
    }
}
