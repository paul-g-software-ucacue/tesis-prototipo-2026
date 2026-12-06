package ec.mdd.generacion.dominio;

import java.util.Objects;

/**
 * Lo que Generación sabe de un docente activo para sugerirlo y para su carga docente. Es un tipo
 * propio de este contexto, no el de Docentes (principio V).
 *
 * @param tipoIdentificacion cédula o pasaporte (F19-H01, D-119)
 * @param identificacion su número de identificación
 * @param nombre sus apellidos y nombres
 * @param dedicacion su dedicación
 * @param horasContratadas sus horas semanales contratadas
 * @param carreraBase el código de su carrera base, donde cuentan sus actividades no lectivas en la
 *     carga docente del tablero (D-134)
 * @param formacion lo que suma a la afinidad
 */
public record DocenteActivo(
        TipoDeIdentificacion tipoIdentificacion,
        String identificacion,
        String nombre,
        Dedicacion dedicacion,
        int horasContratadas,
        String carreraBase,
        FormacionDelDocente formacion) {

    /** Exige los datos. */
    public DocenteActivo {
        Objects.requireNonNull(tipoIdentificacion, "tipoIdentificacion");
        Objects.requireNonNull(identificacion, "identificacion");
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(dedicacion, "dedicacion");
        Objects.requireNonNull(carreraBase, "carreraBase");
        Objects.requireNonNull(formacion, "formacion");
    }
}
