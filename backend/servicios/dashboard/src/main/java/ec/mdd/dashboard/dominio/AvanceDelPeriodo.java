package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * El avance por carrera para el tablero (historia 2 de D-131, D-133): el parcial de cada carrera y
 * sus inconsistencias, armado en el momento sin guardar nada. Una sección está en {@code
 * seccionesSinCargar} o tiene datos, nunca las dos.
 *
 * @param periodo el periodo
 * @param consultadoEn cuándo se armó
 * @param creado si el periodo tiene distributivo
 * @param parciales el estado del parcial de cada carrera, con su código
 * @param inconsistencias las inconsistencias por carrera
 * @param seccionesSinCargar las que no se pudieron leer
 */
public record AvanceDelPeriodo(
        String periodo,
        Instant consultadoEn,
        boolean creado,
        List<ParcialDeCarrera> parciales,
        Optional<InconsistenciasPorCarrera> inconsistencias,
        Set<SeccionDelAvance> seccionesSinCargar) {

    /** Exige las invariantes. */
    public AvanceDelPeriodo {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(consultadoEn, "consultadoEn");
        parciales = List.copyOf(parciales);
        Objects.requireNonNull(inconsistencias, "inconsistencias");
        seccionesSinCargar =
                seccionesSinCargar.isEmpty()
                        ? Set.of()
                        : Set.copyOf(EnumSet.copyOf(seccionesSinCargar));
        if (!creado
                && (!parciales.isEmpty()
                        || inconsistencias.isPresent()
                        || !seccionesSinCargar.isEmpty())) {
            throw new IllegalArgumentException("Un periodo sin distributivo no tiene avance");
        }
        if (seccionesSinCargar.contains(SeccionDelAvance.PARCIALES) && !parciales.isEmpty()) {
            throw new IllegalArgumentException("Los parciales sin cargar no tienen datos");
        }
        if (seccionesSinCargar.contains(SeccionDelAvance.INCONSISTENCIAS)
                && inconsistencias.isPresent()) {
            throw new IllegalArgumentException("Las inconsistencias sin cargar no tienen datos");
        }
        if (creado
                && !seccionesSinCargar.contains(SeccionDelAvance.INCONSISTENCIAS)
                && inconsistencias.isEmpty()) {
            throw new IllegalArgumentException("Con distributivo, las inconsistencias o su aviso");
        }
    }

    /**
     * Un periodo sin distributivo.
     *
     * @param periodo el periodo
     * @param consultadoEn cuándo
     * @return el avance vacío
     */
    public static AvanceDelPeriodo sinDistributivo(String periodo, Instant consultadoEn) {
        return new AvanceDelPeriodo(
                periodo, consultadoEn, false, List.of(), Optional.empty(), Set.of());
    }
}
