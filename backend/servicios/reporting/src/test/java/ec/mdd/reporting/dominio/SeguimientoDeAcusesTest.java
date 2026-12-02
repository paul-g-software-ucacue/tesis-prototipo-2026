package ec.mdd.reporting.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * El seguimiento de los acuses (F21-H02, US2, D-123): cada docente con carga en la versión
 * publicada vigente, una vez, con su acuse o el último de una versión anterior, y el resumen.
 */
class SeguimientoDeAcusesTest {

    private static final String HASH = "c".repeat(64);
    private static final Instant PUBLICADA = Instant.parse("2026-11-18T15:00:00Z");
    private static final Publicacion VERSION_2 =
            new Publicacion("2026-I", 2, HASH, PUBLICADA, "secretaria.demo", false);
    private static final DocentesDeLaVersion DOCENTES =
            new DocentesDeLaVersion(
                    HASH,
                    List.of(
                            docente("0109990003", "ZAMBRANO PEREZ JUAN"),
                            docente("0109990001", "AGUIRRE TAPIA ANDREA"),
                            docente("0109990002", "AGUIRRE TAPIA ANDREA")));

    @Test
    void dadosLosAcuses_cuandoSeCalcula_entoncesCadaDocenteUnaVezPorNombreConSuEstado() {
        Acuse dela2 = acuse("0109990001", 2, "2026-12-01T10:00:00Z");
        Acuse dela1 = acuse("0109990003", 1, "2026-11-19T10:00:00Z");

        SeguimientoDeAcuses seguimiento =
                SeguimientoDeAcuses.de(VERSION_2, DOCENTES, List.of(dela1, dela2));

        assertThat(seguimiento.publicacion()).isEqualTo(VERSION_2);
        assertThat(seguimiento.docentes())
                .extracting(SeguimientoDeAcuses.DelDocente::identificacion)
                .containsExactly("0109990001", "0109990002", "0109990003");
        assertThat(seguimiento.docentes().get(0).acuse()).contains(dela2);
        assertThat(seguimiento.docentes().get(0).anterior()).isEmpty();
        assertThat(seguimiento.docentes().get(1).acuse()).isEmpty();
        assertThat(seguimiento.docentes().get(2).acuse()).isEmpty();
        assertThat(seguimiento.docentes().get(2).anterior()).contains(dela1);
        assertThat(seguimiento.acusados()).isEqualTo(1);
        assertThat(seguimiento.pendientes()).isEqualTo(2);
        assertThat(seguimiento.total()).isEqualTo(3);
    }

    @Test
    void dadosVariosAnteriores_cuandoSeCalcula_entoncesElUltimoYNuncaUnoDeOtraVersionMayor() {
        Publicacion version3 =
                new Publicacion("2026-I", 3, HASH, PUBLICADA, "secretaria.demo", false);
        Acuse dela1 = acuse("0109990002", 1, "2026-11-19T10:00:00Z");
        Acuse dela2 = acuse("0109990002", 2, "2026-11-25T10:00:00Z");

        SeguimientoDeAcuses tres =
                SeguimientoDeAcuses.de(version3, DOCENTES, List.of(dela2, dela1));
        SeguimientoDeAcuses uno =
                SeguimientoDeAcuses.de(
                        new Publicacion("2026-I", 1, HASH, PUBLICADA, "secretaria.demo", false),
                        DOCENTES,
                        List.of(dela2));

        assertThat(tres.docentes().get(1).anterior()).contains(dela2);
        assertThat(uno.docentes().get(1).acuse()).isEmpty();
        assertThat(uno.docentes().get(1).anterior()).isEmpty();
    }

    @Test
    void dadoElAcuseDeAlguienQueNoEstaEnLaVersion_cuandoSeCalcula_entoncesNoCuenta() {
        SeguimientoDeAcuses seguimiento =
                SeguimientoDeAcuses.de(
                        VERSION_2,
                        DOCENTES,
                        List.of(acuse("0109990999", 2, "2026-12-01T10:00:00Z")));

        assertThat(seguimiento.acusados()).isZero();
        assertThat(seguimiento.pendientes()).isEqualTo(3);
        assertThat(seguimiento.total()).isEqualTo(3);
    }

    @Test
    void dadosSinAcuses_cuandoSeCalcula_entoncesTodosPendientes() {
        SeguimientoDeAcuses seguimiento = SeguimientoDeAcuses.de(VERSION_2, DOCENTES, List.of());

        assertThat(seguimiento.acusados()).isZero();
        assertThat(seguimiento.pendientes()).isEqualTo(3);
        assertThat(seguimiento.docentes()).allSatisfy(fila -> assertThat(fila.acuse()).isEmpty());
    }

    private static DocentesDeLaVersion.Docente docente(String identificacion, String nombre) {
        return new DocentesDeLaVersion.Docente(
                identificacion, nombre, Dedicacion.TC, HorasPorComponente.NINGUNA);
    }

    private static Acuse acuse(String identificacion, int version, String momento) {
        return Acuse.de(
                new Publicacion("2026-I", version, HASH, PUBLICADA, "secretaria.demo", false),
                identificacion,
                "docente.demo",
                Instant.parse(momento));
    }
}
