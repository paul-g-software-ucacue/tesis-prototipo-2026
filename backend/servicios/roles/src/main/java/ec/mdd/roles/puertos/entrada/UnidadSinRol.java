package ec.mdd.roles.puertos.entrada;

import java.io.Serial;

/**
 * El usuario no tiene el rol Gestor de investigación o de vinculación, así que no puede tener
 * unidad. Responde {@code ROLES_UNIDAD_SIN_ROL}.
 */
public final class UnidadSinRol extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;
}
