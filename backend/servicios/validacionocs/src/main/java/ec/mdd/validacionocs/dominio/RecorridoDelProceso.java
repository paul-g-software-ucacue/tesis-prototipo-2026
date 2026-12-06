package ec.mdd.validacionocs.dominio;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * El recorrido del distributivo por las etapas (historia 1 del tablero, D-132): los tramos, con su
 * plazo evaluado por su dueño (principio VI, D-114), y los eventos, con el rol de quien actuó.
 *
 * @param periodo el periodo
 * @param etapas las etapas activas del periodo, en orden
 * @param tramos en orden de llegada; solo el último puede estar en curso
 * @param eventos en el orden de las transiciones
 */
public record RecorridoDelProceso(
        String periodo,
        List<EtapaDelRecorrido> etapas,
        List<TramoDeEtapa> tramos,
        List<EventoDelRecorrido> eventos) {

    /** Exige los datos, al menos un tramo y que solo el último esté en curso. */
    public RecorridoDelProceso {
        Objects.requireNonNull(periodo, "periodo");
        etapas = List.copyOf(etapas);
        tramos = List.copyOf(tramos);
        eventos = List.copyOf(eventos);
        if (tramos.isEmpty()) {
            throw new IllegalArgumentException("El recorrido empieza con la creación");
        }
        for (int i = 0; i < tramos.size() - 1; i++) {
            if (tramos.get(i).salida().isEmpty()) {
                throw new IllegalArgumentException("Solo el último tramo puede estar en curso");
            }
        }
    }

    /**
     * Arma el recorrido de un proceso. El primer tramo es BORRADOR_CARRERA desde la creación del
     * distributivo; cada transición que cambia de etapa cierra el tramo y abre otro; las que van de
     * la etapa a la misma (un envío que no es el último, la versión nueva) solo pueden subir la
     * versión del tramo.
     *
     * @param proceso el proceso, con su copia de la configuración
     * @param plazos los días de cada etapa
     * @param hoy el día de la consulta, en {@link ProcesoAprobacion#ZONA}
     * @return el recorrido
     */
    public static RecorridoDelProceso de(
            ProcesoAprobacion proceso, PlazosDeEtapas plazos, LocalDate hoy) {
        Objects.requireNonNull(plazos, "plazos");
        Objects.requireNonNull(hoy, "hoy");
        List<TramoDeEtapa> tramos = new ArrayList<>();
        TipoDeEtapa etapa = TipoDeEtapa.BORRADOR_CARRERA;
        int version = 1;
        Instant llegada = proceso.distributivoCreadoEn();
        List<EventoDelRecorrido> eventos = new ArrayList<>();
        for (Transicion una : proceso.transiciones()) {
            eventos.addAll(eventos(proceso, una));
            if (una.desde() != una.hacia()) {
                tramos.add(
                        tramo(
                                proceso,
                                plazos,
                                hoy,
                                etapa,
                                version,
                                llegada,
                                Optional.of(una.momento())));
                etapa = una.hacia();
                version = una.version();
                llegada = una.momento();
            } else {
                version = Math.max(version, una.version());
            }
        }
        tramos.add(tramo(proceso, plazos, hoy, etapa, version, llegada, Optional.empty()));
        List<EtapaDelRecorrido> activas =
                proceso.etapas().stream()
                        .filter(EtapaDelProceso::activa)
                        .map(
                                una ->
                                        new EtapaDelRecorrido(
                                                una.tipo(), una.nombre(), plazos.de(una.tipo())))
                        .toList();
        return new RecorridoDelProceso(proceso.periodo(), activas, tramos, eventos);
    }

    private static TramoDeEtapa tramo(
            ProcesoAprobacion proceso,
            PlazosDeEtapas plazos,
            LocalDate hoy,
            TipoDeEtapa etapa,
            int version,
            Instant llegada,
            Optional<Instant> salida) {
        OptionalInt dias = etapa == TipoDeEtapa.PUBLICADO ? OptionalInt.empty() : plazos.de(etapa);
        Optional<Plazo> plazo =
                dias.isPresent()
                        ? Optional.of(Plazo.de(etapa, llegada, dias.getAsInt()))
                        : Optional.empty();
        LocalDate dia =
                salida.map(una -> LocalDate.ofInstant(una, ProcesoAprobacion.ZONA)).orElse(hoy);
        return new TramoDeEtapa(
                etapa,
                proceso.etapaDe(etapa).nombre(),
                version,
                llegada,
                salida,
                plazo,
                plazo.map(uno -> uno.en(dia)));
    }

    // Una devolución de varios parciales da un evento por carrera; las demás, uno.
    private static List<EventoDelRecorrido> eventos(ProcesoAprobacion proceso, Transicion una) {
        Optional<String> rol = rol(proceso, una);
        String quien = una.rechazo().map(RechazoDelFirmante::rechazadoPor).orElse(una.quien());
        if (una.tipo() == TipoDeTransicion.DEVOLUCION) {
            List<EventoDelRecorrido> porCarrera = new ArrayList<>();
            for (Map.Entry<String, Observacion> devuelta : una.observaciones().entrySet()) {
                porCarrera.add(
                        evento(
                                una,
                                Optional.of(devuelta.getKey()),
                                quien,
                                rol,
                                Optional.of(devuelta.getValue().texto())));
            }
            return porCarrera;
        }
        Optional<String> observacion =
                una.rechazo()
                        .map(rechazo -> rechazo.observacion().texto())
                        .or(() -> una.observacionDeRevision().map(Observacion::texto))
                        .or(() -> una.reforma().map(reforma -> reforma.motivo().texto()));
        return List.of(evento(una, una.carrera(), quien, rol, observacion));
    }

    private static EventoDelRecorrido evento(
            Transicion una,
            Optional<String> carrera,
            String quien,
            Optional<String> rol,
            Optional<String> observacion) {
        return new EventoDelRecorrido(
                una.tipo(),
                una.desde(),
                una.hacia(),
                carrera,
                una.version(),
                quien,
                rol,
                una.momento(),
                observacion);
    }

    // Research §2: el rechazo guarda el rol del firmante; la reforma la inicia el rol de
    // EN_REVISION_VRA (D-113); lo demás, el rol de la etapa de la que sale. El sistema no tiene
    // rol.
    private static Optional<String> rol(ProcesoAprobacion proceso, Transicion una) {
        if (una.rechazo().isPresent()) {
            return una.rechazo().map(RechazoDelFirmante::rol);
        }
        if (ProcesoAprobacion.SISTEMA.equals(una.quien())) {
            return Optional.empty();
        }
        TipoDeEtapa etapa =
                una.tipo() == TipoDeTransicion.REFORMA ? TipoDeEtapa.EN_REVISION_VRA : una.desde();
        return Optional.of(proceso.etapaDe(etapa).rol());
    }
}
