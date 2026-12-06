package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.CargaDeDocente;
import ec.mdd.dashboard.dominio.CargaDocente;
import ec.mdd.dashboard.dominio.HorasEnCarrera;
import ec.mdd.dashboard.puertos.salida.CargaDocenteDeGeneracion;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * La carga docente por la ruta interna de Generación, en el proceso distributivo (ADR-023, D-134):
 * {@code /interno/generacion/periodos/{periodo}/carga-docente}. El 404 y el 409 son una falla.
 */
public final class CargaDocenteDesdeGeneracion implements CargaDocenteDeGeneracion {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * @param consultas el cliente con token de proceso
     * @param distributivo la dirección del proceso distributivo
     */
    public CargaDocenteDesdeGeneracion(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<CargaDocente> carga(String periodo) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment("interno", "generacion", "periodos", periodo, "carga-docente")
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

    // Leída con su esquema (principio XIV): con creado, la versión y los docentes son
    // obligatorios; el contrato va entero o no va.
    private static Optional<CargaDocente> traducir(Respuesta respuesta) {
        if (!Objects.requireNonNull(respuesta.creado(), "creado")) {
            return Optional.empty();
        }
        return Optional.of(
                new CargaDocente(
                        Objects.requireNonNull(respuesta.version(), "version"),
                        Objects.requireNonNull(respuesta.docentes(), "docentes").stream()
                                .map(CargaDocenteDesdeGeneracion::docente)
                                .toList()));
    }

    private static CargaDeDocente docente(Docente uno) {
        Optional<CargaDeDocente.Contrato> contrato =
                uno.dedicacion() == null
                        ? Optional.empty()
                        : Optional.of(
                                new CargaDeDocente.Contrato(
                                        uno.dedicacion(),
                                        Objects.requireNonNull(
                                                uno.horasContratadas(), "horasContratadas"),
                                        uno.limite(),
                                        uno.faltan(),
                                        uno.sobran(),
                                        uno.carreraBase()));
        return new CargaDeDocente(
                uno.nombre(),
                contrato,
                Objects.requireNonNull(uno.clase(), "clase").stream()
                        .map(una -> new HorasEnCarrera(una.carrera(), una.horas()))
                        .toList(),
                Objects.requireNonNull(uno.asignadas(), "asignadas"),
                Objects.requireNonNull(uno.noLectivas(), "noLectivas"));
    }

    /** La carga, como la responde Generación. */
    record Respuesta(String periodo, Boolean creado, Integer version, List<Docente> docentes) {}

    /** Un docente; sin dedicación, ya no está activo. */
    record Docente(
            String nombre,
            String dedicacion,
            Integer horasContratadas,
            BigDecimal limite,
            BigDecimal asignadas,
            BigDecimal faltan,
            BigDecimal sobran,
            String carreraBase,
            List<Clase> clase,
            BigDecimal noLectivas) {}

    /** Las horas de clase en una carrera. */
    record Clase(String carrera, BigDecimal horas) {}
}
