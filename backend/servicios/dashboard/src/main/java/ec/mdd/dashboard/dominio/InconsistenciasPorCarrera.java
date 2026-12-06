package ec.mdd.dashboard.dominio;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Las inconsistencias de la versión vigente por carrera, como las reparte Generación (D-133).
 *
 * @param version la versión evaluada
 * @param carreras de la que tiene más abiertas a la que tiene menos; «Sin carrera» al final
 */
public record InconsistenciasPorCarrera(int version, List<DeCarrera> carreras) {

    /**
     * Las de una carrera.
     *
     * @param carrera su código; vacío es «Sin carrera»
     * @param duras las duras abiertas
     * @param blandas las blandas abiertas
     * @param justificadas las blandas justificadas
     */
    public record DeCarrera(Optional<String> carrera, int duras, int blandas, int justificadas) {

        /** Exige los datos. */
        public DeCarrera {
            Objects.requireNonNull(carrera, "carrera");
            if (duras < 0 || blandas < 0 || justificadas < 0) {
                throw new IllegalArgumentException("Las cuentas no son negativas");
            }
        }
    }

    /** Exige una versión y copia la lista. */
    public InconsistenciasPorCarrera {
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        carreras = List.copyOf(carreras);
    }
}
