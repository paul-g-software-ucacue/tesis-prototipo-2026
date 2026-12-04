package ec.mdd.generacion.dominio;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Un proyecto asignable en el periodo en el que participa un docente. Es un tipo propio de este
 * contexto, no el de Docentes (principio V).
 *
 * @param codigo su código
 * @param nombre su nombre
 * @param tipo su tipo, como texto: Generación solo lo compara con el catálogo
 * @param horasAprobadas las horas semanales del docente como participante, el tope de lo que se le
 *     asigna contra el proyecto (D-125); {@code null} si no se conocen, y entonces no hay tope
 * @param unidad la unidad del proyecto, la de la gestión de su tipo (D-124); {@code null} si no hay
 *     una sola
 */
public record ProyectoDelDocente(
        String codigo, String nombre, String tipo, BigDecimal horasAprobadas, String unidad) {

    /** Exige los datos. */
    public ProyectoDelDocente {
        Objects.requireNonNull(codigo, "codigo");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(tipo, "tipo");
    }

    /** Un proyecto sin horas aprobadas ni unidad conocidas. */
    public ProyectoDelDocente(String codigo, String nombre, String tipo) {
        this(codigo, nombre, tipo, null, null);
    }
}
