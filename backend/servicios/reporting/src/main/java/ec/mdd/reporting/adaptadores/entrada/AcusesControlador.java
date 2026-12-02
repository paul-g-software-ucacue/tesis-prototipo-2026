package ec.mdd.reporting.adaptadores.entrada;

import ec.mdd.reporting.adaptadores.entrada.api.AcusesApi;
import ec.mdd.reporting.adaptadores.entrada.api.Publicacion;
import ec.mdd.reporting.adaptadores.entrada.api.SeguimientoDeAcuses;
import ec.mdd.reporting.puertos.entrada.ConsultarAcuses;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * El seguimiento de los acuses (F21-H02, RF-51, D-123), solo con ACUSES:LECTURA: el Vicerrector,
 * Talento Humano y el Administrador. Tiene su propia lista de periodos porque Talento Humano no
 * tiene REPORTES:LECTURA. Consultar no deja entrada en la bitácora.
 */
@RestController
class AcusesControlador implements AcusesApi {

    private static final String PERMISO = "hasAuthority('PERMISO_ACUSES:LECTURA')";

    private final ConsultarAcuses acuses;

    AcusesControlador(ConsultarAcuses acuses) {
        this.acuses = acuses;
    }

    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<List<Publicacion>> listarPublicacionesDeAcuses() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        acuses.publicaciones().stream()
                                .map(RespuestasDeReporting::publicacion)
                                .toList());
    }

    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<SeguimientoDeAcuses> consultarAcuses(String periodo) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(RespuestasDeReporting.seguimiento(acuses.seguimiento(periodo)));
    }
}
