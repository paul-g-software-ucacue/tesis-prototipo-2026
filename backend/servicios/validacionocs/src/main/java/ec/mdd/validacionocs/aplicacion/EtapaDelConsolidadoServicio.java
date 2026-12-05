package ec.mdd.validacionocs.aplicacion;

import ec.mdd.validacionocs.dominio.ProcesoAprobacion;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.puertos.entrada.ConsultarEtapaDelConsolidado;
import ec.mdd.validacionocs.puertos.entrada.PermisoDeAjuste;
import ec.mdd.validacionocs.puertos.salida.RepositorioProceso;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/**
 * Si el consolidado admite cambios, según la etapa del proceso de aprobación (#215, D-99). Lee la
 * etapa con un bloqueo compartido: dentro de la transacción de Generación, un envío a revisión
 * simultáneo espera a que termine (research §2). Sin proceso, o con el de un distributivo anterior,
 * el distributivo está en BORRADOR_CARRERA y admite cambios (research §5).
 */
public final class EtapaDelConsolidadoServicio implements ConsultarEtapaDelConsolidado {

    /** El usuario con el que se pregunta por los roles: solo cuentan los roles (D-127). */
    private static final String AJUSTE = "ajuste";

    private final RepositorioProceso procesos;

    /** Recibe los procesos. */
    public EtapaDelConsolidadoServicio(RepositorioProceso procesos) {
        this.procesos = procesos;
    }

    @Override
    public boolean admiteCambios(String periodo, Instant distributivoCreadoEn) {
        return procesos.estadoCompartido(periodo)
                .filter(uno -> uno.distributivoCreadoEn().equals(distributivoCreadoEn))
                .map(uno -> uno.estado().admiteCambiosEnElConsolidado())
                .orElse(true);
    }

    @Override
    public String etapa(String periodo, Instant distributivoCreadoEn) {
        return procesos.estadoCompartido(periodo)
                .filter(uno -> uno.distributivoCreadoEn().equals(distributivoCreadoEn))
                .map(uno -> uno.estado().name())
                .orElse(TipoDeEtapa.BORRADOR_CARRERA.name());
    }

    @Override
    public PermisoDeAjuste revisionParaAjustar(
            String periodo, Instant distributivoCreadoEn, Set<String> roles) {
        Optional<TipoDeEtapa> estado =
                procesos.estadoCompartido(periodo)
                        .filter(uno -> uno.distributivoCreadoEn().equals(distributivoCreadoEn))
                        .map(RepositorioProceso.EstadoCompartido::estado);
        if (estado.filter(una -> una == TipoDeEtapa.EN_REVISION_VRA).isEmpty()) {
            return new PermisoDeAjuste(
                    estado.orElse(TipoDeEtapa.BORRADOR_CARRERA).name(), false, Optional.empty());
        }
        // Con la fila ya bloqueada en modo compartido: el proceso no cambia mientras dura.
        ProcesoAprobacion proceso =
                procesos.de(periodo)
                        .orElseThrow(
                                () -> new IllegalStateException("Falta el proceso " + periodo));
        Solicitante quien = new Solicitante(AJUSTE, roles, Optional.empty());
        return new PermisoDeAjuste(
                TipoDeEtapa.EN_REVISION_VRA.name(),
                proceso.admiteAjusteDe(quien),
                proceso.inicioDeLaRevision());
    }
}
