package ec.mdd.generacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.generacion.adaptadores.salida.RegistroDeCambiosJdbc;
import ec.mdd.generacion.adaptadores.salida.RepositorioDistributivosJdbc;
import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.EstadoDelParcial;
import ec.mdd.generacion.dominio.Justificacion;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.PlanificacionDeUnidad;
import ec.mdd.generacion.dominio.Propuesta;
import ec.mdd.generacion.dominio.TipoDeJustificacion;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.infraestructura.GeneracionFlywayConfig;
import ec.mdd.generacion.puertos.entrada.DistributivoRepetido;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** El distributivo en PostgreSQL, con las restricciones de la migración V3 (MD-01, D-19). */
class RepositorioDistributivosIntegrationTest {

    private static final Instant MOMENTO = Instant.parse("2026-10-31T15:00:00Z");
    private static final String QUIEN = "coordinacion.demo";
    private static final String DOCENTE = "0109990010";

    private static PostgreSQLContainer postgres;
    private static JdbcClient jdbc;
    private static RepositorioDistributivosJdbc repositorio;

    @BeforeAll
    static void levantar() {
        postgres = new PostgreSQLContainer("postgres:18.7-alpine");
        postgres.start();
        DataSource dataSource =
                new DriverManagerDataSource(
                        postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        new GeneracionFlywayConfig().flywayGeneracion(dataSource).migrate();
        jdbc = JdbcClient.create(dataSource);
        repositorio = new RepositorioDistributivosJdbc(jdbc);
    }

    @AfterAll
    static void apagar() {
        postgres.stop();
    }

    @Test
    void dadoUnDistributivoNuevo_cuandoSeGuarda_entoncesSeLeeConSusParciales() {
        String periodo = periodo();

        VersionDistributivo guardada = crear(periodo, "AGRO", "TDS");

        VersionDistributivo leida = repositorio.vigenteDe(periodo).orElseThrow();
        assertThat(leida.id()).isEqualTo(guardada.id());
        assertThat(leida.numero()).isEqualTo(1);
        assertThat(leida.estado()).isEqualTo(guardada.estado());
        assertThat(leida.parciales()).containsExactlyElementsOf(guardada.parciales());
        assertThat(leida.propuestas()).isEmpty();
    }

    @Test
    void dadoUnDistributivo_cuandoSePideCuandoSeCreo_entoncesEsElMomentoDeCreacion() {
        String periodo = periodo();
        crear(periodo, "TDS");

        assertThat(repositorio.creadoEn(periodo)).contains(MOMENTO);
        assertThat(repositorio.creadoEn(periodo())).isEmpty();
    }

    @Test
    void dadoUnParcial_cuandoAprobacionLoMarcaEnviado_entoncesQuedaEnviadoYLosDemasNo() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "AGRO", "TDS");

        repositorio.marcarParcial(version.id(), "TDS", EstadoDelParcial.ENVIADO);

        VersionDistributivo leida = repositorio.vigenteDe(periodo).orElseThrow();
        assertThat(leida.parcialDe("TDS").orElseThrow().estado())
                .isEqualTo(EstadoDelParcial.ENVIADO);
        assertThat(leida.parcialDe("AGRO").orElseThrow().estado())
                .isEqualTo(EstadoDelParcial.EN_ELABORACION);
        assertThatThrownBy(() -> leida.exigirEditable("TDS"))
                .isInstanceOf(ec.mdd.generacion.dominio.ParcialNoEditable.class);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSeLee_entoncesVacio() {
        assertThat(repositorio.vigenteDe(periodo())).isEmpty();
    }

    @Test
    void dadoUnPeriodoConDistributivo_cuandoSeCreaOtro_entoncesDistributivoRepetido() {
        String periodo = periodo();
        crear(periodo, "TDS");

        assertThatThrownBy(() -> crear(periodo, "TDS")).isInstanceOf(DistributivoRepetido.class);
    }

    @Test
    void dadaUnaPropuesta_cuandoSeGuarda_entoncesSeLeeEntera() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        Propuesta propuesta = propuesta("A", DOCENTE, excepcion());

