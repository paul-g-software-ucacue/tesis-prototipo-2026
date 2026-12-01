package ec.mdd.reporting.puertos.salida;

import java.util.Optional;

/**
 * La identificación de la persona de una cuenta, de Usuarios (F21-H01, D-122, D-102). «Mi
 * distributivo» la usa para saber de quién es el distributivo que pide la sesión. Sale siempre de
 * la cuenta, nunca del pedido: si la mandara la pantalla, un docente podría pedir el de otro
 * (RF-51).
 */
public interface IdentificacionDeCuentas {

    /**
     * @param usuario el nombre de usuario de la sesión
     * @return su identificación; vacío si la cuenta no está asociada a un docente
     * @throws ec.mdd.plataforma.eventos.ProcesoConError si Usuarios falla
     * @throws ec.mdd.plataforma.eventos.ProcesoSinRespuesta si Usuarios no responde a tiempo
     */
    Optional<String> de(String usuario);
}
