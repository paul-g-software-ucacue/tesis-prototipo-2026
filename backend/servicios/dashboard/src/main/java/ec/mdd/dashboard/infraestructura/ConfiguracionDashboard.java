package ec.mdd.dashboard.infraestructura;

import ec.mdd.dashboard.adaptadores.salida.CargaDocenteDesdeGeneracion;
import ec.mdd.dashboard.adaptadores.salida.DocumentoDesdeFirma;
import ec.mdd.dashboard.adaptadores.salida.FirmasDesdeFirma;
import ec.mdd.dashboard.adaptadores.salida.FlujoDesdeAprobacion;
import ec.mdd.dashboard.adaptadores.salida.InconsistenciasDesdeGeneracion;
import ec.mdd.dashboard.adaptadores.salida.InconsistenciasPorCarreraDesdeGeneracion;
import ec.mdd.dashboard.adaptadores.salida.NombresDesdeAcademico;
import ec.mdd.dashboard.adaptadores.salida.NombresDesdeUsuarios;
import ec.mdd.dashboard.adaptadores.salida.RecorridoDesdeAprobacion;
import ec.mdd.dashboard.aplicacion.ConsultarAvanceDelPeriodoServicio;
import ec.mdd.dashboard.aplicacion.ConsultarCargaDocenteServicio;
import ec.mdd.dashboard.aplicacion.ConsultarEstadoDelPeriodoServicio;
import ec.mdd.dashboard.aplicacion.ConsultarRecorridoDelPeriodoServicio;
import ec.mdd.dashboard.puertos.entrada.ConsultarAvanceDelPeriodo;
import ec.mdd.dashboard.puertos.entrada.ConsultarCargaDocente;
import ec.mdd.dashboard.puertos.entrada.ConsultarEstadoDelPeriodo;
import ec.mdd.dashboard.puertos.entrada.ConsultarRecorridoDelPeriodo;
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

    /**
     * El recorrido del periodo para el tablero (D-132), con las rutas internas de Aprobación y
     * Firma (proceso {@code distributivo}), Usuarios ({@code identidad}) y Académico ({@code
     * datos}).
     */
    @Bean
    public ConsultarRecorridoDelPeriodo consultarRecorridoDelPeriodo(
            ConsultasEntreProcesos consultas,
            @Value("${mdd.procesos.distributivo}") URI distributivo,
            @Value("${mdd.procesos.identidad}") URI identidad,
            @Value("${mdd.procesos.datos}") URI datos) {
        return new ConsultarRecorridoDelPeriodoServicio(
                new RecorridoDesdeAprobacion(consultas, distributivo),
                new NombresDesdeAcademico(consultas, datos),
                new FirmasDesdeFirma(consultas, distributivo),
                new NombresDesdeUsuarios(consultas, identidad),
                Clock.systemUTC());
    }

    /**
     * El avance por carrera para el tablero (D-133), con las rutas internas de Aprobación y de
     * Generación (proceso {@code distributivo}).
     */
    @Bean
    public ConsultarAvanceDelPeriodo consultarAvanceDelPeriodo(
            ConsultasEntreProcesos consultas,
            @Value("${mdd.procesos.distributivo}") URI distributivo) {
        return new ConsultarAvanceDelPeriodoServicio(
                new FlujoDesdeAprobacion(consultas, distributivo),
                new InconsistenciasPorCarreraDesdeGeneracion(consultas, distributivo),
                Clock.systemUTC());
    }

    /**
     * La carga docente del tablero (D-134), con su fuente: Generación (proceso {@code
     * distributivo}).
     */
    @Bean
    public ConsultarCargaDocente consultarCargaDocente(
            ConsultasEntreProcesos consultas,
            @Value("${mdd.procesos.distributivo}") URI distributivo) {
        return new ConsultarCargaDocenteServicio(
                new CargaDocenteDesdeGeneracion(consultas, distributivo), Clock.systemUTC());
    }
}
