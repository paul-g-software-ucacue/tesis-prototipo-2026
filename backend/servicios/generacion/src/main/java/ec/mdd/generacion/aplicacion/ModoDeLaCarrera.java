package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * La edición de siempre, la de una carrera o una unidad en su etapa: escribe en la vigente y
 * registra el cambio tal cual. Lo que exige cada servicio lo dice él.
 *
 * @param antes lo que exige fuera de la transacción
 * @param enLaTransaccion lo que exige con la versión bloqueada
 * @param registro la bitácora
 */
record ModoDeLaCarrera(
        Consumer<VersionDistributivo> antes,
        Consumer<VersionDistributivo> enLaTransaccion,
        RegistroDeCambios registro)
        implements ModoDeEdicion {

    /** Lo mismo antes y dentro de la transacción. */
    static ModoDeLaCarrera exigiendo(
            Consumer<VersionDistributivo> exigencia, RegistroDeCambios registro) {
        return new ModoDeLaCarrera(exigencia, exigencia, registro);
    }

    @Override
    public void exigirAntes(VersionDistributivo vigente) {
        antes.accept(vigente);
    }

    @Override
    public void exigir(VersionDistributivo bloqueada) {
        enLaTransaccion.accept(bloqueada);
    }

    @Override
    public UUID destino(VersionDistributivo bloqueada) {
        return bloqueada.id();
    }

    @Override
    public void registrar(CambioDeDistributivo cambio) {
        registro.registrar(cambio);
    }
}
