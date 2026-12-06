package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un tramo del recorrido: una estadía en una etapa (D-132).
 *
 * @param etapa el tipo de etapa de Aprobación
 * @param nombreDeEtapa su nombre
 * @param version la versión con la que estuvo
 * @param llegada cuándo llegó
 * @param salida cuándo salió; vacío en el tramo actual
 * @param plazo su plazo evaluado; vacío en PUBLICADO
 */
public record Tramo(
        String etapa,
        String nombreDeEtapa,
        int version,
        Instant llegada,
        Optional<Instant> salida,
        Optional<PlazoDelTramo> plazo) {

    /** La etapa de la firma, la única con firmas por versión. */
    public static final String EN_FIRMA = "CONGELADO_EN_FIRMA";

    /** Exige los datos y la versión desde 1. */
    public Tramo {
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(nombreDeEtapa, "nombreDeEtapa");
        Objects.requireNonNull(llegada, "llegada");
        Objects.requireNonNull(salida, "salida");
        Objects.requireNonNull(plazo, "plazo");
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
    }
}
