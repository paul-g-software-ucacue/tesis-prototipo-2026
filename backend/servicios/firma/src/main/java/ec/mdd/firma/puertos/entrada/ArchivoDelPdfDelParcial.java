package ec.mdd.firma.puertos.entrada;

import java.util.Objects;

/**
 * El archivo del PDF de un envío del parcial (F09-H01).
 *
 * @param nombre {@code parcial-<periodo>-<carrera>-v<version>-<aaaammddThhmmssZ>.pdf}
 * @param sha256 su huella, comprobada
 * @param contenido sus bytes
 */
public record ArchivoDelPdfDelParcial(String nombre, String sha256, byte[] contenido) {

    /** Exige los datos y copia el contenido. */
    public ArchivoDelPdfDelParcial {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(sha256, "sha256");
        contenido = contenido.clone();
    }

    /** Una copia del contenido. */
    @Override
    public byte[] contenido() {
        return contenido.clone();
    }
}
