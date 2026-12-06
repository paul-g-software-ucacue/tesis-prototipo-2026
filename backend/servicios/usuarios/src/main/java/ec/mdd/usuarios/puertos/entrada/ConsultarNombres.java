package ec.mdd.usuarios.puertos.entrada;

import java.util.List;
import java.util.Objects;

/** Los nombres para mostrar de varias cuentas, para el tablero (D-132). */
public interface ConsultarNombres {

    /**
     * El nombre de cada cuenta que existe, en el orden pedido.
     *
     * @param usuarios las cuentas, como las guarda quien pregunta
     * @return una entrada por cuenta que existe
     */
    List<NombreDeUsuario> de(List<String> usuarios);

    /**
     * El nombre de una cuenta.
     *
     * @param usuario la cuenta, como se pidió
     * @param nombre el nombre para mostrar
     */
    record NombreDeUsuario(String usuario, String nombre) {

        /** Exige los datos. */
        public NombreDeUsuario {
            Objects.requireNonNull(usuario, "usuario");
            Objects.requireNonNull(nombre, "nombre");
        }
    }
}
