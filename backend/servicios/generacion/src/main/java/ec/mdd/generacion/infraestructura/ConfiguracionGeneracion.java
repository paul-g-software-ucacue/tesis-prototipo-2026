package ec.mdd.generacion.infraestructura;

import ec.mdd.generacion.adaptadores.salida.AlmacenEnDisco;
import ec.mdd.generacion.adaptadores.salida.DatosDesdeProcesoDatos;
import ec.mdd.generacion.adaptadores.salida.RegistroDeCambiosJdbc;
import ec.mdd.generacion.adaptadores.salida.RepositorioConsolidacionJdbc;
import ec.mdd.generacion.adaptadores.salida.RepositorioContenidoCongeladoJdbc;
import ec.mdd.generacion.adaptadores.salida.RepositorioDistributivosJdbc;
import ec.mdd.generacion.adaptadores.salida.RepositorioJustificacionesJdbc;
import ec.mdd.generacion.adaptadores.salida.TransaccionSpring;
import ec.mdd.generacion.aplicacion.AjustarDistributivoServicio;
import ec.mdd.generacion.aplicacion.AsignarActividadServicio;
import ec.mdd.generacion.aplicacion.ConfirmarHorasDeUnidadServicio;
import ec.mdd.generacion.aplicacion.ConsolidarServicio;
import ec.mdd.generacion.aplicacion.ConsultarActividadesPosiblesServicio;
import ec.mdd.generacion.aplicacion.ConsultarActividadesServicio;
import ec.mdd.generacion.aplicacion.ConsultarAfinidadServicio;
import ec.mdd.generacion.aplicacion.ConsultarCargaHorariaServicio;
import ec.mdd.generacion.aplicacion.ConsultarConsolidadoServicio;
import ec.mdd.generacion.aplicacion.ConsultarContenidoCongeladoServicio;
import ec.mdd.generacion.aplicacion.ConsultarPanelServicio;
import ec.mdd.generacion.aplicacion.ConsultarParcialesServicio;
import ec.mdd.generacion.aplicacion.ConsultarPlanificacionDeUnidadServicio;
import ec.mdd.generacion.aplicacion.ConsultarSugerenciaServicio;
import ec.mdd.generacion.aplicacion.ContenidoCongeladoServicio;
import ec.mdd.generacion.aplicacion.ContenidoDeParcialServicio;
import ec.mdd.generacion.aplicacion.CrearDistributivoServicio;
import ec.mdd.generacion.aplicacion.EnRevisionServicio;
import ec.mdd.generacion.aplicacion.GuardarContenidoCongeladoServicio;
import ec.mdd.generacion.aplicacion.InformeSustentadoServicio;
import ec.mdd.generacion.aplicacion.JustificarInconsistenciaServicio;
import ec.mdd.generacion.aplicacion.ParcialesDelDistributivoServicio;
import ec.mdd.generacion.aplicacion.ProponerDocenteServicio;
import ec.mdd.generacion.puertos.entrada.AjustarDistributivo;
import ec.mdd.generacion.puertos.entrada.Consolidar;
import ec.mdd.generacion.puertos.entrada.ConsultarActividades;
import ec.mdd.generacion.puertos.entrada.ConsultarActividadesPosibles;
import ec.mdd.generacion.puertos.entrada.ConsultarAfinidad;
import ec.mdd.generacion.puertos.entrada.ConsultarConsolidado;
import ec.mdd.generacion.puertos.entrada.ConsultarContenidoCongelado;
import ec.mdd.generacion.puertos.entrada.ConsultarPanel;
import ec.mdd.generacion.puertos.entrada.ConsultarParciales;
import ec.mdd.generacion.puertos.entrada.ConsultarPlanificacionDeUnidad;
import ec.mdd.generacion.puertos.entrada.ConsultarSugerencia;
import ec.mdd.generacion.puertos.entrada.ContenidoCongelado;
import ec.mdd.generacion.puertos.entrada.ContenidoDeParcial;
import ec.mdd.generacion.puertos.entrada.EnRevision;
import ec.mdd.generacion.puertos.entrada.GestionarInforme;
import ec.mdd.generacion.puertos.entrada.ParcialesDelDistributivo;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.salida.AlmacenDeArchivos;
import ec.mdd.generacion.puertos.salida.DatosParaActividades;
import ec.mdd.generacion.puertos.salida.DatosParaAfinidad;
import ec.mdd.generacion.puertos.salida.DatosParaElDocumento;
import ec.mdd.generacion.puertos.salida.DatosParaElPanel;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioConsolidacion;
import ec.mdd.generacion.puertos.salida.RepositorioContenidoCongelado;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import ec.mdd.generacion.puertos.salida.RepositorioJustificaciones;
import ec.mdd.generacion.puertos.salida.Transaccion;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.nio.file.Path;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Ensambla Generación: la afinidad (F06-H01), la sugerencia (F06-H02), el distributivo y su
 * registro de cambios, que también publica cada cambio para la bitácora (F17-H01).
 */
