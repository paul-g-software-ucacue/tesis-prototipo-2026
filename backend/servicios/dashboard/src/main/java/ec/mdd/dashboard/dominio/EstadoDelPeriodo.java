package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * El estado del periodo en un momento (D-17, D-130): el distributivo, sus firmas y sus
 * inconsistencias abiertas, leídos de sus dueños. No se guarda.
 *
 * <p>Sin distributivo no hay secciones. Con distributivo, cada sección tiene datos o está en {@code
 * seccionesSinCargar}, nunca las dos: la vista no muestra un cero que no venga de los datos
 * (FR-008).
 *
 * @param periodo el código del periodo
 * @param consultadoEn cuándo se armó (FR-009)
 * @param creado si el periodo tiene distributivo
 * @param distributivo el distributivo, si se leyó
 * @param firmas el documento y su cadena, si se leyeron
 * @param inconsistencias la cuenta de inconsistencias abiertas, si se leyó y hay distributivo
 * @param seccionesSinCargar las secciones que no se pudieron leer
 */
public record EstadoDelPeriodo(
        String periodo,
        Instant consultadoEn,
        boolean creado,
        Optional<DistributivoDelPeriodo> distributivo,
        Optional<FirmasDelPeriodo> firmas,
        Optional<InconsistenciasAbiertas> inconsistencias,
        Set<Seccion> seccionesSinCargar) {

    /** Valida las invariantes de las secciones. */
    public EstadoDelPeriodo {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(consultadoEn, "consultadoEn");
        Objects.requireNonNull(distributivo, "distributivo");
        Objects.requireNonNull(firmas, "firmas");
        Objects.requireNonNull(inconsistencias, "inconsistencias");
        seccionesSinCargar =
                seccionesSinCargar.isEmpty()
                        ? Set.of()
                        : Set.copyOf(EnumSet.copyOf(seccionesSinCargar));
        if (!creado
                && (distributivo.isPresent()
                        || firmas.isPresent()
                        || inconsistencias.isPresent()
                        || !seccionesSinCargar.isEmpty())) {
            throw new IllegalArgumentException("Sin distributivo no hay secciones");
        }
        if ((distributivo.isPresent() && seccionesSinCargar.contains(Seccion.FLUJO))
                || (firmas.isPresent() && seccionesSinCargar.contains(Seccion.FIRMAS))
                || (inconsistencias.isPresent()
                        && seccionesSinCargar.contains(Seccion.INCONSISTENCIAS))) {
            throw new IllegalArgumentException("Una sección tiene datos o está sin cargar");
        }
    }

    /**
     * @param periodo el código del periodo
     * @param consultadoEn cuándo se consultó
     * @return el estado de un periodo sin distributivo
     */
    public static EstadoDelPeriodo sinDistributivo(String periodo, Instant consultadoEn) {
        return new EstadoDelPeriodo(
                periodo,
                consultadoEn,
                false,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Set.of());
    }
}
