package ec.mdd.reporting.adaptadores.salida;

import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import java.net.URI;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * La identificación de una cuenta, por la ruta interna de Usuarios en el proceso identidad
 * (ADR-023, D-102): {@code /interno/usuarios/{usuario}/identificacion}, con token de proceso
 * (F21-H01, D-122). Un 404 (sin cuenta o sin identificación) es vacío, y una identificación en
 * blanco también; otro error se propaga, para no mostrar «cuenta sin docente» por un fallo de
 * Usuarios.
 *
 * <p>Es propio de Reporting aunque Firma tenga uno igual: un servicio no usa clases de otro
 * (principio V).
 */
public final class IdentificacionDesdeUsuarios implements IdentificacionDeCuentas {

    private final ConsultasEntreProcesos consultas;
    private final URI identidad;

    /**
     * @param consultas el cliente con token de proceso
     * @param identidad la dirección del proceso identidad
     */
    public IdentificacionDesdeUsuarios(ConsultasEntreProcesos consultas, URI identidad) {
        this.consultas = consultas;
        this.identidad = identidad;
    }

    @Override
    public Optional<String> de(String usuario) {
        URI ruta =
                UriComponentsBuilder.fromUri(identidad)
                        .pathSegment("interno", "usuarios", usuario, "identificacion")
                        .build()
                        .encode()
                        .toUri();
        return consultas
                .obtener(ruta, Identificacion.class)
                .map(Identificacion::identificacion)
                .filter(identificacion -> identificacion != null && !identificacion.isBlank());
    }

    /** La respuesta de Usuarios. */
    record Identificacion(String identificacion) {}
}
