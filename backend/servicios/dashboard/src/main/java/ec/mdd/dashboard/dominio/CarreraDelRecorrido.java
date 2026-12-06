package ec.mdd.dashboard.dominio;

import java.util.Objects;
import java.util.Optional;

/**
 * Una carrera del tablero, con su sede para filtrar por unidad (D-132).
 *
 * @param codigo el código
 * @param nombre el nombre de Académico, o el código si no se pudo leer
 * @param sede la unidad orgánica de la carrera
 * @param nombreDeSede el nombre de esa unidad
 */
public record CarreraDelRecorrido(
        String codigo, String nombre, Optional<String> sede, Optional<String> nombreDeSede) {

    /** Exige los datos. */
    public CarreraDelRecorrido {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(sede, "sede");
        Objects.requireNonNull(nombreDeSede, "nombreDeSede");
    }

    /**
     * Una carrera de la que solo se sabe el código, cuando Académico no respondió.
     *
     * @param codigo el código
     * @return la carrera, con el código como nombre y sin sede
     */
    public static CarreraDelRecorrido soloCodigo(String codigo) {
        return new CarreraDelRecorrido(codigo, codigo, Optional.empty(), Optional.empty());
    }
}
