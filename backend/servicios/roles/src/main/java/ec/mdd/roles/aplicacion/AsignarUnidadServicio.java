package ec.mdd.roles.aplicacion;

import ec.mdd.roles.dominio.NombreDeUsuario;
import ec.mdd.roles.puertos.entrada.AsignarUnidad;
import ec.mdd.roles.puertos.entrada.UnidadSinRol;
import ec.mdd.roles.puertos.entrada.UsuarioSinUnidad;
import ec.mdd.roles.puertos.salida.CambioDeRoles;
import ec.mdd.roles.puertos.salida.RegistroDeCambios;
import ec.mdd.roles.puertos.salida.RepositorioAsignacionesDeRol;
import ec.mdd.roles.puertos.salida.RepositorioUnidadesDeGestores;
import ec.mdd.roles.puertos.salida.Transaccion;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * La unidad de cada Gestor de investigación o de vinculación, con su registro (F08-H01). El código
 * no se comprueba en Académico, que está en otro proceso (D-124, como D-76): la pantalla ofrece las
 * activas de G06 y G07, y una unidad que no es de ellas no abre ningún proyecto.
 */
public final class AsignarUnidadServicio implements AsignarUnidad {

    private final RepositorioUnidadesDeGestores unidades;
    private final RepositorioAsignacionesDeRol asignaciones;
    private final RegistroDeCambios registro;
    private final Transaccion transaccion;
    private final Clock reloj;

    /** Recibe los puertos de salida y el reloj. */
    public AsignarUnidadServicio(
            RepositorioUnidadesDeGestores unidades,
            RepositorioAsignacionesDeRol asignaciones,
            RegistroDeCambios registro,
            Transaccion transaccion,
            Clock reloj) {
        this.unidades = unidades;
        this.asignaciones = asignaciones;
        this.registro = registro;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    @Override
    public Map<String, String> unidades() {
        return unidades.todas();
    }

    @Override
    public void indicar(String usuario, String unidad, String quien) {
        String nombre = NombreDeUsuario.normalizar(usuario);
        if (!asignaciones.rolesDe(nombre).contains(ROL)) {
            throw new UnidadSinRol();
        }
        Instant ahora = reloj.instant();
        transaccion.ejecutar(
                () -> {
                    Optional<String> previa = unidades.de(nombre);
                    // La misma unidad no cambia nada: no se guarda ni se registra (D-94).
                    if (previa.filter(unidad::equals).isPresent()) {
                        return unidad;
                    }
                    Map<String, Object> anterior =
                            previa.<Map<String, Object>>map(una -> Map.of("unidad", una))
                                    .orElse(Map.of());
                    unidades.guardar(nombre, unidad, quien, ahora);
                    registro.registrar(
                            new CambioDeRoles(
                                    ahora,
                                    quien,
                                    CambioDeRoles.Accion.INDICAR_UNIDAD,
                                    Map.of("usuario", nombre, "unidad", unidad),
                                    anterior,
                                    Map.of("unidad", unidad)));
                    return unidad;
                });
    }

    @Override
    public void quitar(String usuario, String quien) {
        String nombre = NombreDeUsuario.normalizar(usuario);
        Instant ahora = reloj.instant();
        transaccion.ejecutar(
                () -> {
                    String previa = unidades.de(nombre).orElseThrow(UsuarioSinUnidad::new);
                    if (!unidades.quitar(nombre)) {
                        throw new UsuarioSinUnidad();
                    }
                    registro.registrar(
                            new CambioDeRoles(
                                    ahora,
                                    quien,
                                    CambioDeRoles.Accion.QUITAR_UNIDAD,
                                    Map.of("usuario", nombre),
                                    Map.of("unidad", previa),
                                    Map.of()));
                    return nombre;
                });
    }
}
