package ec.mdd.dashboard.dominio;

/**
 * La cuenta de inconsistencias abiertas de la versión vigente (FR-006, MD-07): las duras y las
 * blandas sin justificar, sin el detalle de cada una.
 *
 * @param version la versión evaluada
 * @param duras las duras
 * @param blandas las blandas sin justificar
 */
public record InconsistenciasAbiertas(int version, int duras, int blandas) {

    /** Valida la versión y las cuentas. */
    public InconsistenciasAbiertas {
        if (version < 1 || duras < 0 || blandas < 0) {
            throw new IllegalArgumentException("Versión desde 1 y cuentas no negativas");
        }
    }

    /**
     * @return las duras más las blandas sin justificar
     */
    public int total() {
        return duras + blandas;
    }
}
