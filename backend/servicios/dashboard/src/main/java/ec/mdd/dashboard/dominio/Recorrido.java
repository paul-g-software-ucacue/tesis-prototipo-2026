package ec.mdd.dashboard.dominio;

import java.util.List;
import java.util.Objects;

/**
 * Los tramos y los eventos como los da Aprobación, antes de sumar nombres y firmas (D-132).
 *
 * @param etapas las etapas activas del periodo, en orden
 * @param tramos en orden de llegada
 * @param eventos en el orden de las transiciones
 */
public record Recorrido(List<EtapaDelRecorrido> etapas, List<Tramo> tramos, List<Evento> eventos) {

    /** Copia las listas. */
    public Recorrido {
        etapas = List.copyOf(Objects.requireNonNull(etapas, "etapas"));
        tramos = List.copyOf(Objects.requireNonNull(tramos, "tramos"));
        eventos = List.copyOf(Objects.requireNonNull(eventos, "eventos"));
    }

    /**
     * Las versiones que llegaron a firma, sin repetir y en orden: las de sus firmas.
     *
     * @return las versiones
     */
    public List<Integer> versionesEnFirma() {
        return tramos.stream()
                .filter(tramo -> Tramo.EN_FIRMA.equals(tramo.etapa()))
                .map(Tramo::version)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Las cuentas que actuaron, sin el sistema y sin repetir, en el orden en que aparecen.
     *
     * @return las cuentas
     */
    public List<String> cuentas() {
        return eventos.stream()
                .filter(evento -> !evento.delSistema())
                .map(Evento::quien)
                .distinct()
                .toList();
    }
}
