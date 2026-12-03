package ec.mdd.usuarios.puertos.salida;

import java.util.List;

/**
 * Los roles y los permisos efectivos de un usuario, tal como van en el token (ADR-021).
 *
 * @param roles identificadores de sus roles, ordenados; vacía si no tiene
 * @param permisos permisos en la forma {@code FUNCIONALIDAD:TIPO[:PROPIO]}, ordenados
 * @param carrera la carrera del coordinador; {@code null} si no tiene (D-64)
 * @param unidad la unidad del Gestor de investigación o de vinculación; {@code null} si no tiene
 *     (D-124)
 */
public record AutorizacionDeUsuario(
        List<String> roles, List<String> permisos, String carrera, String unidad) {

    /** Sin roles ni permisos. */
    public static final AutorizacionDeUsuario NINGUNA =
            new AutorizacionDeUsuario(List.of(), List.of());

    /** Un usuario sin carrera ni unidad. */
    public AutorizacionDeUsuario(List<String> roles, List<String> permisos) {
        this(roles, permisos, null, null);
    }

    /** Un usuario sin unidad. */
    public AutorizacionDeUsuario(List<String> roles, List<String> permisos, String carrera) {
        this(roles, permisos, carrera, null);
    }

    /** Copia las listas. */
    public AutorizacionDeUsuario {
        roles = List.copyOf(roles);
        permisos = List.copyOf(permisos);
    }
}
