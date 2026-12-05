package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.EstadoDelDocumento;
import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.FirmasDelPeriodo;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.puertos.salida.DocumentoDelPeriodo;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * El documento firmable y su cadena por la ruta interna de Firma, en el proceso distributivo
 * (ADR-023, F02-H03, D-130): {@code /interno/firma/periodos/{periodo}/documento}. La ruta no
 * responde 404: un periodo sin pedido es SIN_GENERAR sin versión.
 */
public final class DocumentoDesdeFirma implements DocumentoDelPeriodo {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * @param consultas el cliente con token de proceso
     * @param distributivo la dirección del proceso distributivo
     */
    public DocumentoDesdeFirma(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public FirmasDelPeriodo documento(String periodo) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment("interno", "firma", "periodos", periodo, "documento")
                        .build()
                        .encode()
                        .toUri();
        return Lectura.de(
                "Firma",
                () ->
                        traducir(
                                consultas
                                        .obtener(ruta, Documento.class)
                                        .orElseThrow(
                                                () ->
                                                        new IllegalStateException(
                                                                "Firma no publica el documento"))));
    }

    // Leído con su esquema (principio XIV): un estado desconocido o un paso sin orden ni estado no
    // es una respuesta de Firma.
    private static FirmasDelPeriodo traducir(Documento documento) {
        return new FirmasDelPeriodo(
                EstadoDelDocumento.valueOf(documento.estado()),
                Optional.ofNullable(documento.version()),
                Objects.requireNonNull(documento.anulado(), "anulado"),
                Objects.requireNonNull(documento.cadena(), "cadena").stream()
                        .map(
                                paso ->
                                        new PasoDeFirma(
                                                Objects.requireNonNull(paso.orden(), "orden"),
                                                paso.rotulo(),
                                                Optional.ofNullable(paso.firmante()),
                                                EstadoDelPaso.valueOf(paso.estado()),
                                                Optional.ofNullable(paso.firmadoEn())))
                        .toList());
    }

    /** El documento, como lo responde Firma. */
    record Documento(
            String periodo, Integer version, String estado, Boolean anulado, List<Paso> cadena) {}

    /** Un paso de la cadena. */
    record Paso(Integer orden, String rotulo, String firmante, String estado, Instant firmadoEn) {}
}
