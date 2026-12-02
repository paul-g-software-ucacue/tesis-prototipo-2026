package ec.mdd.reporting.aplicacion;

import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.dominio.AcuseYaRegistrado;
import ec.mdd.reporting.puertos.entrada.RegistrarAcuse;
import ec.mdd.reporting.puertos.salida.Acuses;
import ec.mdd.reporting.puertos.salida.ContenidoDeLaVersion;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import ec.mdd.reporting.puertos.salida.PublicacionesDelDistributivo;
import ec.mdd.reporting.puertos.salida.RegistroEnBitacora;
import ec.mdd.reporting.puertos.salida.Transaccion;
import java.time.Clock;
import java.util.Optional;

/**
 * Registra el acuse de recibo (F21-H02, RF-51, C-06, D-123).
 *
 * <p>La versión no viene del pedido: es la publicada vigente al registrarlo. Durante una reforma
 * sin publicar, la vigente es la anterior (D-113), y el acuse es de ella; si la reforma se publica
 * mientras el docente confirma, el acuse es de la nueva y la respuesta lo dice. Así nadie puede
 * acusar una versión que no es la vigente, ni la de otro docente: la identificación sale de la
 * cuenta (D-122).
 *
 * <p>El acuse y su entrada en la bitácora van en una transacción: los dos o ninguno (FR-008). Si ya
 * había uno de esa versión, no hay entrada y responde {@link AcuseYaRegistrado} con el existente.
 */
public final class RegistrarAcuseServicio implements RegistrarAcuse {

    private final LecturaDelAcuse lectura;
    private final Acuses acuses;
    private final RegistroEnBitacora registro;
    private final Transaccion transaccion;
    private final Clock reloj;

    /**
     * @param cuentas la identificación de la cuenta, de Usuarios
     * @param publicaciones las publicaciones vigentes, de Aprobación
     * @param contenido el contenido congelado, de Generación
     * @param acuses los acuses registrados
     * @param registro la bitácora
     * @param transaccion la transacción del acuse y su entrada
     * @param reloj el momento del acuse
     */
    public RegistrarAcuseServicio(
            IdentificacionDeCuentas cuentas,
            PublicacionesDelDistributivo publicaciones,
            ContenidoDeLaVersion contenido,
            Acuses acuses,
            RegistroEnBitacora registro,
            Transaccion transaccion,
            Clock reloj) {
        this.lectura = new LecturaDelAcuse(cuentas, publicaciones, contenido);
        this.acuses = acuses;
        this.registro = registro;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    @Override
    public Acuse registrar(String periodo, String usuario) {
        LecturaDelAcuse.DelDocente docente = lectura.leer(periodo, usuario);
        Acuse acuse =
                Acuse.de(docente.publicacion(), docente.identificacion(), usuario, reloj.instant());
        Optional<Acuse> existente =
                transaccion.ejecutar(
                        () -> {
                            Optional<Acuse> yaEstaba = acuses.guardarSiNoExiste(acuse);
                            if (yaEstaba.isEmpty()) {
                                registro.registrar(acuse);
                            }
                            return yaEstaba;
                        });
        if (existente.isPresent()) {
            throw new AcuseYaRegistrado(existente.get());
        }
        return acuse;
    }
}
