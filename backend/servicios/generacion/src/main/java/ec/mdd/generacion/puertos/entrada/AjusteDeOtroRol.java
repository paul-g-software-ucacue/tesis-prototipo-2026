package ec.mdd.generacion.puertos.entrada;

import java.io.Serial;

/**
 * Quien intenta un ajuste no tiene el rol de EN_REVISION_VRA en la configuración del flujo
 * (F11-H01, D-127). El adaptador de entrada lo traduce en el mismo rechazo de acceso que cualquier
 * otro, sin decir por qué.
 */
public final class AjusteDeOtroRol extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    /** Sin más datos. */
    public AjusteDeOtroRol() {
        super("AjusteDeOtroRol");
    }
}
