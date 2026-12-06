package ec.mdd.validacionocs.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un tramo del recorrido del distributivo (historia 1 del tablero, D-132): una estadía en una
 * etapa, desde que llegó hasta que salió. Una etapa puede tener más de un tramo, por una devolución
 * desde la revisión (D-129) o un rechazo en firma (D-106).
 *
 * @param etapa la etapa
 * @param nombreDeEtapa su nombre en la copia de la configuración
 * @param version la versión con la que estuvo en la etapa; la mayor, si cambió dentro del tramo
 * @param llegada cuándo llegó
 * @param salida cuándo salió; vacío en el tramo en curso
 * @param plazo el plazo de la etapa; vacío en PUBLICADO o sin días configurados
 * @param situacion el plazo evaluado al día de la salida, o a hoy en el tramo en curso; presente si
 *     y solo si hay plazo
 */
public record TramoDeEtapa(
        TipoDeEtapa etapa,
        String nombreDeEtapa,
        int version,
        Instant llegada,
        Optional<Instant> salida,
        Optional<Plazo> plazo,
        Optional<Plazo.Situacion> situacion) {

    /** Exige los datos, la versión desde 1, la salida después de la llegada y el plazo evaluado. */
    public TramoDeEtapa {
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(nombreDeEtapa, "nombreDeEtapa");
        Objects.requireNonNull(llegada, "llegada");
        Objects.requireNonNull(salida, "salida");
        Objects.requireNonNull(plazo, "plazo");
        Objects.requireNonNull(situacion, "situacion");
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        if (salida.filter(una -> una.isBefore(llegada)).isPresent()) {
            throw new IllegalArgumentException("La salida no puede ser antes de la llegada");
        }
        if (plazo.isPresent() != situacion.isPresent()) {
            throw new IllegalArgumentException("Un plazo va siempre con su situación");
        }
    }

    /**
     * Los días que pasaron del límite: cero si cumplió, si vence ese día o si no hay plazo.
     *
     * @return los días vencidos
     */
    public int diasVencidos() {
        return situacion.map(una -> Math.max(0, -una.diasRestantes())).orElse(0);
    }
}
