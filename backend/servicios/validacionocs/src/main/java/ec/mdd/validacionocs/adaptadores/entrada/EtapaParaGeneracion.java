package ec.mdd.validacionocs.adaptadores.entrada;

import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.validacionocs.puertos.entrada.ConsultarEtapaDelConsolidado;
import ec.mdd.validacionocs.puertos.entrada.PermisoDeAjuste;
import java.time.Instant;
import java.util.Set;

/**
 * El puerto que Generación requiere para saber si su consolidado admite cambios (#215, D-99). Lo
 * implementa Aprobación porque es la dueña de la etapa; Generación no depende de Validación OCS.
 */
public final class EtapaParaGeneracion implements EtapaDelConsolidado {

    private final ConsultarEtapaDelConsolidado consultar;

    /**
     * @param consultar el caso de uso de Aprobación
     */
    public EtapaParaGeneracion(ConsultarEtapaDelConsolidado consultar) {
        this.consultar = consultar;
    }

    @Override
    public boolean admiteCambios(String periodo, Instant distributivoCreadoEn) {
        return consultar.admiteCambios(periodo, distributivoCreadoEn);
    }

    @Override
    public String etapa(String periodo, Instant distributivoCreadoEn) {
        return consultar.etapa(periodo, distributivoCreadoEn);
    }

    @Override
    public RevisionParaAjustar revisionParaAjustar(
            String periodo, Instant distributivoCreadoEn, Set<String> roles) {
        PermisoDeAjuste permiso =
                consultar.revisionParaAjustar(periodo, distributivoCreadoEn, roles);
        if (permiso.inicio().isEmpty()) {
            return new RevisionParaAjustar.FueraDeLaRevision(permiso.etapa());
        }
        if (!permiso.conElRol()) {
            return new RevisionParaAjustar.RolDeOtraEtapa();
        }
        return new RevisionParaAjustar.Permitida(permiso.inicio().get());
    }
}
