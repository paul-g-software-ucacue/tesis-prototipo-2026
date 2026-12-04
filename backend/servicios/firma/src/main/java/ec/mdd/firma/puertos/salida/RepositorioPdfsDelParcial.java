package ec.mdd.firma.puertos.salida;

import ec.mdd.firma.dominio.GeneracionDelPdfDelParcial;
import ec.mdd.firma.dominio.PdfDelParcial;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Las generaciones y los PDF de los envíos del parcial (F09-H01, V8). */
public interface RepositorioPdfsDelParcial {

    /**
     * Crea la generación si el envío todavía no tiene una; si ya la tiene, no hace nada. Va antes
     * de {@link #bloquear}: {@code select … for update} no bloquea una fila que no existe.
     */
    void crearSiNoExiste(GeneracionDelPdfDelParcial nueva);

    /** La generación del envío, bloqueada hasta el final de la transacción. */
    Optional<GeneracionDelPdfDelParcial> bloquear(UUID envio);

    /** Guarda el estado de una generación que ya existe. */
    void guardar(GeneracionDelPdfDelParcial generacion);

    /** Registra el PDF de un envío; solo una vez. */
    void registrar(PdfDelParcial pdf);

    /**
     * Los envíos del periodo, por carrera y del más reciente al más viejo.
     *
     * @param carrera solo esa carrera; vacía para todas
     */
    List<Fila> delPeriodo(String periodo, Optional<String> carrera);

    /** La generación de un envío con su PDF, si lo tiene. */
    Optional<Fila> de(UUID envio);

    /**
     * Una generación con su PDF.
     *
     * @param generacion la generación
     * @param pdf su PDF; vacío si no está generado
     */
    record Fila(GeneracionDelPdfDelParcial generacion, Optional<PdfDelParcial> pdf) {

        /** Exige los dos. */
        public Fila {
            Objects.requireNonNull(generacion, "generacion");
            Objects.requireNonNull(pdf, "pdf");
        }
    }
}
