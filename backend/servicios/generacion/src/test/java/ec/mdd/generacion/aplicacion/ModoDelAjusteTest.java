package ec.mdd.generacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.TipoDeAjuste;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Cómo el modo del ajuste convierte el cambio de cada operación en un ajuste (F11-H01, D-127): el
 * dueño, el docente, el objeto, lo anterior y lo nuevo.
 */
class ModoDelAjusteTest {

    private static final String PERIODO = "2026-I";
    private static final Instant CREADO = Instant.parse("2026-10-01T15:00:00Z");
    private static final Instant INICIO = Instant.parse("2026-11-20T15:00:00Z");
    private static final Instant AHORA = Instant.parse("2026-11-21T15:00:00Z");
    private static final UUID VERSION = UUID.randomUUID();
    private static final UUID NUEVA = UUID.randomUUID();

    private final RepositorioDistributivos distributivos = mock(RepositorioDistributivos.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final EtapaDelConsolidado etapas = mock(EtapaDelConsolidado.class);

    private Ajuste registrar(CambioDeDistributivo cambio) {
        VersionDistributivo vigente =
                new VersionDistributivo(VERSION, 2, EstadoDeVersion.EDITABLE, List.of(), List.of());
        when(distributivos.creadoEn(PERIODO)).thenReturn(Optional.of(CREADO));
        when(distributivos.motivoDe(PERIODO, 2)).thenReturn(Optional.empty());
        when(distributivos.creadaEn(PERIODO, 2)).thenReturn(Optional.empty());
        when(distributivos.crearVersionNueva(VERSION, MotivoDeVersion.AJUSTE, "vra", AHORA))
                .thenReturn(NUEVA);
        when(etapas.revisionParaAjustar(PERIODO, CREADO, Set.of("VICERRECTOR")))
                .thenReturn(new RevisionParaAjustar.Permitida(INICIO));
        ModoDelAjuste modo =
                new ModoDelAjuste(
                        PERIODO,
                        "vra",
                        Set.of("VICERRECTOR"),
                        new MotivoDelAjuste("Corrección pedida por el Consejo"),
                        distributivos,
                        registro,
                        etapas,
                        AHORA);
        modo.exigir(vigente);
        assertThat(modo.destino(vigente)).isEqualTo(NUEVA);
        // A lo sumo una versión por ajuste, aunque se pida otra vez.
        assertThat(modo.destino(vigente)).isEqualTo(NUEVA);
        modo.registrar(cambio);
        ArgumentCaptor<Ajuste> ajuste = ArgumentCaptor.forClass(Ajuste.class);
        verify(distributivos).guardarAjuste(eq(NUEVA), ajuste.capture());
        return ajuste.getValue();
    }

    private static CambioDeDistributivo cambio(
            CambioDeDistributivo.Accion accion,
            Map<String, Object> detalle,
            Map<String, Object> anterior,
            Map<String, Object> nuevo) {
        return new CambioDeDistributivo(AHORA, "vra", accion, detalle, anterior, nuevo);
    }

    @Test
    void dadaUnaPropuestaQuitada_cuandoSeRegistra_entoncesElDocenteEsElQuitado() {
        Ajuste ajuste =
                registrar(
                        cambio(
                                CambioDeDistributivo.Accion.PROPUESTA_QUITADA,
                                Map.of(
                                        "periodo", PERIODO,
                                        "carrera", "TDS",
                                        "asignatura", "POO-204",
                                        "paralelo", "A"),
                                Map.of("docente", "0109990234", "justificacion", "AFINIDAD"),
                                Map.of()));

        assertThat(ajuste.tipo()).isEqualTo(TipoDeAjuste.PROPUESTA_QUITADA);
        assertThat(ajuste.laCarrera()).contains("TDS");
        assertThat(ajuste.docente()).isEqualTo("0109990234");
        assertThat(ajuste.objeto()).isEqualTo(Map.of("asignatura", "POO-204", "paralelo", "A"));
        assertThat(ajuste.anterior())
                .isEqualTo(Map.of("docente", "0109990234", "justificacion", "AFINIDAD"));
        assertThat(ajuste.nuevo()).isEmpty();
    }

    @Test
    void dadaUnaActividadDeUnidad_cuandoSeRegistra_entoncesEsDeLaUnidadConSuProyecto() {
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("periodo", PERIODO);
        detalle.put("unidad", "G-INV");
        detalle.put("docente", "0109990234");
        detalle.put("actividad", "141-a");
        detalle.put("proyecto", "INV-2026-02");
        Ajuste ajuste =
                registrar(
                        cambio(
                                CambioDeDistributivo.Accion.ACTIVIDAD_GUARDADA,
                                detalle,
                                Map.of("horas", "3"),
                                Map.of("horas", "4")));

        assertThat(ajuste.laUnidad()).contains("G-INV");
        assertThat(ajuste.laCarrera()).isEmpty();
        assertThat(ajuste.objeto())
                .isEqualTo(Map.of("actividad", "141-a", "proyecto", "INV-2026-02"));
        assertThat(ajuste.anterior()).isEqualTo(Map.of("horas", "3"));
        assertThat(ajuste.nuevo()).isEqualTo(Map.of("horas", "4"));
    }

    @Test
    void dadaUnaJustificacion_cuandoSeRegistra_entoncesSinDuenoConElTipoYElObjeto() {
        Ajuste ajuste =
                registrar(
                        cambio(
                                CambioDeDistributivo.Accion.INCONSISTENCIA_JUSTIFICADA,
                                Map.of(
                                        "periodo",
                                        PERIODO,
                                        "version",
                                        2,
                                        "tipo",
                                        "EXCEPCION_DE_AFINIDAD",
                                        "objeto",
                                        "POO-204/A"),
                                Map.of(),
                                Map.of("texto", "Corrección pedida por el Consejo")));

        assertThat(ajuste.laCarrera()).isEmpty();
        assertThat(ajuste.laUnidad()).isEmpty();
        assertThat(ajuste.docente()).isNull();
        assertThat(ajuste.objeto())
                .isEqualTo(Map.of("tipo", "EXCEPCION_DE_AFINIDAD", "objeto", "POO-204/A"));
        ArgumentCaptor<CambioDeDistributivo> entrada =
                ArgumentCaptor.forClass(CambioDeDistributivo.class);
        verify(registro).registrar(entrada.capture());
        assertThat(entrada.getValue().detalle())
                .containsEntry("version", 3)
                .containsEntry("versionCreada", true)
                .doesNotContainKeys("carrera", "unidad", "docente");
    }
}
