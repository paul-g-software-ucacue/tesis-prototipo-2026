package ec.mdd.dashboard.infraestructura;

import ec.mdd.dashboard.adaptadores.salida.DocumentoDesdeFirma;
import ec.mdd.dashboard.adaptadores.salida.FlujoDesdeAprobacion;
import ec.mdd.dashboard.adaptadores.salida.InconsistenciasDesdeGeneracion;
import ec.mdd.dashboard.adaptadores.salida.NombresDesdeAcademico;
import ec.mdd.dashboard.aplicacion.ConsultarEstadoDelPeriodoServicio;
import ec.mdd.dashboard.puertos.entrada.ConsultarEstadoDelPeriodo;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Ensambla el estado del periodo en el proceso salida (F02-H03, D-130, ADR-006): el caso de uso con
 * los clientes de las rutas internas de Aprobación, Firma y Generación, en el proceso distributivo,
 * y de Académico, en el proceso datos (ADR-023).
 */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionDashboard {

    /** El estado del periodo, armado en el momento con los datos de sus dueños. */
    @Bean
    public ConsultarEstadoDelPeriodo consultarEstadoDelPeriodo(
            ConsultasEntreProcesos consultas,
            @Value("${mdd.procesos.distributivo}") URI distributivo,
            @Value("${mdd.procesos.datos}") URI datos) {
        return new ConsultarEstadoDelPeriodoServicio(
                new FlujoDesdeAprobacion(consultas, distributivo),
                new NombresDesdeAcademico(consultas, datos),
                new DocumentoDesdeFirma(consultas, distributivo),
                new InconsistenciasDesdeGeneracion(consultas, distributivo),
                Clock.systemUTC());
    }
}
