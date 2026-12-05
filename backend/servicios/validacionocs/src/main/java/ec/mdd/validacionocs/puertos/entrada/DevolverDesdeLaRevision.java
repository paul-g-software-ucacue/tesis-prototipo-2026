package ec.mdd.validacionocs.puertos.entrada;

import ec.mdd.validacionocs.dominio.Observacion;
import ec.mdd.validacionocs.dominio.Solicitante;

/**
 * Devolver el distributivo desde la revisión del Vicerrectorado a consolidación, con una
 * observación sobre el consolidado (F11-H02, RF-34, RF-36, D-129). Solo el rol de EN_REVISION_VRA
 * en la copia de la configuración, por defecto el Vicerrector académico. Sin versión nueva y con
 * los parciales enviados; notifica al rol de EN_CONSOLIDACION.
 */
@FunctionalInterface
public interface DevolverDesdeLaRevision {

    /**
     * @param periodo el código del periodo
     * @param observacion qué hay que corregir en el consolidado
     * @param quien quien devuelve
     * @return el estado del flujo, ya en EN_CONSOLIDACION
     * @throws PeriodoCerrado si el periodo está cerrado
     * @throws SinDistributivo si el periodo no tiene distributivo
     * @throws ec.mdd.validacionocs.dominio.RolDeOtraEtapa si no tiene el rol de EN_REVISION_VRA
     * @throws ec.mdd.validacionocs.dominio.DevolucionFueraDeLaRevision si no está en
     *     EN_REVISION_VRA
     * @throws ec.mdd.validacionocs.dominio.RevisionSinDevolucion si la copia de la configuración no
     *     la admite
     * @throws ec.mdd.validacionocs.dominio.RequiereVersionNueva si hay un rechazo en firma sin su
     *     versión nueva
     */
    FlujoDelDistributivo devolverDesdeLaRevision(
            String periodo, Observacion observacion, Solicitante quien);
}
