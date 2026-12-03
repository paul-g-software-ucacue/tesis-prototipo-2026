package ec.mdd.docentes.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** De qué gestión autorizada es cada tipo de proyecto (F08-H01, D-124), sin dobles. */
class TipoDeProyectoTest {

    @Test
    void dadoUnProyectoDeInvestigacion_cuandoSePideSuGestion_entoncesEsLaG07() {
        assertThat(TipoDeProyecto.INVESTIGACION.gestion()).isEqualTo("G07");
    }

    @ParameterizedTest
    @EnumSource(
            value = TipoDeProyecto.class,
            names = {"VINCULACION", "PRACTICAS_PREPROFESIONALES", "SERVICIO_COMUNITARIO"})
    void dadoUnProyectoQueNoEsDeInvestigacion_cuandoSePideSuGestion_entoncesEsLaG06(
            TipoDeProyecto tipo) {
        assertThat(tipo.gestion()).isEqualTo("G06");
    }
}
