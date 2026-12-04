package ec.mdd.firma.adaptadores.salida;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ec.mdd.firma.dominio.ParcialLeido;
import ec.mdd.generacion.puertos.entrada.ContenidoDeParcial;
import ec.mdd.generacion.puertos.entrada.ParcialParaElPdf;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** El parcial de Generación en los tipos de Firma (F09-H01, principio V). */
class ContenidoDeParcialDesdeGeneracionTest {

    @Test
    void dadoElParcialDeGeneracion_cuandoSeLee_entoncesPasaCadaDatoATiposDeFirma() {
        ParcialParaElPdf.Horas horas =
                new ParcialParaElPdf.Horas(
                        new BigDecimal("4"),
                        BigDecimal.ONE,
                        BigDecimal.ZERO,
                        new BigDecimal("2"),
                        BigDecimal.ZERO);
        ContenidoDeParcial generacion = mock(ContenidoDeParcial.class);
        when(generacion.contenido("2026-I", "TDS"))
                .thenReturn(
                        new ParcialParaElPdf(
                                "2026-I",
                                "TDS",
                                "DESARROLLO DE SOFTWARE",
                                2,
                                "e".repeat(64),
                                3,
                                horas,
                                List.of(
                                        new ParcialParaElPdf.Docente(
                                                "0100000001",
                                                "PÉREZ ANA",
                                                List.of(
                                                        new ParcialParaElPdf.Asignatura(
                                                                "POO-204",
                                                                "Programación",
                                                                "A",
                                                                new BigDecimal("4"),
                                                                "EXCEPCION",
                                                                "Experiencia")),
                                                List.of(
                                                        new ParcialParaElPdf.Actividad(
                                                                "Proyecto",
                                                                "VINCULACION",
                                                                "VIN-1",
                                                                "Huertos",
                                                                new BigDecimal("2"))),
                                                horas))));

        ParcialLeido leido =
                new ContenidoDeParcialDesdeGeneracion(generacion).contenido("2026-I", "TDS");

        assertThat(leido.version()).isEqualTo(2);
        assertThat(leido.hash()).isEqualTo("e".repeat(64));
        assertThat(leido.nombreCarrera()).isEqualTo("DESARROLLO DE SOFTWARE");
        assertThat(leido.paralelos()).isEqualTo(3);
        assertThat(leido.horas().total()).isEqualByComparingTo("7");
        ParcialLeido.Docente docente = leido.docentes().getFirst();
        assertThat(docente.nombre()).isEqualTo("PÉREZ ANA");
        assertThat(docente.asignaturas())
                .containsExactly(
                        new ParcialLeido.Asignatura(
                                "POO-204",
                                "Programación",
                                "A",
                                new BigDecimal("4"),
                                "EXCEPCION",
                                "Experiencia"));
        assertThat(docente.actividades())
                .containsExactly(
                        new ParcialLeido.Actividad(
                                "Proyecto",
                                "VINCULACION",
                                "VIN-1",
                                "Huertos",
                                new BigDecimal("2")));
    }
}