@Configuration(proxyBeanMethods = false)
public class ConfiguracionGeneracion {

    /**
     * Los datos de la afinidad y la sugerencia, por las rutas internas del proceso {@code datos}
     * (ADR-023).
     */
    @Bean
    public DatosDesdeProcesoDatos datosDesdeProcesoDatos(
            ConsultasEntreProcesos consultas, @Value("${mdd.procesos.datos}") URI datos) {
        return new DatosDesdeProcesoDatos(consultas, datos);
    }

    /** La afinidad de un docente en la oferta de un periodo (RF-17). */
    @Bean
    public ConsultarAfinidad consultarAfinidad(DatosParaAfinidad datos) {
        return new ConsultarAfinidadServicio(datos);
    }

    /** Los distributivos, en su esquema (F06-H03). */
    @Bean
    public RepositorioDistributivos repositorioDistributivos(JdbcClient jdbc) {
        return new RepositorioDistributivosJdbc(jdbc);
    }

    /**
     * Los parciales para Aprobación, en el mismo proceso (F12-H02, MD-04). Sin registro (D-95). Las
     * condiciones para enviar a revisión salen del consolidado (F10-H03).
     */
    @Bean
    public ParcialesDelDistributivo parcialesDelDistributivo(
            RepositorioDistributivos distributivos,
            Transaccion transaccion,
            ConsultarConsolidado consultarConsolidado) {
        return new ParcialesDelDistributivoServicio(
                distributivos, transaccion, consultarConsolidado);
    }

    /** El contenido de la versión congelada para el documento firmable (F13-H02, D-101). */
    @Bean
    public ContenidoCongelado contenidoCongelado(
            RepositorioDistributivos distributivos,
            ConsultarConsolidado consultarConsolidado,
            DatosParaSugerencia datos,
            DatosParaElDocumento nombres,
            ParcialesDelDistributivo parciales) {
        return new ContenidoCongeladoServicio(
                distributivos, consultarConsolidado, datos, nombres, parciales);
    }

    /** El contenido del parcial de una carrera para su PDF (F09-H01, D-126). */
    @Bean
    public ContenidoDeParcial contenidoDeParcial(
            RepositorioDistributivos distributivos,
            DatosParaSugerencia datos,
            DatosParaElDocumento nombres) {
        return new ContenidoDeParcialServicio(distributivos, datos, nombres);
    }

    /** El contenido congelado de cada versión, en su esquema (F20-H01, D-115). */
    @Bean
    public RepositorioContenidoCongelado repositorioContenidoCongelado(JdbcClient jdbc) {
        return new RepositorioContenidoCongeladoJdbc(jdbc);
    }

    /** Guarda el contenido congelado, por orden de Aprobación al congelar (F20-H01, D-115). */
    @Bean
    public GuardarContenidoCongeladoServicio guardarContenidoCongelado(
            RepositorioDistributivos distributivos,
            RepositorioContenidoCongelado repositorio,
            DatosParaSugerencia datos,
            DatosParaElDocumento nombres,
            ConsultarPanel panel,
            Transaccion transaccion) {
        return new GuardarContenidoCongeladoServicio(
                distributivos, repositorio, datos, nombres, panel, transaccion, Clock.systemUTC());
    }

    /** El contenido congelado para Reporting, por la ruta interna (F20-H01, D-115). */
    @Bean
    public ConsultarContenidoCongelado consultarContenidoCongelado(
            GuardarContenidoCongeladoServicio guardado, RepositorioContenidoCongelado repositorio) {
        return new ConsultarContenidoCongeladoServicio(guardado, repositorio);
    }

