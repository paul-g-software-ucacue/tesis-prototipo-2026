package ec.mdd.plataforma.errores.nucleo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Quién ve todos los proyectos y quién solo los de su unidad (F08-H01, D-64, D-124, RF-03). */
class AlcanceDeUnidadTest {

    private static final List<String> LECTURA_DE_PROYECTOS =
            List.of(
                    "DOCENTES:LECTURA",
                    "CATALOGOS:LECTURA",
                    "DISTRIBUTIVO:LECTURA",
                    "PROYECTOS:LECTURA");
    private static final String UNIDAD = "UNIDAD_G-INV";
    private static final String PROYECTOS_PROPIO = "ALCANCE_PROPIO_PROYECTOS:LECTURA";
    private static final String PROYECTOS = "PERMISO_PROYECTOS:LECTURA";

    @Test
    void dadoSoloProyectosConAlcancePropioYUnidad_cuandoSePregunta_entoncesSoloEsa() {
        assertThat(
                        AlcanceDeUnidad.propia(
                                List.of(PROYECTOS, PROYECTOS_PROPIO, UNIDAD), LECTURA_DE_PROYECTOS))
                .contains("G-INV");
    }

    @Test
    void dadoAlcancePropioSinUnidad_cuandoSePregunta_entoncesUnidadSinIndicar() {
        assertThatThrownBy(
                        () ->
                                AlcanceDeUnidad.propia(
                                        List.of(PROYECTOS, PROYECTOS_PROPIO), LECTURA_DE_PROYECTOS))
                .isInstanceOf(UnidadSinIndicar.class);
    }

    @Test
    void dadoProyectosPropioYDocentesSobreTodo_cuandoSePregunta_entoncesVeTodos() {
        // Como un Coordinador de carrera que además fuera Gestor: vale el alcance más amplio.
        assertThat(
                        AlcanceDeUnidad.propia(
                                List.of(
                                        PROYECTOS,
                                        PROYECTOS_PROPIO,
                                        "PERMISO_DOCENTES:LECTURA",
                                        UNIDAD),
                                LECTURA_DE_PROYECTOS))
                .isEmpty();
    }

    @Test
    void dadoProyectosSobreTodo_cuandoSePregunta_entoncesVeTodos() {
        // Como el Responsable de consolidación.
        assertThat(AlcanceDeUnidad.propia(List.of(PROYECTOS), LECTURA_DE_PROYECTOS)).isEmpty();
    }

    @Test
    void dadoNingunoDeLosPermisos_cuandoSePregunta_entoncesVeTodos() {
        assertThat(AlcanceDeUnidad.propia(List.of("PERMISO_OFERTA:LECTURA"), LECTURA_DE_PROYECTOS))
                .isEmpty();
    }

    @Test
    void dadaUnaCarreraYNingunaUnidad_cuandoSePregunta_entoncesLaCarreraNoCuenta() {
        assertThatThrownBy(
                        () ->
                                AlcanceDeUnidad.propia(
                                        List.of(PROYECTOS, PROYECTOS_PROPIO, "CARRERA_DS-01"),
                                        LECTURA_DE_PROYECTOS))
                .isInstanceOf(UnidadSinIndicar.class);
    }

    @Test
    void dadasSinAutoridades_cuandoSePregunta_entoncesVeTodos() {
        assertThat(AlcanceDeUnidad.propia(List.of(), LECTURA_DE_PROYECTOS)).isEmpty();
    }
}
