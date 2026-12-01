package ec.mdd.reporting.adaptadores.entrada;

import ec.mdd.reporting.adaptadores.entrada.api.MiDistributivoApi;
import ec.mdd.reporting.adaptadores.entrada.api.Publicacion;
import ec.mdd.reporting.adaptadores.entrada.api.ReporteIndividual;
import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.puertos.entrada.ConsultarMiDistributivo;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * «Mi distributivo» (F21-H01, RF-51, D-122): el reporte individual del docente de la sesión, solo
 * con MI_DISTRIBUTIVO:LECTURA. Ninguna operación recibe una identificación: el docente es siempre
 * el del token, y su identificación la resuelve el caso de uso con Usuarios. Las respuestas son las
 * del reporte individual (RespuestasDeReporting y las descargas de DescargasControlador).
 */
@RestController
class MiDistributivoControlador implements MiDistributivoApi {

    private static final String PERMISO = "hasAuthority('PERMISO_MI_DISTRIBUTIVO:LECTURA')";

    private final ConsultarMiDistributivo mio;

    MiDistributivoControlador(ConsultarMiDistributivo mio) {
        this.mio = mio;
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
}