    /** La bitácora de los cambios del distributivo (F06-H03). */
    @Bean
    public RegistroDeCambios registroDeCambiosGeneracion(
            JdbcClient jdbc, ApplicationEventPublisher eventos) {
        return new RegistroDeCambiosJdbc(jdbc, eventos, Clock.systemUTC());
    }

    /** Las transacciones del distributivo (F06-H03). */
    @Bean
    public Transaccion transaccionGeneracion(TransactionOperations transactionTemplate) {
        return new TransaccionSpring(transactionTemplate);
    }

    /** Los docentes sugeridos para una asignatura-paralelo (RF-25). */
    @Bean
    public ConsultarSugerencia consultarSugerencia(
            DatosParaSugerencia datos,
            DatosParaAfinidad afinidad,
            DatosParaActividades actividades,
            RepositorioDistributivos distributivos) {
        return new ConsultarSugerenciaServicio(datos, afinidad, actividades, distributivos);
    }

    /** Crear el distributivo y consultarlo (RF-56). */
    @Bean
    public CrearDistributivoServicio crearDistributivo(
            DatosParaSugerencia datos,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            Transaccion transaccion) {
        return new CrearDistributivoServicio(
                datos, distributivos, registro, transaccion, Clock.systemUTC());
    }

    /** Proponer y quitar docentes (RF-24). */
    @Bean
    public ProponerDocenteServicio proponerDocente(
            DatosParaSugerencia datos,
            DatosParaAfinidad afinidad,
            DatosParaActividades actividades,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            Transaccion transaccion) {
        return new ProponerDocenteServicio(
                datos,
                afinidad,
                actividades,
                distributivos,
                registro,
                transaccion,
                Clock.systemUTC());
    }

    /** Asignar y quitar actividades no lectivas (RF-26). */
    @Bean
    public AsignarActividadServicio asignarActividad(
            DatosParaSugerencia datos,
            DatosParaActividades actividades,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            Transaccion transaccion) {
        return new AsignarActividadServicio(
                datos, actividades, distributivos, registro, transaccion, Clock.systemUTC());
    }

    /** Confirmar y quitar las horas de los proyectos de una unidad (F08-H02, D-125). */
    @Bean
    public ConfirmarHorasDeUnidadServicio confirmarHorasDeUnidad(
            DatosParaSugerencia datos,
            DatosParaActividades actividades,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            Transaccion transaccion,
            EtapaDelConsolidado etapas) {
        return new ConfirmarHorasDeUnidadServicio(
                datos,
                actividades,
                distributivos,
                registro,
                transaccion,
                etapas,
                Clock.systemUTC());
    }

    /** La planificación de una unidad (F08-H02, D-125). */
    @Bean
    public ConsultarPlanificacionDeUnidad consultarPlanificacionDeUnidad(
            RepositorioDistributivos distributivos, EtapaDelConsolidado etapas) {
        return new ConsultarPlanificacionDeUnidadServicio(distributivos, etapas);
    }

    /** Lo que el formulario puede ofrecer para un docente (RN-22, RN-25). */
    @Bean
    public ConsultarActividadesPosibles consultarActividadesPosibles(
            DatosParaSugerencia datos, DatosParaActividades actividades) {
        return new ConsultarActividadesPosiblesServicio(datos, actividades);
    }

    /** Las justificaciones de las inconsistencias globales (MD-07). */
    @Bean
    public RepositorioJustificaciones repositorioJustificaciones(JdbcClient jdbc) {
        return new RepositorioJustificacionesJdbc(jdbc);
    }

    /**
     * El panel de inconsistencias de un periodo (RF-29) y su reparto por carrera para el tablero
     * (D-133): un solo bean para los dos puertos, que evalúan igual.
     */
    @Bean
    public ConsultarPanelServicio consultarPanel(
            DatosParaSugerencia datos,
            DatosParaElPanel normativa,
            RepositorioDistributivos distributivos,
            RepositorioJustificaciones justificaciones) {
        return new ConsultarPanelServicio(datos, normativa, distributivos, justificaciones);
    }

