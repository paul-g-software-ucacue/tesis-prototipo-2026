package ec.mdd.reporting.puertos.entrada;

import ec.mdd.reporting.dominio.EstadoDelAcuse;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.SeguimientoDeAcuses;
import java.util.List;

/**
 * El estado del acuse del docente de la sesión y el seguimiento de los acuses (F21-H02, D-123).
 * Consultar no deja entrada en la bitácora (FR-017).
 */
public interface ConsultarAcuses {

    /**
     * @param periodo el código del periodo
     * @param usuario el usuario de la sesión
     * @return su acuse de la versión vigente o el último de una anterior
     * @throws ec.mdd.reporting.dominio.CuentaSinDocente si la cuenta no tiene identificación
     * @throws ec.mdd.reporting.dominio.SinPublicacion si el periodo no tiene versión publicada
     * @throws ec.mdd.reporting.dominio.DocenteSinDistributivo si no tiene carga en la vigente
     */
    EstadoDelAcuse mio(String periodo, String usuario);

    /** Los periodos con distributivo publicado, del más reciente al más antiguo. */
    List<Publicacion> publicaciones();

    /**
     * @param periodo el código del periodo
     * @return cada docente con carga en la versión vigente y su acuse, con el resumen
     * @throws ec.mdd.reporting.dominio.SinPublicacion si el periodo no tiene versión publicada
     * @throws ec.mdd.reporting.dominio.ContenidoInconsistente si Generación no tiene esa versión
     */
    SeguimientoDeAcuses seguimiento(String periodo);
}
