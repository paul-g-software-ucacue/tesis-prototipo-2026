package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import java.util.UUID;

/**
 * Cómo se edita la versión vigente: como una carrera o una unidad en su etapa, o como un ajuste del
 * Vicerrector en la revisión (F11-H01, D-127). Las reglas de la asignación son las mismas en los
 * dos; cambian quién puede, en qué versión se escribe y cómo queda registrado.
 */
interface ModoDeEdicion {

    /** Antes de la transacción, con la vigente sin bloquear: rechaza pronto lo que ya se sabe. */
    void exigirAntes(VersionDistributivo vigente);

    /** En la transacción, con la vigente bloqueada (D-83). */
    void exigir(VersionDistributivo bloqueada);

    /**
     * En la transacción, cuando ya se sabe que el cambio cambia algo (D-94): la versión en la que
     * se escribe. Se llama a lo sumo una vez por cambio.
     */
    UUID destino(VersionDistributivo bloqueada);

    /** Registra el cambio, en la misma transacción. */
    void registrar(CambioDeDistributivo cambio);
}
