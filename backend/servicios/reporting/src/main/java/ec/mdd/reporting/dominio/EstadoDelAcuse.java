package ec.mdd.reporting.dominio;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * El acuse del docente de la sesión en «Mi distributivo» (F21-H02, FR-009, D-123): la versión
 * publicada vigente, su acuse si lo registró y, si no, el último de una versión anterior del
 * periodo.
 *
 * @param publicacion la versión publicada vigente
 * @param acuse el de esa versión; vacío si está pendiente
 * @param anterior el último de una versión anterior; vacío si hay acuse o nunca acusó
 */
public record EstadoDelAcuse(
        Publicacion publicacion, Optional<Acuse> acuse, Optional<Acuse> anterior) {

    /** Exige la publicación; un acuse y un anterior a la vez no tienen sentido. */
    public EstadoDelAcuse {
        Objects.requireNonNull(publicacion, "publicacion");
        Objects.requireNonNull(acuse, "acuse");
        Objects.requireNonNull(anterior, "anterior");
        if (acuse.isPresent() && anterior.isPresent()) {
            throw new IllegalArgumentException("con el acuse de la versión no va un anterior");
        }
    }

    /**
     * @param publicacion la versión publicada vigente
     * @param delDocente los acuses del docente en el periodo, en cualquier orden
     * @return el estado
     */
    public static EstadoDelAcuse de(Publicacion publicacion, List<Acuse> delDocente) {
        Optional<Acuse> deLaVersion =
                delDocente.stream()
                        .filter(uno -> uno.version() == publicacion.version())
                        .findFirst();
        Optional<Acuse> anterior =
                deLaVersion.isPresent()
                        ? Optional.empty()
                        : ultimoAnterior(publicacion.version(), delDocente);
        return new EstadoDelAcuse(publicacion, deLaVersion, anterior);
    }

    /** El acuse de la versión anterior más reciente; nunca uno de una versión igual o mayor. */
    static Optional<Acuse> ultimoAnterior(int version, List<Acuse> acuses) {
        return acuses.stream()
                .filter(uno -> uno.version() < version)
                .max(Comparator.comparingInt(Acuse::version));
    }
}
