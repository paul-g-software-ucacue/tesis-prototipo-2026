package ec.mdd.dashboard.dominio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * La carga de un docente, como la calcula Generación (D-134). Sin número de identificación.
 *
 * @param nombre sus apellidos y nombres
 * @param contrato lo de un docente activo; vacío si ya no lo está
 * @param clase sus horas de clase por carrera de la asignatura
 * @param asignadas todas sus horas
 * @param noLectivas sus horas de actividades no lectivas, que van a su carrera base
 */
public record CargaDeDocente(
        String nombre,
        Optional<Contrato> contrato,
        List<HorasEnCarrera> clase,
        BigDecimal asignadas,
        BigDecimal noLectivas) {

    /** Exige los datos y copia la clase. */
    public CargaDeDocente {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(contrato, "contrato");
        clase = List.copyOf(clase);
        Objects.requireNonNull(asignadas, "asignadas");
        Objects.requireNonNull(noLectivas, "noLectivas");
    }

    /**
     * Lo de un docente activo.
     *
     * @param dedicacion TC, MT o TP
     * @param horasContratadas sus horas contratadas
     * @param limite el menor entre sus horas contratadas y el tope de RN-02
     * @param faltan su límite menos sus horas, nunca menos de 0
     * @param sobran sus horas menos su límite, nunca menos de 0
     * @param carreraBase el código de su carrera base
     */
    public record Contrato(
            String dedicacion,
            int horasContratadas,
            BigDecimal limite,
            BigDecimal faltan,
            BigDecimal sobran,
            String carreraBase) {

        /** Exige los datos. */
        public Contrato {
            Objects.requireNonNull(dedicacion, "dedicacion");
            Objects.requireNonNull(limite, "limite");
            Objects.requireNonNull(faltan, "faltan");
            Objects.requireNonNull(sobran, "sobran");
            Objects.requireNonNull(carreraBase, "carreraBase");
        }
    }
}
