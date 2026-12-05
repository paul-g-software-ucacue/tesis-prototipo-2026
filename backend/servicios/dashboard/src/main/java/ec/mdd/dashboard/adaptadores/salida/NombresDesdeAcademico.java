package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.puertos.salida.NombresDeCarreras;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * El nombre de cada carrera por la ruta interna de Académico, en el proceso datos (ADR-023,
 * F02-H03, D-130): {@code /interno/academico/carreras}.
 */
public final class NombresDesdeAcademico implements NombresDeCarreras {

    private final ConsultasEntreProcesos consultas;
    private final URI datos;

    /**
     * @param consultas el cliente con token de proceso
     * @param datos la dirección del proceso datos
     */
    public NombresDesdeAcademico(ConsultasEntreProcesos consultas, URI datos) {
        this.consultas = consultas;
        this.datos = datos;
    }

    @Override
    public Map<String, String> nombres() {
        URI ruta =
                UriComponentsBuilder.fromUri(datos)
                        .pathSegment("interno", "academico", "carreras")
                        .build()
                        .toUri();
        return Lectura.de(
                "Académico",
                () ->
                        Arrays.stream(
                                        consultas
                                                .obtener(ruta, NombreDeCarrera[].class)
                                                .orElseThrow(
                                                        () ->
                                                                new IllegalStateException(
                                                                        "Académico no publica las"
                                                                                + " carreras")))
                                .collect(
                                        Collectors.toUnmodifiableMap(
                                                una -> Objects.requireNonNull(una.codigo()),
                                                una -> Objects.requireNonNull(una.nombre()),
                                                (una, otra) -> una)));
    }

    /** Una carrera, como la responde Académico. */
    record NombreDeCarrera(String codigo, String nombre) {}
}
