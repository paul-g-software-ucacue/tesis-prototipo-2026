package ec.mdd.firma.puertos.entrada;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * El PDF de un envío del parcial, con su estado y lo que puede hacer quien consulta (F09-H01).
 *
 * @param envio el id del envío
 * @param carrera su carrera
 * @param version la versión del distributivo
 * @param hashParcial el hash del parcial del envío
 * @param enviadoPor quien envió
 * @param enviadoEn cuándo
 * @param estado el estado de la generación
 * @param motivo por qué falló; solo con FALLIDA
 * @param pdf el PDF; solo con GENERADA
 * @param acciones {@value #GENERAR} solo con FALLIDA y si quien consulta aprueba esa carrera
 */
public record EstadoDelPdfDelParcial(
        UUID envio,
        String carrera,
        int version,
        String hashParcial,
        String enviadoPor,
        Instant enviadoEn,
        Estado estado,
        Optional<String> motivo,
        Optional<Pdf> pdf,
        List<String> acciones) {

    /** La acción de reintentar. */
    public static final String GENERAR = "GENERAR";

    /** Exige los datos y copia las acciones. */
    public EstadoDelPdfDelParcial {
        Objects.requireNonNull(envio, "envio");
        Objects.requireNonNull(estado, "estado");
        Objects.requireNonNull(motivo, "motivo");
        Objects.requireNonNull(pdf, "pdf");
        acciones = List.copyOf(acciones);
    }

    /** El estado de la generación. */
    public enum Estado {
        /** Pedida y sin resultado. */
        EN_CURSO,
        /** Falló. */
        FALLIDA,
        /** El PDF quedó registrado. */
        GENERADA
    }

    /**
     * El PDF registrado.
     *
     * @param sha256 su huella
     * @param tamano sus bytes
     * @param paginas sus páginas
     */
    public record Pdf(String sha256, int tamano, int paginas) {}
}
