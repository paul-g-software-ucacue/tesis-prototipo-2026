package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelParcial;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.ParcialDeCarrera;
import ec.mdd.dashboard.dominio.Plazo;
import ec.mdd.dashboard.dominio.Publicacion;
import ec.mdd.dashboard.dominio.RechazoEnFirma;
import ec.mdd.dashboard.dominio.Reforma;
import ec.mdd.dashboard.puertos.salida.FlujoDelPeriodo;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * El flujo del distributivo por la ruta interna de Aprobación, en el proceso distributivo (ADR-023,
 * F02-H03, D-130): {@code /interno/validacionocs/periodos/{periodo}/flujo}. Un 404 es un periodo
 * sin distributivo. Cada carrera queda con su código como nombre; el caso de uso pone los nombres.
 */
public final class FlujoDesdeAprobacion implements FlujoDelPeriodo {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * @param consultas el cliente con token de proceso
     * @param distributivo la dirección del proceso distributivo
     */
    public FlujoDesdeAprobacion(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<DistributivoDelPeriodo> flujo(String periodo) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment("interno", "validacionocs", "periodos", periodo, "flujo")
                        .build()
                        .encode()
                        .toUri();
        return Lectura.de(
                "Aprobación",
                () -> consultas.obtener(ruta, Flujo.class).map(FlujoDesdeAprobacion::traducir));
    }

    // Leído con su esquema (principio XIV): un campo obligatorio ausente o un estado desconocido
    // no es una respuesta de Aprobación.
    private static DistributivoDelPeriodo traducir(Flujo flujo) {
        return new DistributivoDelPeriodo(
                Objects.requireNonNull(flujo.etapa(), "etapa"),
                Objects.requireNonNull(flujo.nombreDeEtapa(), "nombreDeEtapa"),
                Objects.requireNonNull(flujo.version(), "version"),
                Optional.ofNullable(flujo.plazo())
                        .map(
                                uno ->
                                        new Plazo(
                                                uno.fechaLimite(),
                                                EstadoDelPlazo.valueOf(uno.estado()))),
                Objects.requireNonNull(flujo.parciales(), "parciales").stream()
                        .map(
                                parcial ->
                                        new ParcialDeCarrera(
                                                parcial.carrera(),
                                                parcial.carrera(),
                                                EstadoDelParcial.valueOf(parcial.estado())))
                        .toList(),
                Optional.ofNullable(flujo.rechazoEnFirma())
                        .map(
                                uno ->
                                        new RechazoEnFirma(
                                                Objects.requireNonNull(uno.orden(), "orden"),
                                                uno.rol(),
                                                uno.por(),
                                                uno.en(),
                                                Objects.requireNonNull(
                                                        uno.versionAnulada(), "versionAnulada"),
                                                Optional.ofNullable(uno.versionNueva()))),
                Optional.ofNullable(flujo.publicacion())
                        .map(
                                una ->
                                        new Publicacion(
                                                Objects.requireNonNull(una.version(), "version"),
                                                una.en())),
                Optional.ofNullable(flujo.reforma())
                        .map(
                                una ->
                                        new Reforma(
                                                Objects.requireNonNull(
                                                        una.versionPublicada(), "versionPublicada"),
                                                Objects.requireNonNull(una.version(), "version"),
                                                una.iniciadaEn())));
    }

    /** El flujo, como lo responde Aprobación. */
    record Flujo(
            String periodo,
            String etapa,
            String nombreDeEtapa,
            Integer version,
            PlazoLeido plazo,
            List<ParcialLeido> parciales,
            RechazoLeido rechazoEnFirma,
            PublicacionLeida publicacion,
            ReformaLeida reforma) {}

    /** El plazo de la etapa (D-114). */
    record PlazoLeido(
            String etapa,
            Instant llegada,
            Integer dias,
            LocalDate fechaLimite,
            Integer diasRestantes,
            String estado) {}

    /** El parcial de una carrera. */
    record ParcialLeido(String carrera, String estado) {}

    /** El rechazo en firma, sin la observación. */
    record RechazoLeido(
            Integer orden,
            String rol,
            String por,
            Instant en,
            Integer versionAnulada,
            Integer versionNueva) {}

    /** La publicación. */
    record PublicacionLeida(Integer version, Instant en) {}

    /** La reforma en curso, sin el motivo. */
    record ReformaLeida(Integer versionPublicada, Integer version, Instant iniciadaEn) {}
}
