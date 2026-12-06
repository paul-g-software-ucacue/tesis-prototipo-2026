package ec.mdd.usuarios.aplicacion;

import ec.mdd.usuarios.dominio.Usuario;
import ec.mdd.usuarios.puertos.entrada.ConsultarNombres;
import ec.mdd.usuarios.puertos.salida.RepositorioUsuarios;
import java.util.List;
import java.util.Optional;

/**
 * Los nombres para mostrar de varias cuentas (D-132): solo la cuenta y el nombre, sin la
 * identificación (principio IX). Una cuenta que no existe no viene.
 */
public final class ConsultarNombresServicio implements ConsultarNombres {

    private final RepositorioUsuarios repositorio;

    /**
     * Crea el servicio.
     *
     * @param repositorio las cuentas
     */
    public ConsultarNombresServicio(RepositorioUsuarios repositorio) {
        this.repositorio = repositorio;
    }

    @Override
    public List<NombreDeUsuario> de(List<String> usuarios) {
        return usuarios.stream()
                .map(
                        usuario ->
                                repositorio
                                        .buscarPorNombre(Usuario.normalizar(usuario))
                                        .map(
                                                cuenta ->
                                                        new NombreDeUsuario(
                                                                usuario,
                                                                cuenta.nombreParaMostrar())))
                .flatMap(Optional::stream)
                .toList();
    }
}
