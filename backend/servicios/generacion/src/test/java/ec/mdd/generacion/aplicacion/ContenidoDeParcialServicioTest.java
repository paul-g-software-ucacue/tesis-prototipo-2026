package ec.mdd.generacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.AsignaturaOfertada;
import ec.mdd.generacion.dominio.AsignaturaParalelo;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.ContenidoDelParcial;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.EstadoDelParcial;
import ec.mdd.generacion.dominio.Justificacion;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.Propuesta;
import ec.mdd.generacion.dominio.TipoDeJustificacion;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.DistributivoNoEncontrado;
import ec.mdd.generacion.puertos.entrada.ParcialParaElPdf;
import ec.mdd.generacion.puertos.salida.DatosParaElDocumento;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** El contenido del parcial de una carrera para su PDF (F09-H01, contracts/generacion.md). */
class ContenidoDeParcialServicioTest {

    private static final String PERIODO = "2026-I";
    private static final UUID ID = UUID.fromString("6f1c2d4e-8a9b-4c3d-9e1f-0a2b3c4d5e6f");
    private static final Instant MOMENTO = Instant.parse("2026-11-01T15:00:00Z");

    private final RepositorioDistributivos distributivos = mock(RepositorioDistributivos.class);
    private final DatosParaSugerencia oferta = mock(DatosParaSugerencia.class);
    private final DatosParaElDocumento datos = mock(DatosParaElDocumento.class);
    private final ContenidoDeParcialServicio servicio =
            new ContenidoDeParcialServicio(distributivos, oferta, datos);

    @BeforeEach
    void conLaOfertaYLosNombres() {
        when(oferta.ofertaDelPeriodo(PERIODO))
                .thenReturn(
                        Optional.of(
                                List.of(
                                        paralelo("POO-204", "Programación", "A", "TDS", false),
                                        paralelo("BD-301", "Bases de datos", "A", "TDS", false),
                                        paralelo("RED-101", "Redes", "B", "TDS", true),
                                        paralelo("MAT-101", "Cálculo", "A", "ISW", false))));
        when(datos.nombresDeCarreras()).thenReturn(Map.of("TDS", "DESARROLLO DE SOFTWARE"));
    }

    @Test
    void dadoElParcialDeUnaCarrera_cuandoSePideSuContenido_entoncesElHashEsElDelEnvio() {
        VersionDistributivo version = version(EstadoDeVersion.EDITABLE);
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.of(version));

        ParcialParaElPdf contenido = servicio.contenido(PERIODO, "TDS");

