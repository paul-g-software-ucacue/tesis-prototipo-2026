package ec.mdd.reporting.puertos.entrada;

import ec.mdd.reporting.dominio.Acuse;

/**
 * Registrar el acuse de recibo del docente de la sesión (F21-H02, RF-51, D-123). El pedido solo
 * dice el periodo: el docente sale de la cuenta y la versión, de la publicación vigente.
 */
public interface RegistrarAcuse {

    /**
     * @param periodo el código del periodo
     * @param usuario el usuario de la sesión
     * @return el acuse registrado
     * @throws ec.mdd.reporting.dominio.CuentaSinDocente si la cuenta no tiene identificación
     * @throws ec.mdd.reporting.dominio.SinPublicacion si el periodo no tiene versión publicada
     * @throws ec.mdd.reporting.dominio.DocenteSinDistributivo si no tiene carga en la vigente
     * @throws ec.mdd.reporting.dominio.AcuseYaRegistrado si ya acusó recibo de esa versión
     */
    Acuse registrar(String periodo, String usuario);
}
