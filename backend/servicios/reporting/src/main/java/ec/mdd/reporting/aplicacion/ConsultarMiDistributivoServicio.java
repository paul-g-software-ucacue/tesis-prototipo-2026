package ec.mdd.reporting.aplicacion;

import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.ReporteIndividual;
import ec.mdd.reporting.puertos.entrada.ConsultarMiDistributivo;
import ec.mdd.reporting.puertos.entrada.ConsultarReportes;
import ec.mdd.reporting.puertos.entrada.DescargarReporte;
import ec.mdd.reporting.puertos.entrada.DescargarReporte.ArchivoDelReporte;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import java.util.List;

/**
 * «Mi distributivo» (F21-H01, D-122): resuelve la identificación de la cuenta y delega en los casos
 * de uso del reporte individual (F20-H01, D-115). Así el contenido, los errores y la entrada de la
 * bitácora de cada descarga son exactamente los del reporte individual: no hay un segundo cálculo.
 */
public final class ConsultarMiDistributivoServicio implements ConsultarMiDistributivo {

    private final ConsultarReportes reportes;
    private final DescargarReporte descargas;
    private final IdentificacionDeCuentas cuentas;

    /**
     * @param reportes el reporte individual y las publicaciones
     * @param descargas las descargas del reporte individual, con su bitácora
     * @param cuentas la identificación de la cuenta, de Usuarios
     */
    public ConsultarMiDistributivoServicio(
            ConsultarReportes reportes,
            DescargarReporte descargas,
            IdentificacionDeCuentas cuentas) {
        this.reportes = reportes;
        this.descargas = descargas;
        this.cuentas = cuentas;
    }

    @Override
    public List<Publicacion> publicaciones() {
        return reportes.publicaciones();
    }

    @Override
    public ReporteIndividual miDistributivo(String periodo, String usuario) {
        return reportes.reporte(periodo, identificacion(usuario), usuario);
    }

    @Override
    public ArchivoDelReporte descargar(String periodo, Formato formato, String usuario) {
        return descargas.descargar(periodo, identificacion(usuario), formato, usuario);
    }

    private String identificacion(String usuario) {
        return cuentas.de(usuario).orElseThrow(() -> new CuentaSinDocente(usuario));
    }
}
