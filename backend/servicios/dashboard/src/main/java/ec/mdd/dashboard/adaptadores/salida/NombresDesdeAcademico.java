package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.CarreraDelRecorrido;
import ec.mdd.dashboard.puertos.salida.CarrerasConSede;
import ec.mdd.dashboard.puertos.salida.NombresDeCarreras;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * El nombre de cada carrera por la ruta interna de Académico, en el proceso datos (ADR-023,
 * F02-H03, D-130): {@code /interno/academico/carreras}.
 */
public final class NombresDesdeAcademico implements NombresDeCarreras, CarrerasConSede {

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
        return Lectura.de(
                "Académico",
                () ->
                        Arrays.stream(leer())
                                .collect(
                                        Collectors.toUnmodifiableMap(
                                                una -> Objects.requireNonNull(una.codigo()),
                                                una -> Objects.requireNonNull(una.nombre()),
                                                (una, otra) -> una)));
    }

    // D-132: con la sede, para filtrar el tablero por unidad.
    @Override
    public List<CarreraDelRecorrido> carreras() {
        return Lectura.de(
                "Académico",
                () ->
                        Arrays.stream(leer())
                                .map(
                                        una ->
                                                new CarreraDelRecorrido(
                                                        Objects.requireNonNull(una.codigo()),
                                                        Objects.requireNonNull(una.nombre()),
                                                        Optional.ofNullable(una.sede()),
                                                        Optional.ofNullable(una.nombreDeSede())))
                                .toList());
    }

    private NombreDeCarrera[] leer() {
        URI ruta =
                UriComponentsBuilder.fromUri(datos)
                        .pathSegment("interno", "academico", "carreras")
                        .build()
                        .toUri();
        return consultas
                .obtener(ruta, NombreDeCarrera[].class)
                .orElseThrow(() -> new IllegalStateException("Académico no publica las carreras"));
    }

    /** Una carrera, como la responde Académico. */
    record NombreDeCarrera(String codigo, String nombre, String sede, String nombreDeSede) {}
}
