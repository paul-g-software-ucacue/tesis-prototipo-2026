package ec.mdd.reporting.dominio;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * El seguimiento de los acuses (glosario: Seguimiento de los acuses; F21-H02, US2, D-123): cada
 * docente con carga en la versión publicada vigente, una vez, con su acuse de esa versión o, si no
 * lo tiene, el último de una versión anterior; y el resumen. Se calcula; no se guarda.
 *
 * <p>Los docentes son los del contenido congelado de la versión (D-117), los mismos del reporte
 * general, así que el seguimiento no puede listar a otros. El acuse de alguien que ya no está en la
 * versión no cuenta.
 *
 * @param publicacion la versión publicada vigente
 * @param docentes por nombre y, a igual nombre, por identificación
 */
public record SeguimientoDeAcuses(Publicacion publicacion, List<DelDocente> docentes) {

    /** Exige la publicación y copia la lista. */
    public SeguimientoDeAcuses {
        Objects.requireNonNull(publicacion, "publicacion");
        docentes = List.copyOf(docentes);
    }

    /**
     * @param publicacion la versión publicada vigente
     * @param deLaVersion los docentes de su contenido congelado
     * @param delPeriodo los acuses del periodo, de cualquier versión
     * @return el seguimiento
     */
    public static SeguimientoDeAcuses de(
            Publicacion publicacion, DocentesDeLaVersion deLaVersion, List<Acuse> delPeriodo) {
        Map<String, List<Acuse>> porDocente =
                delPeriodo.stream().collect(Collectors.groupingBy(Acuse::identificacion));
        List<DelDocente> filas =
                deLaVersion.docentes().stream()
                        .map(
                                docente -> {
                                    EstadoDelAcuse estado =
                                            EstadoDelAcuse.de(
                                                    publicacion,
                                                    porDocente.getOrDefault(
                                                            docente.identificacion(), List.of()));
                                    return new DelDocente(
                                            docente.identificacion(),
                                            docente.nombre(),
                                            estado.acuse(),
                                            estado.anterior());
                                })
                        .distinct()
                        .sorted(
                                Comparator.comparing(DelDocente::nombre)
                                        .thenComparing(DelDocente::identificacion))
                        .toList();
        return new SeguimientoDeAcuses(publicacion, filas);
    }

    /** Los docentes que acusaron la versión. */
    public int acusados() {
        return (int) docentes.stream().filter(fila -> fila.acuse().isPresent()).count();
    }

    /** Los que faltan. */
    public int pendientes() {
        return total() - acusados();
    }

    /** Los docentes con carga en la versión. */
    public int total() {
        return docentes.size();
    }

    /**
     * Un docente del seguimiento.
     *
     * @param identificacion su número de identificación
     * @param nombre sus apellidos y nombres
     * @param acuse el de la versión vigente; vacío si está pendiente
     * @param anterior el último de una versión anterior; vacío si hay acuse o nunca acusó
     */
    public record DelDocente(
            String identificacion, String nombre, Optional<Acuse> acuse, Optional<Acuse> anterior) {

        /** Exige todos los datos. */
        public DelDocente {
            Objects.requireNonNull(identificacion, "identificacion");
            Objects.requireNonNull(nombre, "nombre");
            Objects.requireNonNull(acuse, "acuse");
            Objects.requireNonNull(anterior, "anterior");
        }
    }
}
