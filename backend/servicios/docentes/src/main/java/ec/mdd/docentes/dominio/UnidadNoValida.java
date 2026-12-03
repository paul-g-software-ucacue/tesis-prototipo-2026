package ec.mdd.docentes.dominio;

import java.io.Serial;

/**
 * La unidad de quien solo ve «lo propio» no existe, está inactiva o no es de la gestión de
 * investigación (G07) ni de la de vinculación (G06): no da acceso a ningún proyecto (F08-H01,
 * D-124). Responde {@code DOCENTES_UNIDAD_NO_VALIDA}.
 */
public final class UnidadNoValida extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;
}
