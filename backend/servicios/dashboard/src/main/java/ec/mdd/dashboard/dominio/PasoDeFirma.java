package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un paso de la cadena de firmas (FR-004), como lo informa Firma: sin la identificación, el usuario
 * ni el certificado del firmante.
 *
 * @param orden el orden del paso
 * @param rotulo el rótulo, como en el PDF
 * @param firmante el nombre impreso en el PDF, si lo hay
 * @param estado el estado del paso
 * @param firmadoEn cuándo se firmó; solo con FIRMADO
 */
public record PasoDeFirma(
        int orden,
        String rotulo,
        Optional<String> firmante,
        EstadoDelPaso estado,
        Optional<Instant> firmadoEn) {

    /** Valida los datos del paso. */
    public PasoDeFirma {
        if (orden < 1) {
            throw new IllegalArgumentException("El orden empieza en 1");
        }
        Objects.requireNonNull(rotulo, "rotulo");
        Objects.requireNonNull(firmante, "firmante");
        Objects.requireNonNull(estado, "estado");
        Objects.requireNonNull(firmadoEn, "firmadoEn");
        if (firmadoEn.isPresent() && estado != EstadoDelPaso.FIRMADO) {
            throw new IllegalArgumentException("Solo un paso firmado tiene fecha de firma");
        }
    }

    /**
     * @return si falta esta firma: el paso está en turno o pendiente
     */
    public boolean falta() {
        return estado == EstadoDelPaso.EN_TURNO || estado == EstadoDelPaso.PENDIENTE;
    }
}
