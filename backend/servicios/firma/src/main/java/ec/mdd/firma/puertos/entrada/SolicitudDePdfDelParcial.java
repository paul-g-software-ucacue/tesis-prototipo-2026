package ec.mdd.firma.puertos.entrada;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Un envío del parcial cuyo PDF pide Aprobación (F09-H01, D-126). Es el tipo publicado: Validación
 * OCS no conoce el dominio de Firma (principio V).
 *
 * @param envio el id de la transición ENVIO_PARCIAL
 * @param periodo el código del periodo
 * @param carrera el código de la carrera
 * @param version la versión del distributivo
 * @param hashParcial el hash del parcial de la transición
 * @param enviadoPor quien envió
 * @param enviadoEn cuándo
 */
public record SolicitudDePdfDelParcial(
        UUID envio,
        String periodo,
        String carrera,
        int version,
        String hashParcial,
        String enviadoPor,
        Instant enviadoEn) {

    /** Exige los datos. */
    public SolicitudDePdfDelParcial {
        Objects.requireNonNull(envio, "envio");
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(carrera, "carrera");
        Objects.requireNonNull(hashParcial, "hashParcial");
        Objects.requireNonNull(enviadoPor, "enviadoPor");
        Objects.requireNonNull(enviadoEn, "enviadoEn");
    }
}
