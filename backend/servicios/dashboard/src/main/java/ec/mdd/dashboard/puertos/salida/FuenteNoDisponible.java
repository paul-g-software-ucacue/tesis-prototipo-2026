package ec.mdd.dashboard.puertos.salida;

/**
 * El dueño de una sección no respondió, respondió un error o una respuesta que no cumple su esquema
 * (principio XIV). La sección queda sin cargar (FR-008); no es un error de la consulta.
 */
public class FuenteNoDisponible extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param mensaje qué falló
     * @param causa el error del cliente o de la lectura
     */
    public FuenteNoDisponible(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
