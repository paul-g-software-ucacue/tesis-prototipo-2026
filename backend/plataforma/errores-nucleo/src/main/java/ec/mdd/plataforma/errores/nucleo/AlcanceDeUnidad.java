package ec.mdd.plataforma.errores.nucleo;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Qué unidad ve un usuario sobre los proyectos (F08-H01, D-64, D-124, RF-03). Decide con los
 * nombres de sus autoridades, que {@code AutoridadesDelToken} arma en cada proceso: los servicios
 * no conocen el token. Es la hermana de {@link AlcanceDeCarrera}, con la unidad del Gestor de
 * investigación o de vinculación.
 *
 * <p>Recibe los permisos que abren la operación. Con alguno de ellos sobre todo, ve todas las
 * unidades. Con todos los suyos solo sobre lo propio, solo la suya. Sin ninguno, no decide: el
 * permiso de la operación ya lo dejó fuera.
 */
public final class AlcanceDeUnidad {

    /** Prefijo de la autoridad con la unidad del usuario. */
    public static final String PREFIJO_UNIDAD = "UNIDAD_";

    private static final String PREFIJO_PERMISO = "PERMISO_";

    private AlcanceDeUnidad() {}

    /**
     * La unidad a la que se limita el usuario.
     *
     * @param autoridades los nombres de sus autoridades
     * @param permisos los permisos alternativos de la operación, como {@code PROYECTOS:LECTURA}
     * @return vacío si ve todas; su unidad si solo ve lo propio
     * @throws UnidadSinIndicar si solo ve lo propio y no tiene unidad
     */
    public static Optional<String> propia(Collection<String> autoridades, List<String> permisos) {
        Set<String> suyas = Set.copyOf(autoridades);
        List<String> tiene =
                permisos.stream()
                        .filter(permiso -> suyas.contains(PREFIJO_PERMISO + permiso))
                        .toList();
        boolean soloLoPropio =
                !tiene.isEmpty()
                        && tiene.stream()
                                .allMatch(
                                        permiso ->
                                                suyas.contains(
                                                        AlcanceDeCarrera.PREFIJO_PROPIO + permiso));
        if (!soloLoPropio) {
            return Optional.empty();
        }
        return Optional.of(
                suyas.stream()
                        .filter(autoridad -> autoridad.startsWith(PREFIJO_UNIDAD))
                        .map(autoridad -> autoridad.substring(PREFIJO_UNIDAD.length()))
                        .findFirst()
                        .orElseThrow(UnidadSinIndicar::new));
    }
}