        // El mismo hash que marcarParcialEnviado devuelve y guarda la transición (D-95).
        assertThat(contenido.hash())
                .isEqualTo(ContenidoDelParcial.de(PERIODO, "TDS", version).hash());
        assertThat(contenido.periodo()).isEqualTo(PERIODO);
        assertThat(contenido.carrera()).isEqualTo("TDS");
        assertThat(contenido.nombreCarrera()).isEqualTo("DESARROLLO DE SOFTWARE");
        assertThat(contenido.version()).isEqualTo(2);
        // Las dos vigentes de la carrera; la retirada y la de otra carrera no cuentan.
        assertThat(contenido.paralelos()).isEqualTo(2);
    }

    @Test
    void dadoElParcial_cuandoSePideSuContenido_entoncesSoloSusDocentesConSusAsignaciones() {
        when(distributivos.vigenteDe(PERIODO))
                .thenReturn(Optional.of(version(EstadoDeVersion.EDITABLE)));

        ParcialParaElPdf contenido = servicio.contenido(PERIODO, "TDS");

        // Por nombre; PEREZ solo tiene una actividad de ISW y no es de este parcial.
        assertThat(contenido.docentes())
                .extracting(ParcialParaElPdf.Docente::nombre)
                .containsExactly("ARIAS ANA", "ZAMBRANO LUIS");
        ParcialParaElPdf.Docente zambrano = contenido.docentes().get(1);
        assertThat(zambrano.identificacion()).isEqualTo("0102030405");
        assertThat(zambrano.asignaturas())
                .containsExactly(
                        new ParcialParaElPdf.Asignatura(
                                "BD-301",
                                "Bases de datos",
                                "A",
                                new BigDecimal("4"),
                                "AFINIDAD",
                                null),
                        new ParcialParaElPdf.Asignatura(
                                "POO-204",
                                "Programación",
                                "A",
                                new BigDecimal("4"),
                                "EXCEPCION",
                                "Dictó la materia tres años"));
        assertThat(zambrano.actividades())
                .containsExactly(
                        new ParcialParaElPdf.Actividad(
                                "Proyecto de vinculación",
                                "VINCULACION",
                                "VIN-2026-01",
                                "Huertos escolares",
                                new BigDecimal("3")),
                        new ParcialParaElPdf.Actividad(
                                "Tutorías", "OTRAS_DOCENCIA", null, null, new BigDecimal("4")));
        assertThat(zambrano.horas().clase()).isEqualByComparingTo("8");
        assertThat(zambrano.horas().otrasDocencia()).isEqualByComparingTo("4");
        assertThat(zambrano.horas().vinculacion()).isEqualByComparingTo("3");
        assertThat(contenido.horas().clase()).isEqualByComparingTo("8");
        assertThat(contenido.horas().otrasDocencia()).isEqualByComparingTo("6");
        assertThat(contenido.horas().vinculacion()).isEqualByComparingTo("3");
        assertThat(contenido.horas().investigacion()).isEqualByComparingTo("0");
    }

    @Test
    void dadaLaVersionCongeladaPorElUltimoParcial_cuandoSePideElContenido_entoncesRespondeIgual() {
        VersionDistributivo editable = version(EstadoDeVersion.EDITABLE);
        when(distributivos.vigenteDe(PERIODO))
                .thenReturn(Optional.of(version(EstadoDeVersion.CONGELADA)));

        ParcialParaElPdf contenido = servicio.contenido(PERIODO, "TDS");

        assertThat(contenido.hash())
                .isEqualTo(ContenidoDelParcial.de(PERIODO, "TDS", editable).hash());
        assertThat(contenido.docentes()).hasSize(2);
    }

    @Test
    void dadoUnParcialSinAsignaciones_cuandoSePideSuContenido_entoncesSinDocentesYEnCero() {
        when(distributivos.vigenteDe(PERIODO))
                .thenReturn(Optional.of(version(EstadoDeVersion.EDITABLE)));

        ParcialParaElPdf contenido = servicio.contenido(PERIODO, "ENF");

        assertThat(contenido.docentes()).isEmpty();
        assertThat(contenido.paralelos()).isZero();
        assertThat(contenido.horas().clase()).isEqualByComparingTo("0");
        assertThat(contenido.horas().gestion()).isEqualByComparingTo("0");
        // Sin nombre en Académico: el código.
        assertThat(contenido.nombreCarrera()).isEqualTo("ENF");
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSePideElContenido_entoncesDistributivoNoEncontrado() {
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.contenido(PERIODO, "TDS"))
                .isInstanceOf(DistributivoNoEncontrado.class);
    }

    private static VersionDistributivo version(EstadoDeVersion estado) {
        return new VersionDistributivo(
                ID,
                2,
                estado,
                List.of(
                        new ParcialCarrera("TDS", EstadoDelParcial.ENVIADO),
                        new ParcialCarrera("ISW", EstadoDelParcial.EN_ELABORACION),
                        new ParcialCarrera("ENF", EstadoDelParcial.ENVIADO)),
                List.of(
                        propuesta(
                                "POO-204",
                                "TDS",
                                TipoDeJustificacion.EXCEPCION,
                                "Dictó la materia tres años"),
                        propuesta("BD-301", "TDS", TipoDeJustificacion.AFINIDAD, null),
                        propuesta("MAT-101", "ISW", TipoDeJustificacion.AFINIDAD, null)),
                List.of(
                        actividad(
                                "TDS",
                                "0102030405",
                                "ZAMBRANO LUIS",
                                "Tutorías",
                                Componente.OTRAS_DOCENCIA,
                                null,
                                null,
                                "4"),
                        actividad(
                                "TDS",
                                "0102030405",
                                "ZAMBRANO LUIS",
                                "Proyecto de vinculación",
                                Componente.VINCULACION,
                                "VIN-2026-01",
                                "Huertos escolares",
                                "3"),
                        actividad(
                                "TDS",
                                "0909090909",
                                "ARIAS ANA",
                                "Planificación",
                                Componente.OTRAS_DOCENCIA,
                                null,
                                null,
                                "2"),
                        actividad(
                                "ISW",
                                "0808080808",
                                "PEREZ JUAN",
                                "Tutorías",
                                Componente.OTRAS_DOCENCIA,
                                null,
                                null,
                                "2")));
    }

    private static Propuesta propuesta(
            String asignatura, String carrera, TipoDeJustificacion tipo, String texto) {
        return new Propuesta(
                asignatura,
                "A",
                carrera,
                "0102030405",
                "ZAMBRANO LUIS",
                new Justificacion(tipo, texto),
                MOMENTO,
                "coordinacion.demo");
    }

    private static ActividadNoLectiva actividad(
            String carrera,
            String docente,
            String nombre,
            String actividad,
            Componente componente,
            String proyecto,
            String nombreProyecto,
            String horas) {
        return new ActividadNoLectiva(
                carrera,
                docente,
                nombre,
                actividad.substring(0, 3),
                actividad,
                componente,
                proyecto,
                nombreProyecto,
                new BigDecimal(horas),
                MOMENTO,
                "coordinacion.demo");
    }

    private static AsignaturaParalelo paralelo(
            String codigo, String nombre, String paralelo, String carrera, boolean retirada) {
        return new AsignaturaParalelo(
                new AsignaturaOfertada(codigo, nombre, "06", "061"),
                paralelo,
                carrera,
                new BigDecimal("4"),
                false,
                retirada,
                false);
    }
}