        repositorio.guardarPropuesta(version.id(), propuesta);

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().propuestas())
                .containsExactly(propuesta);
    }

    @Test
    void dadaUnaPropuestaDelParalelo_cuandoSeGuardaOtra_entoncesLaReemplaza() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.guardarPropuesta(version.id(), propuesta("A", DOCENTE, excepcion()));
        Propuesta otra = propuesta("A", "0109990020", afinidad());

        repositorio.guardarPropuesta(version.id(), otra);

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().propuestas()).containsExactly(otra);
    }

    @Test
    void dadosDosParalelos_cuandoSeGuardan_entoncesTienenCadaUnoSuPropuesta() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");

        repositorio.guardarPropuesta(version.id(), propuesta("A", DOCENTE, afinidad()));
        repositorio.guardarPropuesta(version.id(), propuesta("B", DOCENTE, afinidad()));

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().propuestas()).hasSize(2);
    }

    @Test
    void dadaUnaPropuesta_cuandoSeQuita_entoncesDesaparece() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.guardarPropuesta(version.id(), propuesta("A", DOCENTE, afinidad()));

        assertThat(repositorio.quitarPropuesta(version.id(), "POO-204", "A")).isTrue();

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().propuestas()).isEmpty();
    }

    @Test
    void dadoQueNoHayPropuesta_cuandoSeQuita_entoncesDiceQueNoExistia() {
        VersionDistributivo version = crear(periodo(), "TDS");

        assertThat(repositorio.quitarPropuesta(version.id(), "POO-204", "A")).isFalse();
    }

    @Test
    void dadaUnaCarreraQueLlegaDespues_cuandoSeAgregaSuParcial_entoncesAdmitePropuestas() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "AGRO");

        repositorio.agregarParcial(version.id(), ParcialCarrera.nuevo("TDS"));
        repositorio.agregarParcial(version.id(), ParcialCarrera.nuevo("TDS"));
        repositorio.guardarPropuesta(version.id(), propuesta("A", DOCENTE, afinidad()));

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().parciales())
                .extracting(ParcialCarrera::carrera)
                .containsExactly("AGRO", "TDS");
    }

    @Test
    void dadaUnaCarreraSinParcial_cuandoSeGuardaUnaPropuesta_entoncesLaBaseLaRechaza() {
        VersionDistributivo version = crear(periodo(), "AGRO");
        Propuesta sinParcial = propuesta("A", DOCENTE, afinidad());

        assertThatThrownBy(() -> repositorio.guardarPropuesta(version.id(), sinParcial))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dadaUnaExcepcionSinTexto_cuandoSeGuarda_entoncesLaBaseLaRechaza() {
        VersionDistributivo version = crear(periodo(), "TDS");
        Propuesta sinTexto =
                propuesta("A", DOCENTE, new Justificacion(TipoDeJustificacion.EXCEPCION, null));

        assertThatThrownBy(() -> repositorio.guardarPropuesta(version.id(), sinTexto))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dadaUnaAfinidadConTexto_cuandoSeGuarda_entoncesLaBaseLaRechaza() {
        VersionDistributivo version = crear(periodo(), "TDS");
        Propuesta conTexto =
                propuesta(
                        "A",
                        DOCENTE,
                        new Justificacion(TipoDeJustificacion.AFINIDAD, "Un texto cualquiera"));

        assertThatThrownBy(() -> repositorio.guardarPropuesta(version.id(), conTexto))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dadaUnaActividad_cuandoSeGuarda_entoncesSeLeeEntera() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        ActividadNoLectiva actividad = actividad("141-a", "INV-2025-01", "6.25");

        repositorio.guardarActividad(version.id(), actividad);

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades())
                .singleElement()
                .satisfies(
                        leida -> {
                            assertThat(leida.horas()).isEqualByComparingTo("6.25");
                            assertThat(leida.proyecto()).isEqualTo("INV-2025-01");
                            assertThat(leida.nombreProyecto()).isEqualTo("Un proyecto");
                            assertThat(leida.nombreActividad()).isEqualTo("Una actividad");
                            assertThat(leida.componente()).isEqualTo(Componente.OTRAS_DOCENCIA);
                            assertThat(leida.asignadaEn()).isEqualTo(MOMENTO);
                            assertThat(leida.asignadaPor()).isEqualTo(QUIEN);
                        });
    }

    @Test
    void dadaUnaActividadSinProyecto_cuandoSeGuardaOtraVez_entoncesReemplazaSusHoras() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.guardarActividad(version.id(), actividad("140-b", null, "4"));

        repositorio.guardarActividad(version.id(), actividad("140-b", null, "6"));

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades())
                .singleElement()
                .satisfies(leida -> assertThat(leida.horas()).isEqualByComparingTo("6"));
    }

    @Test
    void dadaUnaActividadConProyecto_cuandoSeGuardaOtraVez_entoncesReemplazaSusHoras() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-01", "4"));

        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-01", "6"));

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades()).hasSize(1);
    }

    @Test
    void dadoOtroProyecto_cuandoSeGuarda_entoncesSonDosActividades() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-01", "4"));

        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-02", "6"));

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades()).hasSize(2);
    }

    @Test
    void dadaUnaActividad_cuandoSeQuita_entoncesDesapareceSoloEsa() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.guardarActividad(version.id(), actividad("140-b", null, "4"));
        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-01", "6"));

        assertThat(repositorio.quitarActividad(version.id(), "TDS", DOCENTE, "140-b", null))
                .isTrue();

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades())
                .extracting(ActividadNoLectiva::actividad)
                .containsExactly("141-a");
    }

    @Test
    void dadaUnaActividadConProyecto_cuandoSeQuita_entoncesUsaElProyectoEnLaLlave() {
        VersionDistributivo version = crear(periodo(), "TDS");
        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-01", "6"));

        assertThat(repositorio.quitarActividad(version.id(), "TDS", DOCENTE, "141-a", null))
                .isFalse();
        assertThat(
                        repositorio.quitarActividad(
                                version.id(), "TDS", DOCENTE, "141-a", "INV-2025-01"))
                .isTrue();
    }

    @Test
    void dadaUnaCarreraSinParcial_cuandoSeGuardaUnaActividad_entoncesLaBaseLaRechaza() {
        VersionDistributivo version = crear(periodo(), "AGRO");
        ActividadNoLectiva sinParcial = actividad("140-b", null, "4");

        assertThatThrownBy(() -> repositorio.guardarActividad(version.id(), sinParcial))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dadoElRegistro_cuandoSeGuardaUnaActividad_entoncesAdmiteSusAcciones() {
        String usuario = "registro-" + UUID.randomUUID().toString().substring(0, 8);

        new RegistroDeCambiosJdbc(jdbc, evento -> {}, Clock.systemUTC())
                .registrar(
                        new CambioDeDistributivo(
                                MOMENTO,
                                usuario,
                                CambioDeDistributivo.Accion.ACTIVIDAD_GUARDADA,
                                Map.of("actividad", "140-b"),
                                Map.of(),
                                Map.of("horas", "4")));

        assertThat(
                        jdbc.sql(
                                        "SELECT count(*) FROM generacion.registro_cambio WHERE usuario = ?")
                                .param(usuario)
                                .query(Long.class)
                                .single())
                .isEqualTo(1L);
    }

    @Test
    void dadaUnaPlanificacionDeUnidad_cuandoSeGuardaUnaConfirmacion_entoncesSeLeeConSuUnidad() {
        // F08-H02, D-125: la planificación y la actividad cuyo dueño es la unidad.
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.agregarPlanificacion(version.id(), new PlanificacionDeUnidad("G-INV"));
        repositorio.agregarPlanificacion(version.id(), new PlanificacionDeUnidad("G-INV"));

        repositorio.guardarActividad(version.id(), deUnidad("4"));
        repositorio.guardarActividad(version.id(), deUnidad("6"));

        VersionDistributivo leida = repositorio.vigenteDe(periodo).orElseThrow();
        assertThat(leida.planificaciones()).containsExactly(new PlanificacionDeUnidad("G-INV"));
        assertThat(leida.actividades())
                .singleElement()
                .satisfies(
                        una -> {
                            assertThat(una.unidad()).isEqualTo("G-INV");
                            assertThat(una.carrera()).isNull();
                            assertThat(una.horas()).isEqualByComparingTo("6");
                        });
    }

    @Test
    void dadaLaMismaLlaveEnUnaCarreraYEnUnaUnidad_cuandoSeGuardan_entoncesConviven() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.agregarPlanificacion(version.id(), new PlanificacionDeUnidad("G-INV"));

        repositorio.guardarActividad(version.id(), actividad("141-a", "INV-2025-01", "4"));
        repositorio.guardarActividad(version.id(), deUnidad("3"));

        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades()).hasSize(2);
        assertThat(
                        repositorio.quitarActividadDeUnidad(
                                version.id(), "G-INV", DOCENTE, "141-a", "INV-2025-01"))
                .isTrue();
        assertThat(repositorio.vigenteDe(periodo).orElseThrow().actividades())
                .singleElement()
                .satisfies(una -> assertThat(una.carrera()).isEqualTo("TDS"));
    }

    @Test
    void
            dadaUnaActividadSinDuenoODeUnidadSinPlanificacion_cuandoSeInserta_entoncesLaBaseLaRechaza() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");

        assertThatThrownBy(() -> repositorio.guardarActividad(version.id(), deUnidad("3")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(
                        () ->
                                jdbc.sql(
                                                "INSERT INTO generacion.actividad_no_lectiva (id,"
                                                        + " version_id, docente, nombre_docente,"
                                                        + " actividad, nombre_actividad, componente,"
                                                        + " horas, asignada_en, asignada_por)"
                                                        + " VALUES (gen_random_uuid(), :version,"
                                                        + " 'X', 'X', '140-b', 'X', 'GESTION', 1,"
                                                        + " now(), 'x')")
                                        .param("version", version.id())
                                        .update())
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void dadaUnaPlanificacion_cuandoSeCreaLaVersionNueva_entoncesSeCopiaConSusActividades() {
        String periodo = periodo();
        VersionDistributivo version = crear(periodo, "TDS");
        repositorio.agregarPlanificacion(version.id(), new PlanificacionDeUnidad("G-INV"));
        repositorio.guardarActividad(version.id(), deUnidad("3"));

        repositorio.crearVersionNueva(
                version.id(),
                ec.mdd.generacion.puertos.entrada.MotivoDeVersion.RECHAZO_EN_FIRMA,
                QUIEN,
                MOMENTO);

        VersionDistributivo nueva = repositorio.vigenteDe(periodo).orElseThrow();
        assertThat(nueva.numero()).isEqualTo(2);
        assertThat(nueva.planificaciones()).containsExactly(new PlanificacionDeUnidad("G-INV"));
        assertThat(nueva.actividades())
                .singleElement()
                .satisfies(una -> assertThat(una.unidad()).isEqualTo("G-INV"));
    }

    private static ActividadNoLectiva deUnidad(String horas) {
        return ActividadNoLectiva.deUnidad(
                "G-INV",
                DOCENTE,
                "PEREZ LUIS",
                "141-a",
                "Una actividad",
                Componente.INVESTIGACION,
                "INV-2025-01",
                "Un proyecto",
                new BigDecimal(horas),
                MOMENTO,
                "gestion.demo");
    }

    private static ActividadNoLectiva actividad(String codigo, String proyecto, String horas) {
        return new ActividadNoLectiva(
                "TDS",
                DOCENTE,
                "PEREZ LUIS",
                codigo,
                "Una actividad",
                Componente.OTRAS_DOCENCIA,
                proyecto,
                proyecto == null ? null : "Un proyecto",
                new BigDecimal(horas),
                MOMENTO,
                QUIEN);
    }

    @Test
    void dadoUnCambio_cuandoSeRegistra_entoncesQuedaConSuDetalleEnJson() {
        String usuario = "registro-" + UUID.randomUUID().toString().substring(0, 8);

        new RegistroDeCambiosJdbc(jdbc, evento -> {}, Clock.systemUTC())
                .registrar(
                        new CambioDeDistributivo(
                                MOMENTO,
                                usuario,
                                CambioDeDistributivo.Accion.PROPUESTA_QUITADA,
                                Map.of("paralelo", "A"),
                                Map.of("docente", DOCENTE),
                                Map.of()));

        assertThat(
                        jdbc.sql(
                                        "SELECT detalle ->> 'paralelo' FROM"
                                                + " generacion.registro_cambio WHERE usuario = ?")
                                .param(usuario)
                                .query(String.class)
                                .single())
                .isEqualTo("A");
    }

    private static VersionDistributivo crear(String periodo, String... carreras) {
        VersionDistributivo version =
                VersionDistributivo.primera(UUID.randomUUID(), List.of(carreras));
        repositorio.crear(periodo, version, "vicerrectorado.demo", MOMENTO);
        return version;
    }

    private static String periodo() {
        return "P-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static Justificacion afinidad() {
        return new Justificacion(TipoDeJustificacion.AFINIDAD, null);
    }

    private static Justificacion excepcion() {
        return new Justificacion(TipoDeJustificacion.EXCEPCION, "Dictó la materia tres años");
    }

    private static Propuesta propuesta(
            String paralelo, String docente, Justificacion justificacion) {
        return new Propuesta(
                "POO-204", paralelo, "TDS", docente, "PEREZ LUIS", justificacion, MOMENTO, QUIEN);
    }
}
