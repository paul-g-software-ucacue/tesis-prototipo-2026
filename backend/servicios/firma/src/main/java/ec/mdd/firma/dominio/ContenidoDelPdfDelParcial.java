package ec.mdd.firma.dominio;

import java.util.Objects;

/**
 * Lo que imprime el PDF del parcial (F09-H01, D-126): el envío, para el encabezado y el pie, y el
 * parcial, ya comprobado contra el envío.
 *
 * @param envio el envío
 * @param parcial su contenido
 */
public record ContenidoDelPdfDelParcial(EnvioDelParcial envio, ParcialLeido parcial) {

    /** Exige los dos, y que el parcial sea el del envío. */
    public ContenidoDelPdfDelParcial {
        Objects.requireNonNull(envio, "envio");
        Objects.requireNonNull(parcial, "parcial");
        if (!parcial.esDe(envio)) {
            throw new ParcialCambiado();
        }
    }
}
