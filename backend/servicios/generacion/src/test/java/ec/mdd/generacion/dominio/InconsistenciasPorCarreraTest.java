package ec.mdd.generacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * El panel repartido por carrera para el tablero (D-133): cada inconsistencia en una sola carrera o
 * en «Sin carrera», así que la suma es el total del panel.
 */
class InconsistenciasPorCarreraTest {

    private static final Instant MOMENTO = Instant.parse("2026-12-03T15:00:00Z");

    @Test
    void dadoUnPanelVariado_cuandoSeReparte_entoncesCadaUnaEnSuCarreraYLaSumaEsElPanel() {
        VersionDistributivo version =
                new VersionDistributivo(
                        UUID.randomUUID(),
                        3,
                        EstadoDeVersion.EDITABLE,
                        List.of(),
                        List.of(
                                propuesta("POO", "A", "TDS", "D1"),
                                propuesta("BD", "A", "TDS", "D1"),
                                propuesta("CON", "A", "CON", "D2"),
                                propuesta("RED", "A", "RED", "D2")));
        List<EntradaDelPanel> entradas =
                List.of(
                        abierta(Severidad.DURA, paralelo("POO", "A")),
                        abierta(
                                Severidad.BLANDA,
                                new ObjetoAfectado(ObjetoAfectado.Clase.CARRERA, "CON", "CON")),
                        abierta(Severidad.DURA, docente("D1")),
                        abierta(Severidad.BLANDA, docente("D2")),
                        abierta(Severidad.BLANDA, docente("D3")),
                        abierta(Severidad.DURA, ObjetoAfectado.periodo("2026-I")),
                        justificada(paralelo("CON", "A")));
        PanelDeInconsistencias panel =
                new PanelDeInconsistencias("2026-I", true, Optional.of(version.id()), 3, entradas);

        InconsistenciasPorCarrera reparto =
                InconsistenciasPorCarrera.de(
                        panel,
                        version,
                        List.of(oferta("POO", "TDS"), oferta("CON", "CON"), oferta("RED", "RED")));

        assertThat(reparto.numero()).isEqualTo(3);
        // TDS: el paralelo de POO y el docente D1, que solo da clases en TDS. CON: la de la carrera
        // y la justificada de su paralelo. D2 da clases en dos carreras y D3 en ninguna: «Sin
        // carrera», con la del periodo.
        assertThat(reparto.carreras())
                .containsExactly(
                        new InconsistenciasPorCarrera.DeCarrera(Optional.of("TDS"), 2, 0, 0),
                        new InconsistenciasPorCarrera.DeCarrera(Optional.of("CON"), 0, 1, 1),
                        new InconsistenciasPorCarrera.DeCarrera(Optional.empty(), 1, 2, 0));
        int abiertas =
                reparto.carreras().stream()
                        .mapToInt(InconsistenciasPorCarrera.DeCarrera::abiertas)
                        .sum();
        assertThat(abiertas)
                .isEqualTo(panel.abiertas(Severidad.DURA) + panel.abiertas(Severidad.BLANDA));
    }

    @Test
    void dadoUnPanelSinInconsistencias_cuandoSeReparte_entoncesSinCarreras() {
        VersionDistributivo version =
                new VersionDistributivo(
                        UUID.randomUUID(), 1, EstadoDeVersion.EDITABLE, List.of(), List.of());
        PanelDeInconsistencias panel =
                new PanelDeInconsistencias("2026-I", true, Optional.of(version.id()), 1, List.of());

        assertThat(InconsistenciasPorCarrera.de(panel, version, List.of()).carreras()).isEmpty();
    }

    private static Propuesta propuesta(
            String asignatura, String paralelo, String carrera, String docente) {
        return new Propuesta(
                asignatura,
                paralelo,
                carrera,
                docente,
                "Docente " + docente,
                new Justificacion(TipoDeJustificacion.AFINIDAD, "Afín"),
                MOMENTO,
                "coordinacion.demo");
    }

    private static AsignaturaParalelo oferta(String asignatura, String carrera) {
        return new AsignaturaParalelo(
                new AsignaturaOfertada(asignatura, "Asignatura " + asignatura, "06", "061"),
                "A",
                carrera,
                new BigDecimal("4"),
                false,
                false);
    }

    private static ObjetoAfectado paralelo(String asignatura, String paralelo) {
        return new ObjetoAfectado(
                ObjetoAfectado.Clase.PARALELO, asignatura + "/" + paralelo, asignatura);
    }

    private static ObjetoAfectado docente(String identificacion) {
        return new ObjetoAfectado(ObjetoAfectado.Clase.DOCENTE, identificacion, identificacion);
    }

    private static EntradaDelPanel abierta(Severidad severidad, ObjetoAfectado objeto) {
        return new EntradaDelPanel(
                new InconsistenciaGlobal(
                        TipoDeInconsistencia.PROPORCION,
                        severidad,
                        objeto,
                        DatosDeLaInconsistencia.ninguno()),
                Optional.empty());
    }

    private static EntradaDelPanel justificada(ObjetoAfectado objeto) {
        return new EntradaDelPanel(
                new InconsistenciaGlobal(
                        TipoDeInconsistencia.PROPORCION,
                        Severidad.BLANDA,
                        objeto,
                        DatosDeLaInconsistencia.ninguno()),
                Optional.of(
                        new JustificacionDeInconsistencia(
                                TipoDeInconsistencia.PROPORCION,
                                objeto.clave(),
                                "Aceptada",
                                "consolidacion.demo",
                                MOMENTO)));
    }
}
