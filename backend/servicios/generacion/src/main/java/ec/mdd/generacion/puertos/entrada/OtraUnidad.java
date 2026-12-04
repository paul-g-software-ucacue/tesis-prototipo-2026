package ec.mdd.generacion.puertos.entrada;

import java.io.Serial;

/**
 * Quien solo tiene «lo propio» pidió la planificación de otra unidad que la suya (D-124, D-125).
 * Responde el 403 común, sin revelar nada de esa unidad.
 */
public final class OtraUnidad extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;
}