    /** Justificar una inconsistencia global blanda (MD-07). */
    @Bean
    public JustificarInconsistenciaServicio justificarInconsistencia(
            ConsultarPanel panel,
            RepositorioJustificaciones justificaciones,
            RegistroDeCambios registro,
            Transaccion transaccion,
            EnRevision enRevision) {
        return new JustificarInconsistenciaServicio(
                panel, justificaciones, registro, transaccion, enRevision, Clock.systemUTC());
    }

    /**
     * El ajuste del Vicerrector en la revisión (F11-H01, D-127): las operaciones de las carreras
     * con el modo del ajuste.
     */
    @Bean
    public AjustarDistributivo ajustarDistributivo(
            ProponerDocenteServicio propuestas,
            AsignarActividadServicio actividades,
            ConfirmarHorasDeUnidadServicio unidades,
            JustificarInconsistenciaServicio justificaciones,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            EtapaDelConsolidado etapas) {
        return new AjustarDistributivoServicio(
                propuestas,
                actividades,
                unidades,
                justificaciones,
                distributivos,
                registro,
                etapas,
                Clock.systemUTC());
    }

    /** Los archivos del negocio, en el volumen (D-88). */
    @Bean
    public AlmacenDeArchivos almacenDeArchivos(@Value("${mdd.archivos.raiz}") Path raiz) {
        return new AlmacenEnDisco(raiz);
    }

    /** Las consolidaciones y los informes (RF-32). */
    @Bean
    public RepositorioConsolidacion repositorioConsolidacion(JdbcClient jdbc) {
        return new RepositorioConsolidacionJdbc(jdbc);
    }

    /** El consolidado de un periodo (RF-32). */
    @Bean
    public ConsultarConsolidado consultarConsolidado(
            ConsultarPanel panel,
            DatosParaSugerencia datos,
            RepositorioDistributivos distributivos,
            RepositorioConsolidacion consolidacion) {
        return new ConsultarConsolidadoServicio(panel, datos, distributivos, consolidacion);
    }

    /** Consolidar la versión vigente (RF-32). */
    @Bean
    public Consolidar consolidar(
            ConsultarConsolidado consultar,
            RepositorioConsolidacion consolidacion,
            RegistroDeCambios registro,
            Transaccion transaccion,
            EnRevision enRevision) {
        return new ConsolidarServicio(
                consultar, consolidacion, registro, transaccion, enRevision, Clock.systemUTC());
    }

    /** Adjuntar y descargar el informe sustentado (RF-32). */
    @Bean
    public GestionarInforme gestionarInforme(
            ConsultarConsolidado consultar,
            AlmacenDeArchivos almacen,
            RepositorioConsolidacion consolidacion,
            RegistroDeCambios registro,
            Transaccion transaccion,
            EnRevision enRevision) {
        return new InformeSustentadoServicio(
                consultar,
                almacen,
                consolidacion,
                registro,
                transaccion,
                enRevision,
                Clock.systemUTC());
    }

    /**
     * Si el distributivo ya está en revisión: lo pregunta a Aprobación, que implementa el puerto
     * requerido en el mismo proceso (#215, D-99).
     */
    @Bean
    public EnRevision enRevision(
            EtapaDelConsolidado etapa, RepositorioDistributivos distributivos) {
        return new EnRevisionServicio(etapa, distributivos);
    }

    /**
     * La carga horaria de un docente (RF-27, D-82) y la de todos para el tablero (D-134): el mismo
     * servicio sirve los dos puertos.
     */
    @Bean
    public ConsultarCargaHorariaServicio consultarCargaHoraria(
            DatosParaSugerencia datos,
            DatosParaActividades normativa,
            RepositorioDistributivos distributivos) {
        return new ConsultarCargaHorariaServicio(datos, normativa, distributivos);
    }

    /** Las actividades del periodo, por carrera y docente (RF-26). */
    @Bean
    public ConsultarActividades consultarActividades(
            DatosParaSugerencia datos, RepositorioDistributivos distributivos) {
        return new ConsultarActividadesServicio(datos, distributivos);
    }

    /** Los parciales del periodo (RF-24). */
    @Bean
    public ConsultarParciales consultarParciales(
            DatosParaSugerencia datos, RepositorioDistributivos distributivos) {
        return new ConsultarParcialesServicio(datos, distributivos);
    }
}
