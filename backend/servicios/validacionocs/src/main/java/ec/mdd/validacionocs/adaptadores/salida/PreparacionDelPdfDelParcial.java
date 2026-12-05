package ec.mdd.validacionocs.adaptadores.salida;

import ec.mdd.firma.puertos.entrada.PrepararPdfDelParcial;
import ec.mdd.firma.puertos.entrada.SolicitudDePdfDelParcial;
import ec.mdd.validacionocs.puertos.salida.AvisoDeParcialEnviado;
import org.springframework.modulith.events.ApplicationModuleListener;

/**
 * Aprobación le pide a Firma el PDF de cada parcial enviado (F09-H01, D-126).
 *
 * <p>Con {@link ApplicationModuleListener} corre después de confirmar el envío, en otro hilo y en
 * una transacción nueva: el envío no espera al PDF. Firma registra un fallo y no lo relanza; si
 * este método terminara con una excepción, el reenvío de publicaciones (ADR-018) lo repetiría, y
 * preparar es idempotente por el envío.
 */
public class PreparacionDelPdfDelParcial {

    private final PrepararPdfDelParcial firma;

    /** Recibe la API publicada de Firma. */
    public PreparacionDelPdfDelParcial(PrepararPdfDelParcial firma) {
        this.firma = firma;
    }

    /**
     * @param aviso el envío, con su id, la versión y el hash del parcial
     */
    @ApplicationModuleListener
    public void alEnviarElParcial(AvisoDeParcialEnviado.ParcialEnviado aviso) {
        firma.preparar(
                new SolicitudDePdfDelParcial(
                        aviso.envio(),
                        aviso.periodo(),
                        aviso.carrera(),
                        aviso.version(),
                        aviso.hash(),
                        aviso.quien(),
                        aviso.momento()));
    }
}
