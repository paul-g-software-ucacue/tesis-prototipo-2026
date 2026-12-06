package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * La carga docente para el tablero (historia 3 de D-131, D-134), armada en el momento sin guardar
 * nada. La carga está en {@code seccionesSinCargar} o tiene datos, nunca las dos.
 *
 * @param periodo el periodo
 * @param consultadoEn cuándo se armó
 * @param creado si el periodo tiene distributivo
 * @param carga la de cada docente
 * @param seccionesSinCargar las que no se pudieron leer
 */
public record CargaDocenteDelTablero(
        String periodo,
        Instant consultadoEn,
        boolean creado,
        Optional<CargaDocente> carga,
        Set<SeccionDeLaCarga> seccionesSinCargar) {

    /** Exige las invariantes. */
    public CargaDocenteDelTablero {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(consultadoEn, "consultadoEn");
        Objects.requireNonNull(carga, "carga");
        seccionesSinCargar =
                seccionesSinCargar.isEmpty()
                        ? Set.of()
                        : Set.copyOf(EnumSet.copyOf(seccionesSinCargar));
        if (!creado && (carga.isPresent() || !seccionesSinCargar.isEmpty())) {
            throw new IllegalArgumentException("Un periodo sin distributivo no tiene carga");
        }
        if (creado && carga.isPresent() == seccionesSinCargar.contains(SeccionDeLaCarga.CARGA)) {
            throw new IllegalArgumentException("Con distributivo, la carga o su aviso");
        }
    }

    /**
     * Un periodo sin distributivo.
     *
     * @param periodo el periodo
     * @param consultadoEn cuándo
     * @return la carga vacía
     */
    public static CargaDocenteDelTablero sinDistributivo(String periodo, Instant consultadoEn) {
        return new CargaDocenteDelTablero(periodo, consultadoEn, false, Optional.empty(), Set.of());
    }
}
