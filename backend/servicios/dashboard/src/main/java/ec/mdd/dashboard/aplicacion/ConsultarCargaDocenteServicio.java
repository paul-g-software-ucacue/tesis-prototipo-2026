package ec.mdd.dashboard.aplicacion;

import ec.mdd.dashboard.dominio.CargaDocente;
import ec.mdd.dashboard.dominio.CargaDocenteDelTablero;
import ec.mdd.dashboard.dominio.SeccionDeLaCarga;
import ec.mdd.dashboard.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.dashboard.puertos.salida.CargaDocenteDeGeneracion;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Arma la carga docente en el momento (historia 3 de D-131, D-134), sin guardar nada ni dejar
 * entrada en la bitácora. Una sola fuente, Generación: si no responde, la carga queda sin cargar,
 * sin ceros que no son.
 */
public final class ConsultarCargaDocenteServicio implements ConsultarCargaDocente {

    private static final Logger LOG = LoggerFactory.getLogger(ConsultarCargaDocenteServicio.class);

    private final CargaDocenteDeGeneracion generacion;
    private final Clock reloj;

    /**
     * @param generacion la carga, de Generación
     * @param reloj el reloj de {@code consultadoEn}
     */
    public ConsultarCargaDocenteServicio(CargaDocenteDeGeneracion generacion, Clock reloj) {
        this.generacion = generacion;
        this.reloj = reloj;
    }

    @Override
    public CargaDocenteDelTablero carga(String periodo) {
        Instant consultadoEn = reloj.instant();
        Optional<CargaDocente> carga;
        try {
            carga = generacion.carga(periodo);
        } catch (FuenteNoDisponible noDisponible) {
            LOG.warn("Carga docente: sin cargar: {}", noDisponible.getMessage());
            return new CargaDocenteDelTablero(
                    periodo, consultadoEn, true, Optional.empty(), Set.of(SeccionDeLaCarga.CARGA));
        }
        return carga.map(
                        una ->
                                new CargaDocenteDelTablero(
                                        periodo, consultadoEn, true, Optional.of(una), Set.of()))
                .orElseGet(() -> CargaDocenteDelTablero.sinDistributivo(periodo, consultadoEn));
    }
}
