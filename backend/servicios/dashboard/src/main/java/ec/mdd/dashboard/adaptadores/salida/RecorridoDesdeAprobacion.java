package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.EtapaDelRecorrido;
import ec.mdd.dashboard.dominio.Evento;
import ec.mdd.dashboard.dominio.PlazoDelTramo;
import ec.mdd.dashboard.dominio.Recorrido;
import ec.mdd.dashboard.dominio.TipoDeEvento;
import ec.mdd.dashboard.dominio.Tramo;
import ec.mdd.dashboard.puertos.salida.RecorridoDelFlujo;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * El recorrido del distributivo, por la ruta interna de Aprobación (D-132): {@code
 * /interno/validacionocs/periodos/{periodo}/recorrido}. Un 404 es un periodo sin distributivo.
 */
public final class RecorridoDesdeAprobacion implements RecorridoDelFlujo {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * Crea el adaptador.
     *
     * @param consultas el cliente entre procesos, con su plazo
     * @param distributivo la dirección del proceso {@code distributivo}
     */
    public RecorridoDesdeAprobacion(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<Recorrido> recorrido(String periodo) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment("interno", "validacionocs", "periodos", periodo, "recorrido")
                        .build()
                        .encode()
                        .toUri();
        return Lectura.de(
                "Aprobación",
                () ->
                        consultas
                                .obtener(ruta, Respuesta.class)
                                .map(RecorridoDesdeAprobacion::traducir));
    }

    // Leído con su esquema (principio XIV): un tipo o un estado desconocido, o un dato que falta,
    // no
    // es una respuesta de Aprobación.
    private static Recorrido traducir(Respuesta respuesta) {
        return new Recorrido(
                Objects.requireNonNull(respuesta.etapas(), "etapas").stream()
                        .map(RecorridoDesdeAprobacion::etapa)
                        .toList(),
                Objects.requireNonNull(respuesta.tramos(), "tramos").stream()
                        .map(RecorridoDesdeAprobacion::tramo)
                        .toList(),
                Objects.requireNonNull(respuesta.eventos(), "eventos").stream()
                        .map(RecorridoDesdeAprobacion::evento)
                        .toList());
    }

    private static EtapaDelRecorrido etapa(EtapaLeida etapa) {
        return new EtapaDelRecorrido(
                etapa.etapa(),
                etapa.nombre(),
                etapa.plazoDias() == null
                        ? OptionalInt.empty()
                        : OptionalInt.of(etapa.plazoDias()));
    }

    private static Tramo tramo(TramoLeido tramo) {
        return new Tramo(
                tramo.etapa(),
                tramo.nombreDeEtapa(),
                Objects.requireNonNull(tramo.version(), "version"),
                tramo.llegada(),
                Optional.ofNullable(tramo.salida()),
                Optional.ofNullable(tramo.plazo())
                        .map(
                                plazo ->
                                        new PlazoDelTramo(
                                                Objects.requireNonNull(plazo.dias(), "dias"),
                                                plazo.fechaLimite(),
                                                EstadoDelPlazo.valueOf(plazo.estado()),
                                                Objects.requireNonNull(
                                                        plazo.diasVencidos(), "diasVencidos"))));
    }

    // El nombre se completa después con Usuarios; mientras, la cuenta.
    private static Evento evento(EventoLeido evento) {
        return new Evento(
                TipoDeEvento.valueOf(evento.tipo()),
                evento.desde(),
                evento.hacia(),
                Optional.ofNullable(evento.carrera()),
                Objects.requireNonNull(evento.version(), "version"),
                evento.quien(),
                evento.quien(),
                Optional.ofNullable(evento.rol()),
                evento.momento(),
                Optional.ofNullable(evento.observacion()));
    }

    record Respuesta(
            String periodo,
            List<EtapaLeida> etapas,
            List<TramoLeido> tramos,
            List<EventoLeido> eventos) {}

    record EtapaLeida(String etapa, String nombre, Integer plazoDias) {}

    record TramoLeido(
            String etapa,
            String nombreDeEtapa,
            Integer version,
            Instant llegada,
            Instant salida,
            PlazoLeido plazo) {}

    record PlazoLeido(Integer dias, LocalDate fechaLimite, String estado, Integer diasVencidos) {}

    record EventoLeido(
            String tipo,
            String desde,
            String hacia,
            String carrera,
            Integer version,
            String quien,
            String rol,
            Instant momento,
            String observacion) {}
}
