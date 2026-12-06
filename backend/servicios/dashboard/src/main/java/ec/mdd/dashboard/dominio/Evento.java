package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un evento del recorrido: una transición, con quién actuó, su nombre y su rol (D-132).
 *
 * @param tipo el tipo de transición
 * @param desde la etapa de la que sale
 * @param hacia la etapa a la que va
 * @param carrera la carrera, en los envíos y las devoluciones de parciales
 * @param version la versión
 * @param quien la cuenta, o {@link #SISTEMA}
 * @param nombre el nombre de la cuenta; la cuenta si no se pudo leer; «Sistema» para el sistema
 * @param rol el rol con el que actuó; vacío si fue el sistema
 * @param momento cuándo
 * @param observacion la observación, si la tiene
 */
public record Evento(
        TipoDeEvento tipo,
        String desde,
        String hacia,
        Optional<String> carrera,
        int version,
        String quien,
        String nombre,
        Optional<String> rol,
        Instant momento,
        Optional<String> observacion) {

    /** La cuenta con la que Aprobación registra lo que hace el sistema. */
    public static final String SISTEMA = "sistema";

    /** Exige los datos y la versión desde 1. */
    public Evento {
        Objects.requireNonNull(tipo, "tipo");
        Objects.requireNonNull(desde, "desde");
        Objects.requireNonNull(hacia, "hacia");
        Objects.requireNonNull(carrera, "carrera");
        Objects.requireNonNull(quien, "quien");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(rol, "rol");
        Objects.requireNonNull(momento, "momento");
        Objects.requireNonNull(observacion, "observacion");
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
    }

    /**
     * Si lo hizo el sistema.
     *
     * @return verdadero con la cuenta {@link #SISTEMA}
     */
    public boolean delSistema() {
        return SISTEMA.equals(quien);
    }

    /**
     * El mismo evento con el nombre de quien actuó.
     *
     * @param otro el nombre
     * @return el evento con ese nombre
     */
    public Evento conNombre(String otro) {
        return new Evento(
                tipo, desde, hacia, carrera, version, quien, otro, rol, momento, observacion);
    }
}
