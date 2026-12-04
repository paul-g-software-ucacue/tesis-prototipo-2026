package ec.mdd.generacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * La planificación de la unidad (F08-H02, D-125), sin dobles: el dueño de la actividad, la
 * planificación en la versión, el tope común de las horas aprobadas, el hash, las horas por
 * carrera, el consolidado y lo congelado.
 */
class PlanificacionDeUnidadTest {

    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000065");
    private static final Instant MOMENTO = Instant.parse("2026-12-02T15:00:00Z");
    private static final String DOCENTE = "0109990234";
    private static final String PROYECTO = "INV-2026-02";

    // --- El dueño de la actividad ---

    @Test
    void dadaUnaActividadDeUnidad_cuandoSeCrea_entoncesTieneUnidadYNoCarrera() {
        ActividadNoLectiva una = deUnidad("G-INV", "4");

        assertThat(una.unidad()).isEqualTo("G-INV");
        assertThat(una.carrera()).isNull();
        assertThat(una.esDeUnidad("G-INV", DOCENTE, "141-a", PROYECTO)).isTrue();
        assertThat(una.esDeUnidad("G-VIN", DOCENTE, "141-a", PROYECTO)).isFalse();
        assertThat(una.esDe("G-INV", DOCENTE, "141-a", PROYECTO)).isFalse();
    }

