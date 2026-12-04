package ec.mdd.firma.puertos.salida;

import ec.mdd.firma.dominio.ContenidoDelDocumento;
import ec.mdd.firma.dominio.ContenidoDelPdfDelParcial;
import ec.mdd.firma.dominio.PdfGenerado;

/** Genera el PDF/A-2b del documento firmable (F13-H02, D-101) y el del parcial (F09-H01). */
public interface GeneradorDePdf {

    /**
     * @param contenido lo que se imprime
     * @return los bytes del PDF/A-2b, con los campos de firma vacíos
     */
    byte[] generar(ContenidoDelDocumento contenido);

    /**
     * El PDF/A-2b de un envío del parcial, sin campos de firma (F09-H01, D-126).
     *
     * @param contenido el envío y su parcial
     * @return los bytes y las páginas
     */
    PdfGenerado generarParcial(ContenidoDelPdfDelParcial contenido);
}
