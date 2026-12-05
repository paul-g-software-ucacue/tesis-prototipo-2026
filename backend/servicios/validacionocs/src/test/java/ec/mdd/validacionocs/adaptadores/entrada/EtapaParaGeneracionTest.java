package ec.mdd.validacionocs.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.validacionocs.puertos.entrada.ConsultarEtapaDelConsolidado;
import ec.mdd.validacionocs.puertos.entrada.PermisoDeAjuste;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** La respuesta de Aprobación, en los términos de Generación (F11-H01, D-127). */
class EtapaParaGeneracionTest {

    private static final String PERIODO = "2026-I";
    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");
    private static final Instant INICIO = Instant.parse("2026-11-20T15:00:00Z");
    private static final Set<String> ROLES = Set.of("VICERRECTOR");

    private final ConsultarEtapaDelConsolidado consultar = mock(ConsultarEtapaDelConsolidado.class);
    private final EtapaParaGeneracion etapas = new EtapaParaGeneracion(consultar);

    private RevisionParaAjustar con(PermisoDeAjuste permiso) {
        when(consultar.revisionParaAjustar(PERIODO, CREADO, ROLES)).thenReturn(permiso);
        return etapas.revisionParaAjustar(PERIODO, CREADO, ROLES);
    }

    @Test
    void dadaLaRevisionConElRol_cuandoSeTraduce_entoncesPermitidaConElInicio() {
        assertThat(con(new PermisoDeAjuste("EN_REVISION_VRA", true, Optional.of(INICIO))))
                .isEqualTo(new RevisionParaAjustar.Permitida(INICIO));
    }

    @Test
    void dadaLaRevisionSinElRol_cuandoSeTraduce_entoncesRolDeOtraEtapa() {
        assertThat(con(new PermisoDeAjuste("EN_REVISION_VRA", false, Optional.of(INICIO))))
                .isEqualTo(new RevisionParaAjustar.RolDeOtraEtapa());
    }

    @Test
    void dadaOtraEtapa_cuandoSeTraduce_entoncesFueraConLaEtapa() {
        assertThat(con(new PermisoDeAjuste("EN_CONSOLIDACION", false, Optional.empty())))
                .isEqualTo(new RevisionParaAjustar.FueraDeLaRevision("EN_CONSOLIDACION"));
    }
}
