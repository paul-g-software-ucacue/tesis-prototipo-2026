package ec.mdd.generacion.dominio;

import java.io.Serial;

/**
 * El motivo de un ajuste del Vicerrector no tiene de 10 a 500 caracteres, sin contar los espacios
 * de los extremos (F11-H01, D-127). Responde {@code GENERACION_MOTIVO_INVALIDO}.
 */
public final class MotivoInvalido extends RuntimeException {

    @Serial private static final long serialVersionUID = 1L;

    /** Sin más datos: el mensaje lo da el catálogo. */
    public MotivoInvalido() {
        super("MotivoInvalido");
    }
}
