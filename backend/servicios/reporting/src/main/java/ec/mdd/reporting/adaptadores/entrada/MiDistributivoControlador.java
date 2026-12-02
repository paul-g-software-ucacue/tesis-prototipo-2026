package ec.mdd.reporting.adaptadores.entrada;

import ec.mdd.reporting.adaptadores.entrada.api.Acuse;
import ec.mdd.reporting.adaptadores.entrada.api.EstadoDelAcuse;
import ec.mdd.reporting.adaptadores.entrada.api.MiDistributivoApi;
import ec.mdd.reporting.adaptadores.entrada.api.Publicacion;
import ec.mdd.reporting.adaptadores.entrada.api.ReporteIndividual;
import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.puertos.entrada.ConsultarAcuses;
import ec.mdd.reporting.puertos.entrada.ConsultarMiDistributivo;
import ec.mdd.reporting.puertos.entrada.RegistrarAcuse;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * «Mi distributivo» (F21-H01, RF-51, D-122): el reporte individual del docente de la sesión, solo
 * con MI_DISTRIBUTIVO:LECTURA. Ninguna operación recibe una identificación: el docente es siempre
 * el del token, y su identificación la resuelve el caso de uso con Usuarios. Las respuestas son las
 * del reporte individual (RespuestasDeReporting y las descargas de DescargasControlador).
 *
 * <p>Desde F21-H02 (D-123), también el acuse de recibo: su estado, con la lectura, y su registro,
 * con MI_DISTRIBUTIVO:ESCRITURA.
 */
@RestController
class MiDistributivoControlador implements MiDistributivoApi {

    private static final String PERMISO = "hasAuthority('PERMISO_MI_DISTRIBUTIVO:LECTURA')";

    private static final String ACUSAR = "hasAuthority('PERMISO_MI_DISTRIBUTIVO:ESCRITURA')";

    private final ConsultarMiDistributivo mio;
    private final ConsultarAcuses acuses;
    private final RegistrarAcuse registrar;

    MiDistributivoControlador(
            ConsultarMiDistributivo mio, ConsultarAcuses acuses, RegistrarAcuse registrar) {
        this.mio = mio;
        this.acuses = acuses;
        this.registrar = registrar;
    }

    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<List<Publicacion>> listarMisPublicaciones() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        mio.publicaciones().stream()
                                .map(RespuestasDeReporting::publicacion)
                                .toList());
    }

    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<ReporteIndividual> consultarMiDistributivo(String periodo) {
        return ResponseEntity.ok(
                RespuestasDeReporting.reporte(
                        mio.miDistributivo(periodo, ReportesControlador.quien())));
    }

    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<Resource> descargarMiDistributivoPdf(String periodo) {
        return DescargasControlador.respuesta(
                mio.descargar(periodo, Formato.PDF, ReportesControlador.quien()));
    }

    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<Resource> descargarMiDistributivoCsv(String periodo) {
        return DescargasControlador.respuesta(
                mio.descargar(periodo, Formato.CSV, ReportesControlador.quien()));
    }

    /** El estado del acuse del docente de la sesión (F21-H02, D-123); consultar no registra. */
    @Override
    @PreAuthorize(PERMISO)
    public ResponseEntity<EstadoDelAcuse> consultarMiAcuse(String periodo) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(
                        RespuestasDeReporting.estado(
                                acuses.mio(periodo, ReportesControlador.quien())));
    }

    /**
     * El acuse de recibo (F21-H02, D-123), con «Mi distributivo: escritura». El pedido no tiene
     * cuerpo: el docente y la versión salen de la cuenta y de la publicación vigente, así que nada
     * que venga en el pedido los cambia.
     */
    @Override
    @PreAuthorize(ACUSAR)
    public ResponseEntity<Acuse> registrarMiAcuse(String periodo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        RespuestasDeReporting.acuse(
                                registrar.registrar(periodo, ReportesControlador.quien())));
    }
}
