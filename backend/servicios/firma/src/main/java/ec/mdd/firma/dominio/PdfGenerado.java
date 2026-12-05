package ec.mdd.firma.dominio;

/**
 * Un PDF recién generado, con sus páginas (F09-H01).
 *
 * @param bytes su contenido
 * @param paginas cuántas páginas tiene
 */
public record PdfGenerado(byte[] bytes, int paginas) {

    /** Copia los bytes. */
    public PdfGenerado {
        bytes = bytes.clone();
    }

    /** Una copia de los bytes. */
    @Override
    public byte[] bytes() {
        return bytes.clone();
    }
}
