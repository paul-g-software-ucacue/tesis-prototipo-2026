package ec.mdd.roles.puertos.entrada;

import java.io.Serial;

/** El usuario no tiene una unidad indicada. Responde {@code ROLES_USUARIO_SIN_UNIDAD}. */
public final class UsuarioSinUnidad extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;
}
