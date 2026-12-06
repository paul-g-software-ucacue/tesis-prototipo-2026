package ec.mdd.generacion.dominio;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * La carga de un docente en la versión vigente, para el tablero (D-134). Sin número de
 * identificación (principio IX).
 *
 * @param nombre sus apellidos y nombres
 * @param contrato su dedicación, sus horas contratadas, su límite y su carrera base; vacío si ya no
 *     está activo
 * @param clase sus horas de clase por carrera de la asignatura, por código y sin ceros
 * @param noLectivas sus horas de actividades no lectivas, que van a su carrera base
 */
public record CargaDeDocente(
        String nombre,
        Optional<Contrato> contrato,
        List<HorasEnCarrera> clase,
        BigDecimal noLectivas) {

    /** Exige los datos, copia la clase y unas horas no lectivas no negativas. */
    public CargaDeDocente {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(contrato, "contrato");
        clase = List.copyOf(clase);
        if (noLectivas == null || noLectivas.signum() < 0) {
            throw new IllegalArgumentException("Las horas no lectivas no pueden ser negativas");
        }
    }

    /** Todas sus horas: la clase de todas las carreras y las no lectivas. */
    public BigDecimal asignadas() {
        return clase.stream().map(HorasEnCarrera::horas).reduce(noLectivas, BigDecimal::add);
    }

    /** Su límite menos sus horas, nunca menos de 0 (D-75); vacío si ya no está activo. */
    public Optional<BigDecimal> faltan() {
        return contrato.map(suyo -> suyo.limite().subtract(asignadas()).max(BigDecimal.ZERO));
    }

    /** Sus horas menos su límite, nunca menos de 0; vacío si ya no está activo. */
    public Optional<BigDecimal> sobran() {
        return contrato.map(suyo -> asignadas().subtract(suyo.limite()).max(BigDecimal.ZERO));
    }

    /**
     * Lo que se sabe de un docente activo.
     *
     * @param dedicacion su dedicación
     * @param horasContratadas sus horas semanales contratadas
     * @param limite el menor entre sus horas contratadas y el tope de RN-02
     * @param carreraBase el código de su carrera base
     */
    public record Contrato(
            Dedicacion dedicacion, int horasContratadas, BigDecimal limite, String carreraBase) {

        /** Exige los datos. */
        public Contrato {
            Objects.requireNonNull(dedicacion, "dedicacion");
            Objects.requireNonNull(limite, "limite");
            Objects.requireNonNull(carreraBase, "carreraBase");
        }
    }
}
