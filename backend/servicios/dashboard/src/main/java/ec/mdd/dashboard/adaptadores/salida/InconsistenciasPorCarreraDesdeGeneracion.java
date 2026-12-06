package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.InconsistenciasPorCarrera;
import ec.mdd.dashboard.puertos.salida.InconsistenciasDeCadaCarrera;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Las inconsistencias por carrera por la ruta interna de Generación, en el proceso distributivo
 * (ADR-023, D-133): {@code /interno/generacion/periodos/{periodo}/inconsistencias/por-carrera}. El
 * 404 y el 409 no deberían ocurrir con un distributivo creado: son una falla.
 */
public final class InconsistenciasPorCarreraDesdeGeneracion
        implements InconsistenciasDeCadaCarrera {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * @param consultas el cliente con token de proceso
     * @param distributivo la dirección del proceso distributivo
     */
    public InconsistenciasPorCarreraDesdeGeneracion(
            ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<InconsistenciasPorCarrera> porCarrera(String periodo) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment(
                                "interno",
                                "generacion",
                                "periodos",
                                periodo,
                                "inconsistencias",
                                "por-carrera")
                        .build()
                        .encode()
                        .toUri();
        return Lectura.de(
                "Generación",
                () ->
                        traducir(
                                consultas
                                        .obtener(ruta, Respuesta.class)
                                        .orElseThrow(
                                                () ->
                                                        new IllegalStateException(
                                                                "Generación no encontró el"
                                                                        + " periodo"))));
    }

    // Leído con su esquema (principio XIV): con creado, la versión y las carreras son obligatorias.
    private static Optional<InconsistenciasPorCarrera> traducir(Respuesta respuesta) {
        if (!Objects.requireNonNull(respuesta.creado(), "creado")) {
            return Optional.empty();
        }
        return Optional.of(
                new InconsistenciasPorCarrera(
                        Objects.requireNonNull(respuesta.version(), "version"),
                        Objects.requireNonNull(respuesta.carreras(), "carreras").stream()
                                .map(
                                        una ->
                                                new InconsistenciasPorCarrera.DeCarrera(
                                                        Optional.ofNullable(una.carrera()),
                                                        Objects.requireNonNull(
                                                                una.duras(), "duras"),
                                                        Objects.requireNonNull(
                                                                una.blandas(), "blandas"),
                                                        Objects.requireNonNull(
                                                                una.justificadas(),
                                                                "justificadas")))
                                .toList()));
    }

    /** Las cuentas, como las responde Generación. */
    record Respuesta(String periodo, Boolean creado, Integer version, List<DeCarrera> carreras) {}

    /** Las de una carrera; sin carrera, «Sin carrera». */
    record DeCarrera(String carrera, Integer duras, Integer blandas, Integer justificadas) {}
}
