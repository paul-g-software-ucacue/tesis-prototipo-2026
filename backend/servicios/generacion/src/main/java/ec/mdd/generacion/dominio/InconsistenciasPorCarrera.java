package ec.mdd.generacion.dominio;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Las inconsistencias del panel repartidas por carrera, para el tablero (D-133). Cada una va a una
 * sola carrera, o a «Sin carrera», así que la suma es el total del panel:
 *
 * <ul>
 *   <li>la de un paralelo, a la carrera del paralelo;
 *   <li>la de una carrera, a esa carrera;
 *   <li>la de un docente, a su carrera si sus clases propuestas son de una sola; si son de varias o
 *       de ninguna, a «Sin carrera»;
 *   <li>la del periodo, a «Sin carrera».
 * </ul>
 *
 * @param numero el número de la versión evaluada; 0 sin distributivo
 * @param carreras de la que tiene más abiertas a la que tiene menos; «Sin carrera» al final
 */
public record InconsistenciasPorCarrera(int numero, List<DeCarrera> carreras) {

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

        /** Las abiertas, duras y blandas. */
        public int abiertas() {
            return duras + blandas;
        }
    }

    /** Copia la lista. */
    public InconsistenciasPorCarrera {
        carreras = List.copyOf(carreras);
    }

    /**
     * Reparte el panel.
     *
     * @param panel el panel de la versión vigente
     * @param version la versión vigente, con sus propuestas
     * @param oferta las asignaturas-paralelo del periodo
     * @return las cuentas por carrera
     */
    public static InconsistenciasPorCarrera de(
            PanelDeInconsistencias panel,
            VersionDistributivo version,
            List<AsignaturaParalelo> oferta) {
        Map<String, String> carreraDelParalelo =
                oferta.stream()
                        .collect(
                                Collectors.toMap(
                                        una -> una.asignatura().codigo() + "/" + una.paralelo(),
                                        AsignaturaParalelo::carrera,
                                        (una, otra) -> una));
        Map<String, Set<String>> carrerasDelDocente =
                version.propuestas().stream()
                        .collect(
                                Collectors.groupingBy(
                                        Propuesta::docente,
                                        Collectors.mapping(
                                                Propuesta::carrera, Collectors.toSet())));
        Map<String, int[]> cuentas = new TreeMap<>();
        int[] sinCarrera = new int[3];
        for (EntradaDelPanel entrada : panel.entradas()) {
            ObjetoAfectado objeto = entrada.inconsistencia().objeto();
            Optional<String> carrera =
                    switch (objeto.clase()) {
                        case PARALELO ->
                                Optional.ofNullable(carreraDelParalelo.get(objeto.clave()));
                        case CARRERA -> Optional.of(objeto.clave());
                        case DOCENTE -> {
                            Set<String> suyas =
                                    carrerasDelDocente.getOrDefault(objeto.clave(), Set.of());
                            yield suyas.size() == 1
                                    ? Optional.of(suyas.iterator().next())
                                    : Optional.empty();
                        }
                        case PERIODO -> Optional.empty();
                    };
            int[] suya =
                    carrera.map(una -> cuentas.computeIfAbsent(una, c -> new int[3]))
                            .orElse(sinCarrera);
            if (!entrada.abierta()) {
                suya[2]++;
            } else if (entrada.inconsistencia().severidad() == Severidad.DURA) {
                suya[0]++;
            } else {
                suya[1]++;
            }
        }
        List<DeCarrera> carreras = new ArrayList<>();
        cuentas.forEach(
                (codigo, cuenta) ->
                        carreras.add(
                                new DeCarrera(
                                        Optional.of(codigo), cuenta[0], cuenta[1], cuenta[2])));
        carreras.sort(Comparator.comparingInt(DeCarrera::abiertas).reversed());
        if (sinCarrera[0] + sinCarrera[1] + sinCarrera[2] > 0) {
            carreras.add(
                    new DeCarrera(Optional.empty(), sinCarrera[0], sinCarrera[1], sinCarrera[2]));
        }
        return new InconsistenciasPorCarrera(panel.numero(), carreras);
    }
}
