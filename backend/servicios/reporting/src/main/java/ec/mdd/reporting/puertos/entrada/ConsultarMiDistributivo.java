package ec.mdd.reporting.puertos.entrada;

import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.ReporteIndividual;
import ec.mdd.reporting.puertos.entrada.DescargarReporte.ArchivoDelReporte;
import java.util.List;

/**
 * «Mi distributivo»: el reporte individual del docente de la sesión en la versión publicada vigente
 * (F21-H01, RF-51, D-122). El docente sale siempre de la cuenta, nunca del pedido, así que nadie
 * puede pedir el de otro. Ver no deja entrada en la bitácora; cada descarga sí, como en F20-H01.
 */
public interface ConsultarMiDistributivo {

    /**
     * @return los periodos con versión publicada vigente, de la más reciente a la más antigua
     */
    List<Publicacion> publicaciones();

    /**
     * @param periodo el código del periodo
     * @param usuario el usuario de la sesión
     * @return su reporte individual
     * @throws ec.mdd.reporting.dominio.CuentaSinDocente si la cuenta no está asociada a un docente
     * @throws ec.mdd.reporting.dominio.SinPublicacion si el periodo no tiene versión publicada
     * @throws ec.mdd.reporting.dominio.DocenteSinDistributivo si el docente no tiene carga en ella
     * @throws ec.mdd.reporting.dominio.ContenidoInconsistente si el contenido no es el publicado
     */
    ReporteIndividual miDistributivo(String periodo, String usuario);

    /**
     * @param periodo el código del periodo
     * @param formato PDF o CSV
     * @param usuario el usuario de la sesión
     * @return su reporte individual en ese formato, ya registrado en la bitácora
     * @throws ec.mdd.reporting.dominio.CuentaSinDocente si la cuenta no está asociada a un docente
     * @throws ec.mdd.reporting.dominio.SinPublicacion si el periodo no tiene versión publicada
     * @throws ec.mdd.reporting.dominio.DocenteSinDistributivo si el docente no tiene carga en ella
     * @throws ec.mdd.reporting.dominio.ContenidoInconsistente si el contenido no es el publicado
     */
    ArchivoDelReporte descargar(String periodo, Formato formato, String usuario);
}
