package ec.mdd.roles.puertos.salida;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** La unidad de cada gestor, en el esquema {@code roles} (F08-H01). */
public interface RepositorioUnidadesDeGestores {

    /** La unidad de cada usuario que tiene una. */
    Map<String, String> todas();

    /** La unidad del usuario, si tiene. */
    Optional<String> de(String usuario);

    /** Guarda la unidad del usuario, con quién y cuándo; reemplaza la que tenga. */
    void guardar(String usuario, String unidad, String quien, Instant momento);

    /**
     * Quita la unidad del usuario.
     *
     * @return si tenía una
     */
    boolean quitar(String usuario);
}
