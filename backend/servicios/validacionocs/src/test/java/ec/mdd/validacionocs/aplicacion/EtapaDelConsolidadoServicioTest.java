package ec.mdd.validacionocs.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.mdd.validacionocs.dominio.ProcesoAprobacion;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.puertos.entrada.PermisoDeAjuste;
import ec.mdd.validacionocs.puertos.salida.RepositorioProceso;
import ec.mdd.validacionocs.puertos.salida.RepositorioProceso.EstadoCompartido;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Si el consolidado admite cambios según la etapa del proceso (#215, D-99, research §1 y §5). */
class EtapaDelConsolidadoServicioTest {

    private static final String PERIODO = "2026-I";
    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");

    private final RepositorioProceso procesos = mock(RepositorioProceso.class);
    private final EtapaDelConsolidadoServicio servicio = new EtapaDelConsolidadoServicio(procesos);

    @ParameterizedTest
    @EnumSource(TipoDeEtapa.class)
    void dadoElProcesoEnCadaEtapa_cuandoSePregunta_entoncesSigueLaRegla(TipoDeEtapa etapa) {
        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(Optional.of(new EstadoCompartido(etapa, CREADO)));

        assertThat(servicio.admiteCambios(PERIODO, CREADO))
                .isEqualTo(etapa.admiteCambiosEnElConsolidado());
    }

    @Test
    void dadoUnPeriodoSinProceso_cuandoSePregunta_entoncesAdmiteCambios() {
        when(procesos.estadoCompartido(PERIODO)).thenReturn(Optional.empty());

        assertThat(servicio.admiteCambios(PERIODO, CREADO)).isTrue();
    }

    @Test
    void dadoElProcesoDeOtroDistributivo_cuandoSePregunta_entoncesAdmiteCambios() {
        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(
                        Optional.of(
                                new EstadoCompartido(
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        Instant.parse("2026-10-01T15:00:00Z"))));

        assertThat(servicio.admiteCambios(PERIODO, CREADO)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(TipoDeEtapa.class)
    void dadoElProcesoEnCadaEtapa_cuandoSePideLaEtapa_entoncesEsLaSuya(TipoDeEtapa etapa) {
        // F08-H02 (D-125): Generación confirma horas de una unidad solo en BORRADOR_UNIDADES.
        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(Optional.of(new EstadoCompartido(etapa, CREADO)));

        assertThat(servicio.etapa(PERIODO, CREADO)).isEqualTo(etapa.name());
    }

    @Test
    void
            dadoUnPeriodoSinProcesoODeOtroDistributivo_cuandoSePideLaEtapa_entoncesEsLaDeLasCarreras() {
        when(procesos.estadoCompartido(PERIODO)).thenReturn(Optional.empty());
        assertThat(servicio.etapa(PERIODO, CREADO)).isEqualTo("BORRADOR_CARRERA");

        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(
                        Optional.of(
                                new EstadoCompartido(
                                        TipoDeEtapa.BORRADOR_UNIDADES,
                                        Instant.parse("2026-10-01T15:00:00Z"))));
        assertThat(servicio.etapa(PERIODO, CREADO)).isEqualTo("BORRADOR_CARRERA");
    }

    // F11-H01, D-127: si se puede ajustar.

    private static final Instant INICIO = Instant.parse("2026-11-20T15:00:00Z");
    private static final Set<String> VICERRECTOR = Set.of("VICERRECTOR");

    private ProcesoAprobacion enRevision(boolean conElRol) {
        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(Optional.of(new EstadoCompartido(TipoDeEtapa.EN_REVISION_VRA, CREADO)));
        ProcesoAprobacion proceso = mock(ProcesoAprobacion.class);
        when(proceso.admiteAjusteDe(any())).thenReturn(conElRol);
        when(proceso.inicioDeLaRevision()).thenReturn(Optional.of(INICIO));
        when(procesos.de(PERIODO)).thenReturn(Optional.of(proceso));
        return proceso;
    }

    @Test
    void dadoElDistributivoEnRevisionYElRol_cuandoSePreguntaPorElAjuste_entoncesConElInicio() {
        ProcesoAprobacion proceso = enRevision(true);

        assertThat(servicio.revisionParaAjustar(PERIODO, CREADO, VICERRECTOR))
                .isEqualTo(new PermisoDeAjuste("EN_REVISION_VRA", true, Optional.of(INICIO)));
        verify(proceso).admiteAjusteDe(argThat(quien -> quien.roles().equals(VICERRECTOR)));
    }

    @Test
    void dadoElDistributivoEnRevisionSinElRol_cuandoSePreguntaPorElAjuste_entoncesSinElRol() {
        enRevision(false);

        assertThat(servicio.revisionParaAjustar(PERIODO, CREADO, Set.of("RESPONSABLE")))
                .isEqualTo(new PermisoDeAjuste("EN_REVISION_VRA", false, Optional.of(INICIO)));
    }

    @ParameterizedTest
    @EnumSource(
            value = TipoDeEtapa.class,
            names = "EN_REVISION_VRA",
            mode = EnumSource.Mode.EXCLUDE)
    void dadoElDistributivoEnOtraEtapa_cuandoSePreguntaPorElAjuste_entoncesFuera(
            TipoDeEtapa etapa) {
        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(Optional.of(new EstadoCompartido(etapa, CREADO)));

        assertThat(servicio.revisionParaAjustar(PERIODO, CREADO, VICERRECTOR))
                .isEqualTo(new PermisoDeAjuste(etapa.name(), false, Optional.empty()));
        verify(procesos, never()).de(PERIODO);
    }

    @Test
    void dadoUnPeriodoSinProcesoODeOtroDistributivo_cuandoSePreguntaPorElAjuste_entoncesFuera() {
        when(procesos.estadoCompartido(PERIODO)).thenReturn(Optional.empty());
        assertThat(servicio.revisionParaAjustar(PERIODO, CREADO, VICERRECTOR))
                .isEqualTo(new PermisoDeAjuste("BORRADOR_CARRERA", false, Optional.empty()));

        when(procesos.estadoCompartido(PERIODO))
                .thenReturn(
                        Optional.of(
                                new EstadoCompartido(
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        Instant.parse("2026-10-01T15:00:00Z"))));
        assertThat(servicio.revisionParaAjustar(PERIODO, CREADO, VICERRECTOR))
                .isEqualTo(new PermisoDeAjuste("BORRADOR_CARRERA", false, Optional.empty()));
    }
}
