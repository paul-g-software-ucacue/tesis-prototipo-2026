package ec.mdd.firma.puertos.entrada;

/**
 * Aprobación avisa un envío del parcial y pide su PDF (F09-H01, D-126). Registra la generación y
 * genera; es idempotente por el envío: con el PDF ya generado no hace nada, y con una generación
 * EN_CURSO o FALLIDA vuelve a generar. Un fallo queda registrado con su motivo y no se relanza.
 */
@FunctionalInterface
public interface PrepararPdfDelParcial {

    /** Prepara el PDF del envío. */
    void preparar(SolicitudDePdfDelParcial solicitud);
}
