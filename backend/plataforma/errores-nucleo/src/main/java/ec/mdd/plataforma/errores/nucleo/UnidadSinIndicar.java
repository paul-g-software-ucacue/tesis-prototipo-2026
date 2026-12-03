package ec.mdd.plataforma.errores.nucleo;

import java.io.Serial;

/**
 * Quien solo tiene «lo propio» sobre los proyectos no tiene unidad indicada: un dato sin configurar
 * no abre todo (D-64, D-124). Responde {@code COMUN_UNIDAD_SIN_INDICAR}.
 */
public final class UnidadSinIndicar extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;
}