    @Test
    void dadaUnaActividadConDosDuenosOSinDueno_cuandoSeCrea_entoncesSeRechaza() {
        assertThatThrownBy(() -> conDuenos("TDS", "G-INV", PROYECTO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> conDuenos(null, null, PROYECTO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadaUnaActividadDeUnidadSinProyecto_cuandoSeCrea_entoncesSeRechaza() {
        assertThatThrownBy(() -> conDuenos(null, "G-INV", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- La planificación en la versión ---

    @Test
    void dadaUnaVersionConPlanificacion_cuandoSeBusca_entoncesLaEncuentra() {
        VersionDistributivo version =
                version(List.of(), List.of(new PlanificacionDeUnidad("G-INV")));

        assertThat(version.planificacionDe("G-INV")).isPresent();
        assertThat(version.planificacionDe("G-VIN")).isEmpty();
    }

    @Test
    void
            dadaUnaActividadDeUnidad_cuandoSeAplica_entoncesNoReemplazaLaDeUnaCarreraConLaMismaLlave() {
        ActividadNoLectiva deCarrera = deCarrera("TDS", "4");
        ActividadNoLectiva deLaUnidad = deUnidad("G-INV", "3");
        VersionDistributivo version = version(List.of(deCarrera), List.of());

        VersionDistributivo con = version.conActividad(deLaUnidad);

        assertThat(con.actividades()).containsExactly(deCarrera, deLaUnidad);
        assertThat(con.conActividad(deUnidad("G-INV", "5")).actividades())
                .extracting(ActividadNoLectiva::horas)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("4"), new BigDecimal("5"));
        assertThat(con.actividadDeUnidad("G-INV", DOCENTE, "141-a", PROYECTO)).contains(deLaUnidad);
        assertThat(con.actividadDe("TDS", DOCENTE, "141-a", PROYECTO)).contains(deCarrera);
    }

    // --- El tope común ---

    @Test
    void dadasHorasDeCarreraYDeUnidad_cuandoSeSumanContraElProyecto_entoncesCuentanLasDos() {
        VersionDistributivo version =
                version(List.of(deCarrera("TDS", "4"), deUnidad("G-INV", "3")), List.of());

        assertThat(version.horasContraProyecto(DOCENTE, PROYECTO)).isEqualByComparingTo("7");
        assertThat(version.horasContraProyecto(DOCENTE, "OTRO")).isEqualByComparingTo("0");
        assertThat(version.horasContraProyecto("0109990010", PROYECTO)).isEqualByComparingTo("0");
    }

    @Test
    void dadoElTopeJusto_cuandoSeExige_entoncesPasaYPorUnCentesimoMasFalla() {
        VersionDistributivo base = version(List.of(deCarrera("TDS", "4")), List.of());
        ProyectoDelDocente diez = proyecto("10");

        base.exigirTopeDelProyecto(diez, deUnidad("G-INV", "6"));
        // Corregir la misma confirmación no cuenta la anterior.
        base.conActividad(deUnidad("G-INV", "5"))
                .exigirTopeDelProyecto(diez, deUnidad("G-INV", "6"));

        assertThatThrownBy(() -> base.exigirTopeDelProyecto(diez, deUnidad("G-INV", "6.01")))
                .isInstanceOfSatisfying(
                        HorasDelProyectoExcedidas.class,
                        error -> {
                            assertThat(error.aprobadas()).isEqualByComparingTo("10");
                            assertThat(error.asignadas()).isEqualByComparingTo("4");
                        });
    }

    @Test
    void dadoUnProyectoSinHorasAprobadas_cuandoSeExige_entoncesNoHayTope() {
        version(List.of(deUnidad("G-INV", "40")), List.of())
                .exigirTopeDelProyecto(
                        new ProyectoDelDocente(PROYECTO, "Un proyecto", "INVESTIGACION"),
                        deUnidad("G-INV", "1"));
    }

    // --- El hash ---

    @Test
    void dadaUnaVersionSinPlanificaciones_cuandoSeCalculaSuHash_entoncesEsElDeSusParciales() {
        VersionDistributivo version = version(List.of(deCarrera("TDS", "4")), List.of());

        assertThat(ContenidoDelParcial.hashDeLaVersion("2026-I", version))
                .isEqualTo(
                        ContenidoDelParcial.hashDelDistributivo(
                                "2026-I",
                                1,
                                Map.of(
                                        "TDS",
                                        ContenidoDelParcial.de("2026-I", "TDS", version).hash())));
    }

    @Test
    void dadaUnaPlanificacion_cuandoSeCalculaElHash_entoncesLaSumaConSuClave() {
        VersionDistributivo sin = version(List.of(deCarrera("TDS", "4")), List.of());
        VersionDistributivo con =
                version(
                        List.of(deCarrera("TDS", "4"), deUnidad("G-INV", "3")),
                        List.of(new PlanificacionDeUnidad("G-INV")));

        assertThat(ContenidoDelParcial.hashDeLaVersion("2026-I", con))
                .isNotEqualTo(ContenidoDelParcial.hashDeLaVersion("2026-I", sin))
                .isEqualTo(
                        ContenidoDelParcial.hashDelDistributivo(
                                "2026-I",
                                1,
                                Map.of(
                                        "TDS",
                                        ContenidoDelParcial.de("2026-I", "TDS", con).hash(),
                                        "UNIDAD:G-INV",
                                        ContenidoDelParcial.deLaUnidad("2026-I", "G-INV", con)
                                                .hash())));
        // El parcial de la carrera no cambia con las horas de la unidad.
        assertThat(ContenidoDelParcial.de("2026-I", "TDS", con).hash())
                .isEqualTo(ContenidoDelParcial.de("2026-I", "TDS", sin).hash());
        assertThat(ContenidoDelParcial.deLaUnidad("2026-I", "G-INV", con).canonico())
                .contains("\"unidad\":\"G-INV\"")
                .contains(PROYECTO);
    }

    // --- Las horas por carrera y el consolidado ---

    @Test
    void dadaUnaActividadDeUnidad_cuandoSeCalculanLasHorasDeUnaCarrera_entoncesCuentaComoDeOtra() {
        AsignaturaParalelo mirado = paralelo("TDS");

        Map<String, HorasDelDocente> horas =
                HorasDelPeriodo.calcular(
                        List.of(), List.of(deUnidad("G-INV", "3")), List.of(mirado), mirado);

        assertThat(horas.get(DOCENTE).asignadas()).isEqualByComparingTo("3");
        assertThat(horas.get(DOCENTE).enOtrasCarreras()).isEqualByComparingTo("3");
    }

    @Test
    void dadaUnaActividadDeUnidad_cuandoSeArmaElConsolidado_entoncesNoEntraEnNingunaCarrera() {
        VersionDistributivo version =
                version(
                        List.of(deCarrera("TDS", "4"), deUnidad("G-INV", "3")),
                        List.of(new PlanificacionDeUnidad("G-INV")));

        ConsolidadoDelPeriodo consolidado =
                ConsolidadoDelPeriodo.armar(
                        new PanelDeInconsistencias("2026-I", true, Optional.of(ID), 1, List.of()),
                        version,
                        List.of(paralelo("TDS")),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty());

        assertThat(consolidado.carreras().getFirst().horas().investigacion())
                .isEqualByComparingTo("4");
        assertThat(consolidado.totales().investigacion()).isEqualByComparingTo("7");
    }

    // --- Lo congelado ---

    @Test
    void dadaUnaActividadCongeladaDeUnidad_cuandoSeCrea_entoncesTieneUnidadYNoCarrera() {
        ActividadCongelada congelada =
                new ActividadCongelada(
                        "141-a",
                        "Investigar",
                        Componente.INVESTIGACION,
                        null,
                        "G-INV",
                        PROYECTO,
                        "Un proyecto",
                        new BigDecimal("3"));

        assertThat(congelada.unidad()).isEqualTo("G-INV");
        assertThatThrownBy(
                        () ->
                                new ActividadCongelada(
                                        "141-a",
                                        "Investigar",
                                        Componente.INVESTIGACION,
                                        null,
                                        null,
                                        PROYECTO,
                                        "Un proyecto",
                                        new BigDecimal("3")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- Ayudas ---

    private static VersionDistributivo version(
            List<ActividadNoLectiva> actividades, List<PlanificacionDeUnidad> planificaciones) {
        return new VersionDistributivo(
                ID,
                1,
                EstadoDeVersion.EDITABLE,
                List.of(ParcialCarrera.nuevo("TDS")),
                List.of(),
                actividades,
                planificaciones);
    }

    private static ActividadNoLectiva deCarrera(String carrera, String horas) {
        return conDuenos(carrera, null, PROYECTO, horas);
    }

    private static ActividadNoLectiva deUnidad(String unidad, String horas) {
        return ActividadNoLectiva.deUnidad(
                unidad,
                DOCENTE,
                "DOCENTE FICTICIO",
                "141-a",
                "Investigar",
                Componente.INVESTIGACION,
                PROYECTO,
                "Un proyecto",
                new BigDecimal(horas),
                MOMENTO,
                "gestion.demo");
    }

    private static ActividadNoLectiva conDuenos(String carrera, String unidad, String proyecto) {
        return conDuenos(carrera, unidad, proyecto, "4");
    }

    private static ActividadNoLectiva conDuenos(
            String carrera, String unidad, String proyecto, String horas) {
        return new ActividadNoLectiva(
                carrera,
                unidad,
                DOCENTE,
                "DOCENTE FICTICIO",
                "141-a",
                "Investigar",
                Componente.INVESTIGACION,
                proyecto,
                proyecto == null ? null : "Un proyecto",
                new BigDecimal(horas),
                MOMENTO,
                "alguien");
    }

    private static ProyectoDelDocente proyecto(String horas) {
        return new ProyectoDelDocente(
                PROYECTO, "Un proyecto", "INVESTIGACION", new BigDecimal(horas), "G-INV");
    }

    private static AsignaturaParalelo paralelo(String carrera) {
        return new AsignaturaParalelo(
                new AsignaturaOfertada("POO", "POO", "06", "061"),
                "A",
                carrera,
                new BigDecimal("4"),
                false,
                false);
    }
}
