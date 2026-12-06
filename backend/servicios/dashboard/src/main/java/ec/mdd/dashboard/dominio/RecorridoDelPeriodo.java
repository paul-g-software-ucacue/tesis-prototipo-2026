package ec.mdd.dashboard.dominio;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * El recorrido del periodo para el tablero (historia 1, D-131, D-132): armado en el momento, sin
 * guardar nada. Una sección está en {@code seccionesSinCargar} o tiene datos, nunca las dos.
 *
 * @param periodo el periodo
 * @param consultadoEn cuándo se armó
 * @param creado si el periodo tiene distributivo
 * @param carreras las carreras con su sede
 * @param etapas las etapas activas del periodo, en orden
 * @param tramos los tramos, en orden de llegada
 * @param eventos los eventos, con el nombre de quien actuó
 * @param firmas las firmas de cada versión que llegó a firma
 * @param seccionesSinCargar las que no se pudieron leer
 */
public record RecorridoDelPeriodo(
        String periodo,
        Instant consultadoEn,
        boolean creado,
        List<CarreraDelRecorrido> carreras,
        List<EtapaDelRecorrido> etapas,
        List<Tramo> tramos,
        List<Evento> eventos,
        List<FirmasDeVersion> firmas,
        Set<SeccionDelRecorrido> seccionesSinCargar) {

    /** Exige las invariantes del data-model. */
    public RecorridoDelPeriodo {
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(consultadoEn, "consultadoEn");
        carreras = List.copyOf(carreras);
        etapas = List.copyOf(etapas);
        tramos = List.copyOf(tramos);
        eventos = List.copyOf(eventos);
        firmas = List.copyOf(firmas);
        seccionesSinCargar =
                seccionesSinCargar.isEmpty()
                        ? Set.of()
                        : Set.copyOf(EnumSet.copyOf(seccionesSinCargar));
        if (!creado
                && (!carreras.isEmpty()
                        || !etapas.isEmpty()
                        || !tramos.isEmpty()
                        || !eventos.isEmpty()
                        || !firmas.isEmpty()
                        || !seccionesSinCargar.isEmpty())) {
            throw new IllegalArgumentException("Un periodo sin distributivo no tiene recorrido");
        }
        if (seccionesSinCargar.contains(SeccionDelRecorrido.RECORRIDO)
                && (!etapas.isEmpty()
                        || !tramos.isEmpty()
                        || !eventos.isEmpty()
                        || !firmas.isEmpty())) {
            throw new IllegalArgumentException(
                    "Sin el recorrido no hay etapas, tramos, eventos ni firmas");
        }
        if (seccionesSinCargar.contains(SeccionDelRecorrido.FIRMAS) && !firmas.isEmpty()) {
            throw new IllegalArgumentException("Las firmas sin cargar no tienen datos");
        }
        for (int i = 0; i < tramos.size() - 1; i++) {
            if (tramos.get(i).salida().isEmpty()) {
                throw new IllegalArgumentException("Solo el último tramo puede estar en curso");
            }
        }
        List<Integer> enFirma = new Recorrido(List.of(), tramos, List.of()).versionesEnFirma();
        if (firmas.stream().anyMatch(una -> !enFirma.contains(una.version()))) {
            throw new IllegalArgumentException("Solo hay firmas de versiones que llegaron a firma");
        }
    }

    /**
     * Un periodo sin distributivo.
     *
     * @param periodo el periodo
     * @param consultadoEn cuándo
     * @return el recorrido vacío
     */
    public static RecorridoDelPeriodo sinDistributivo(String periodo, Instant consultadoEn) {
        return new RecorridoDelPeriodo(
                periodo,
                consultadoEn,
                false,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                Set.of());
    }
}
