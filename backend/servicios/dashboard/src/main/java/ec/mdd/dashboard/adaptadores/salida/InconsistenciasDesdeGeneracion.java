package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import ec.mdd.dashboard.puertos.salida.InconsistenciasDelPeriodo;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * La cuenta de inconsistencias abiertas por la ruta interna de Generación, en el proceso
 * distributivo (ADR-023, F02-H03, D-130): {@code
 * /interno/generacion/periodos/{periodo}/inconsistencias/abiertas}. El 404 y el 409 no deberían
 * ocurrir con un distributivo creado: son una falla (contracts/internas.md).
 */
public final class InconsistenciasDesdeGeneracion implements InconsistenciasDelPeriodo {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * @param consultas el cliente con token de proceso
     * @param distributivo la dirección del proceso distributivo
     */
    public InconsistenciasDesdeGeneracion(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<InconsistenciasAbiertas> abiertas(String periodo) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment(
                                "interno",
                                "generacion",
                                "periodos",
                                periodo,
                                "inconsistencias",
                                "abiertas")
                        .build()
                        .encode()
                        .toUri();
        return Lectura.de(
                "Generación",
                () ->
                        traducir(
                                consultas
                                        .obtener(ruta, Abiertas.class)
                                        .orElseThrow(
                                                () ->
                                                        new IllegalStateException(
                                                                "Generación no encontró el"
                                                                        + " periodo"))));
    }

    // Leído con su esquema (principio XIV): con creado, la versión y las cuentas son obligatorias.
    private static Optional<InconsistenciasAbiertas> traducir(Abiertas abiertas) {
        if (!Objects.requireNonNull(abiertas.creado(), "creado")) {
            return Optional.empty();
        }
        Totales totales = Objects.requireNonNull(abiertas.abiertas(), "abiertas");
        return Optional.of(
                new InconsistenciasAbiertas(
                        Objects.requireNonNull(abiertas.version(), "version"),
                        Objects.requireNonNull(totales.duras(), "duras"),
                        Objects.requireNonNull(totales.blandas(), "blandas")));
    }

    /** La cuenta, como la responde Generación. */
    record Abiertas(String periodo, Boolean creado, Integer version, Totales abiertas) {}

    /** Las duras y las blandas sin justificar. */
    record Totales(Integer duras, Integer blandas) {}
}
