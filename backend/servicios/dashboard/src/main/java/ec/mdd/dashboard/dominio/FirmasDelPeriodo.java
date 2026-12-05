package ec.mdd.dashboard.dominio;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * El documento firmable del periodo y su cadena de firmas (FR-004, FR-005), como los informa Firma.
 * La cadena solo existe con el documento generado y sin anulación (D-110).
 *
 * @param documento el estado del documento
 * @param version la versión del documento, si Aprobación ya lo pidió
 * @param anulado si sus firmas se anularon (D-106)
 * @param cadena los pasos, por orden
 */
public record FirmasDelPeriodo(
        EstadoDelDocumento documento,
        Optional<Integer> version,
        boolean anulado,
        List<PasoDeFirma> cadena) {

    /** Valida que la cadena venga solo con el documento generado y sin anulación. */
    public FirmasDelPeriodo {
        Objects.requireNonNull(documento, "documento");
        Objects.requireNonNull(version, "version");
        cadena = List.copyOf(cadena);
        if (!cadena.isEmpty() && (documento != EstadoDelDocumento.GENERADO || anulado)) {
            throw new IllegalArgumentException(
                    "Solo un documento generado y sin anulación tiene cadena");
        }
    }

    /**
     * @return las firmas que faltan: los pasos en turno más los pendientes
     */
    public int pendientes() {
        return (int) cadena.stream().filter(PasoDeFirma::falta).count();
    }
}
