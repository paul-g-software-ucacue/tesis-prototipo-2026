package ec.mdd.dashboard.dominio;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * El distributivo del periodo como lo informa Aprobación: la etapa, la versión vigente, el plazo y
 * el parcial de cada carrera (FR-002, FR-003), con el rechazo en firma, la publicación y la reforma
 * cuando los hay. Los parciales van por nombre de carrera.
 *
 * @param etapa el tipo de etapa de Aprobación
 * @param nombreDeEtapa el nombre de la etapa en la configuración del distributivo
 * @param version la versión vigente
 * @param plazo el plazo de la etapa; vacío solo en PUBLICADO, que no tiene plazo
 * @param parciales el parcial de cada carrera
 * @param rechazoEnFirma el rechazo en firma, mientras Aprobación lo informa
 * @param publicacion la publicación, desde que se publica
 * @param reforma la reforma en curso
 */
public record DistributivoDelPeriodo(
        String etapa,
        String nombreDeEtapa,
        int version,
        Optional<Plazo> plazo,
        List<ParcialDeCarrera> parciales,
        Optional<RechazoEnFirma> rechazoEnFirma,
        Optional<Publicacion> publicacion,
        Optional<Reforma> reforma) {

    private static final String PUBLICADO = "PUBLICADO";

    /** Valida los datos y ordena los parciales por nombre de carrera. */
    public DistributivoDelPeriodo {
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(nombreDeEtapa, "nombreDeEtapa");
        Objects.requireNonNull(plazo, "plazo");
        Objects.requireNonNull(rechazoEnFirma, "rechazoEnFirma");
        Objects.requireNonNull(publicacion, "publicacion");
        Objects.requireNonNull(reforma, "reforma");
        if (version < 1) {
            throw new IllegalArgumentException("La versión empieza en 1");
        }
        if (plazo.isEmpty() && !PUBLICADO.equals(etapa)) {
            throw new IllegalArgumentException("Solo PUBLICADO no tiene plazo");
        }
        parciales =
                parciales.stream()
                        .sorted(
                                Comparator.comparing(ParcialDeCarrera::nombre)
                                        .thenComparing(ParcialDeCarrera::carrera))
                        .toList();
    }

    /**
     * @param estado el estado del parcial
     * @return cuántas carreras tienen su parcial en ese estado
     */
    public int parcialesPor(EstadoDelParcial estado) {
        return (int) parciales.stream().filter(parcial -> parcial.estado() == estado).count();
    }

    /**
     * El mismo distributivo con el nombre de cada carrera; la que no está en los nombres queda con
     * su código.
     *
     * @param nombres el nombre de cada carrera, por código
     * @return el distributivo con los nombres
     */
    public DistributivoDelPeriodo conNombres(Map<String, String> nombres) {
        return new DistributivoDelPeriodo(
                etapa,
                nombreDeEtapa,
                version,
                plazo,
                parciales.stream()
                        .map(
                                parcial ->
                                        new ParcialDeCarrera(
                                                parcial.carrera(),
                                                nombres.getOrDefault(
                                                        parcial.carrera(), parcial.carrera()),
                                                parcial.estado()))
                        .toList(),
                rechazoEnFirma,
                publicacion,
                reforma);
    }
}
