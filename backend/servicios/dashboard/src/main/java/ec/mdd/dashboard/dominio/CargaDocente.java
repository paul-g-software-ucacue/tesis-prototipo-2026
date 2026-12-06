package ec.mdd.dashboard.dominio;

import java.util.List;

/**
 * La carga de cada docente en la versión vigente, de Generación (D-134).
 *
 * @param version la versión vigente
 * @param docentes por nombre
 */
public record CargaDocente(int version, List<CargaDeDocente> docentes) {

    /** Exige una versión y copia la lista. */
    public CargaDocente {
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        docentes = List.copyOf(docentes);
    }
}
