package ec.mdd.roles.puertos.entrada;

import java.util.Map;

/**
 * Caso de uso: el administrador indica la unidad de un Gestor de investigación o de vinculación,
 * que decide qué es «lo propio» de su alcance (D-64). El cambio vale desde la próxima renovación de
 * su sesión (D-62).
 */
public interface AsignarUnidad {

    /** El rol que puede tener unidad. */
    String ROL = "GESTOR_UNIDAD";

    /** La unidad de cada usuario que tiene una. */
    Map<String, String> unidades();

    /**
     * Indica la unidad del usuario; reemplaza la que tenga. Un gestor tiene una sola.
     *
     * @param quien el usuario que hace el cambio
     * @throws UnidadSinRol si no tiene el rol Gestor de investigación o de vinculación
     */
    void indicar(String usuario, String unidad, String quien);

    /**
     * Quita la unidad del usuario.
     *
     * @param quien el usuario que hace el cambio
     * @throws UsuarioSinUnidad si no tiene unidad
     */
    void quitar(String usuario, String quien);
}
