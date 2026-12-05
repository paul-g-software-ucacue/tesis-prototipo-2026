package ec.mdd.generacion.dominio;

/**
 * Por qué el Vicerrector hace un ajuste (F11-H01, D-127): queda en el ajuste, en el consolidado y
 * en la bitácora.
 *
 * @param texto de 10 a 500 caracteres, sin los espacios de los extremos
 */
public record MotivoDelAjuste(String texto) {

    private static final int LARGO_MINIMO = 10;
    private static final int LARGO_MAXIMO = 500;

    /**
     * Quita los espacios de los extremos y exige el largo.
     *
     * @throws MotivoInvalido sin texto o con otro largo
     */
    public MotivoDelAjuste {
        String limpio = texto == null ? "" : texto.strip();
        if (limpio.length() < LARGO_MINIMO || limpio.length() > LARGO_MAXIMO) {
            throw new MotivoInvalido();
        }
        texto = limpio;
    }
}
