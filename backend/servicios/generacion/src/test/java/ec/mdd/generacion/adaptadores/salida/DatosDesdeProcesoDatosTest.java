package ec.mdd.generacion.adaptadores.salida;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

import ec.mdd.generacion.dominio.ActividadDelCatalogo;
import ec.mdd.generacion.dominio.AsignaturaOfertada;
import ec.mdd.generacion.dominio.AsignaturaParalelo;
import ec.mdd.generacion.dominio.CargoVigente;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.Dedicacion;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.ElementoDeFormacion;
import ec.mdd.generacion.dominio.FormacionDelDocente;
import ec.mdd.generacion.dominio.MetaDeProporcion;
import ec.mdd.generacion.dominio.PeriodoListo;
import ec.mdd.generacion.dominio.PesosDelPeriodo;
import ec.mdd.generacion.dominio.ProyectoDelDocente;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.ReglasDelPanel;
import ec.mdd.generacion.dominio.ReglasDelPeriodo;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.dominio.TipoDeIdentificacion;
import ec.mdd.generacion.dominio.TipoDeInconsistencia;
import ec.mdd.generacion.dominio.TituloDeTercerNivel;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import ec.mdd.plataforma.eventos.ProveedorDeTokenDeProceso;
import ec.mdd.plataforma.pruebas.ReceptorSimulado;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/**
 * Generación pide cada dato a su dueño por la ruta interna y lo pasa a sus propios tipos (principio
 * V, ADR-023), contra el proceso simulado.
 */
class DatosDesdeProcesoDatosTest {

    private static final String PERIODO = "2026-I";
    private static final String DOCENTE = "0109990010";
    private static final String RUTA_OFERTA =
            "/interno/academico/periodos/2026-I/asignaturas-ofertadas";
    private static final String RUTA_PESOS = "/interno/normativa/periodos/2026-I/pesos-de-afinidad";
    private static final String RUTA_FORMACION = "/interno/docentes/0109990010/formacion";
    private static final String RUTA_PARALELO =
            "/interno/academico/periodos/2026-I/oferta/POO-204/A_NOCTURNA";
    private static final String RUTA_ACTIVOS = "/interno/docentes/activos";
    private static final String RUTA_ACTIVIDADES = "/interno/normativa/periodos/2026-I/actividades";
    private static final String RUTA_PROYECTOS_Y_CARGOS =
            "/interno/docentes/0109990010/proyectos-y-cargos";
    private static final String RUTA_PREPARACION = "/interno/cargas/periodos/2026-I/preparacion";
    private static final String RUTA_OFERTA_COMPLETA = "/interno/academico/periodos/2026-I/oferta";

    private final ReceptorSimulado receptor = new ReceptorSimulado();
    private final DatosDesdeProcesoDatos datos =
            new DatosDesdeProcesoDatos(
                    new ConsultasEntreProcesos(
                            RestClient.create(),
                            new ProveedorDeTokenDeProceso(
                                    RestClient.create(),
                                    receptor.urlToken(),
                                    "distributivo",
                                    "clave",
                                    Clock.systemUTC())),
                    receptor.base());

    @AfterEach
    void cerrar() {
        receptor.close();
    }

    @Test
    void dadaLaOferta_cuandoSePide_entoncesLaPasaASusTipos() {
        receptor.responderConsulta(
                RUTA_OFERTA,
                200,
                "[{\"codigo\":\"POO-204\",\"nombre\":\"Programación\","
                        + "\"campoAmplio\":\"06\",\"campoEspecifico\":\"061\"}]");

        assertThat(datos.asignaturasOfertadas(PERIODO, Optional.empty()))
                .contains(List.of(new AsignaturaOfertada("POO-204", "Programación", "06", "061")));
    }

    // F13-H02: los nombres de las carreras, para el documento firmable.
    @Test
    void dadasLasCarreras_cuandoSePidenSusNombres_entoncesPorCodigo() {
        receptor.responderConsulta(
                "/interno/academico/carreras",
                200,
                "[{\"codigo\":\"TDS\",\"nombre\":\"DESARROLLO DE SOFTWARE\"}]");

        assertThat(datos.nombresDeCarreras())
                .containsExactly(entry("TDS", "DESARROLLO DE SOFTWARE"));
    }

    @Test
    void dadaUnaCarrera_cuandoSePideLaOferta_entoncesLaConsultaLaLleva() {
        receptor.responderConsulta(RUTA_OFERTA, 200, "[]");

        datos.asignaturasOfertadas(PERIODO, Optional.of("DS-01"));

        assertThat(receptor.direccionesConsultadas().getLast()).endsWith("?carrera=DS-01");
    }

    @Test
    void dadoQueNoHayCarrera_cuandoSePideLaOferta_entoncesLaConsultaNoLaLleva() {
        receptor.responderConsulta(RUTA_OFERTA, 200, "[]");

        datos.asignaturasOfertadas(PERIODO, Optional.empty());

        assertThat(receptor.direccionesConsultadas().getLast()).doesNotContain("carrera");
    }

    @Test
    void dadoUnPeriodoQueAcademicoNoTiene_cuandoSePide_entoncesVacio() {
        assertThat(datos.asignaturasOfertadas(PERIODO, Optional.empty())).isEmpty();
    }

    @Test
    void dadasLasReglas_cuandoSePiden_entoncesTraeLosDosTopes() {
        receptor.responderConsulta(
                "/interno/normativa/periodos/2026-I/reglas-de-asignacion",
                200,
                "{\"periodo\":\"2026-I\",\"version\":2,\"horasMaximasDocente\":40,"
                        + "\"horasClaseConProyecto\":16,\"severidadAfinidad\":\"DURA\"}");

        ReglasDelPeriodo reglas = datos.reglas(PERIODO).orElseThrow();

        assertThat(reglas.horasMaximasDocente()).isEqualByComparingTo("40");
        assertThat(reglas.horasClaseConProyecto()).isEqualByComparingTo("16");
        assertThat(reglas.severidadAfinidad()).isEqualTo(Severidad.DURA);
    }

    @Test
    void dadoUnPeriodoSinVersion_cuandoSePidenLasReglas_entoncesVacio() {
        assertThat(datos.reglas(PERIODO)).isEmpty();
    }

    @Test
    void dadasLasReglasDelPanel_cuandoSeConsultan_entoncesLasLee() {
        receptor.responderConsulta(
                "/interno/normativa/periodos/2026-I/reglas-del-panel",
                200,
                "{\"periodo\":\"2026-I\",\"version\":2,\"severidades\":{\"RF-24\":\"DURA\","
                        + "\"RN-02\":\"DURA\",\"RN-05\":\"BLANDA\",\"RN-10\":\"BLANDA\","
                        + "\"RN-12\":\"DURA\",\"RN-17\":\"DURA\",\"RN-18\":\"DURA\"},"
                        + "\"horasMaximasDocente\":40,\"metaClase\":60,\"metaOtrasDocencia\":40,"
                        + "\"margenPuntos\":5,\"gestoresMinimo\":8,\"gestoresMaximo\":11,"
                        + "\"actividadesObligatorias\":[\"140-b\",\"140-g\"]}");

        ReglasDelPanel reglas = datos.reglasDelPanel(PERIODO).orElseThrow();

        assertThat(reglas.severidad(TipoDeInconsistencia.PROPORCION)).isEqualTo(Severidad.BLANDA);
        assertThat(reglas.margenPuntos()).isEqualByComparingTo("5");
        assertThat(reglas.gestoresMaximo()).isEqualTo(11);
        assertThat(reglas.actividadesObligatorias()).containsExactly("140-b", "140-g");
    }

    @Test
    void dadoUnPeriodoSinVersion_cuandoSeConsultanLasReglasDelPanel_entoncesVacio() {
        receptor.responderConsulta("/interno/normativa/periodos/2026-I/reglas-del-panel", 404, "");

        assertThat(datos.reglasDelPanel(PERIODO)).isEmpty();
    }

    @Test
    void dadosLosCargosVigentes_cuandoSeConsultan_entoncesLosLee() {
        receptor.responderConsulta(
                "/interno/docentes/cargos-vigentes",
                200,
                "[{\"docente\":\"0109990010\",\"tipo\":\"COORDINADOR_CARRERA\","
                        + "\"carrera\":\"TDS\"},"
                        + "{\"docente\":\"0109990020\",\"tipo\":\"G06_GESTOR_VINCULACION\"}]");

        assertThat(datos.cargosVigentes())
                .containsExactly(
                        new CargoVigente("0109990010", "COORDINADOR_CARRERA", "TDS"),
                        new CargoVigente("0109990020", "G06_GESTOR_VINCULACION", null));
    }

    @Test
    void dadosDocentesConProyecto_cuandoSePiden_entoncesTraeSusTipos() {
        receptor.responderConsulta(
                "/interno/docentes/con-proyecto",
                200,
                "[{\"docente\":\"0109990010\",\"tipos\":[\"INVESTIGACION\"]}]");

        assertThat(datos.docentesConProyecto(PERIODO))
                .containsEntry("0109990010", List.of("INVESTIGACION"));
    }

    @Test
    void dadaLaMeta_cuandoSePide_entoncesTraeLosDosPorcentajes() {
        receptor.responderConsulta(
                "/interno/normativa/periodos/2026-I/proporcion",
                200,
                "{\"periodo\":\"2026-I\",\"version\":2,\"clase\":60.00,\"otrasDocencia\":40.00}");

        MetaDeProporcion meta = datos.meta(PERIODO).orElseThrow();

        assertThat(meta.clase()).isEqualByComparingTo("60");
        assertThat(meta.otrasDocencia()).isEqualByComparingTo("40");
    }

    @Test
    void dadoUnPeriodoSinVersion_cuandoSePideLaMeta_entoncesVacio() {
        assertThat(datos.meta(PERIODO)).isEmpty();
    }

    @Test
    void dadosLosPesos_cuandoSePiden_entoncesTraenLaVersionYLosSiete() {
        receptor.responderConsulta(
                RUTA_PESOS,
                200,
                "{\"periodo\":\"2026-I\",\"version\":2,\"pesos\":{"
                        + "\"cuartoNivelCampoEspecifico\":7,\"cuartoNivelCampoAmplio\":4,"
                        + "\"tercerNivelCampoEspecifico\":5,\"tercerNivelCampoAmplio\":3,"
                        + "\"experienciaRelacionada\":2.5,\"cursoRelacionado\":1.5,"
                        + "\"topeCursos\":4},\"minimoAfinidad\":3.5}");

        PesosDelPeriodo pesos = datos.pesos(PERIODO).orElseThrow();

        assertThat(pesos.version()).isEqualTo(2);
        assertThat(pesos.pesos().cuartoNivelCampoEspecifico()).isEqualByComparingTo("7");
        assertThat(pesos.pesos().cuartoNivelCampoAmplio()).isEqualByComparingTo("4");
        assertThat(pesos.pesos().tercerNivelCampoEspecifico()).isEqualByComparingTo("5");
        assertThat(pesos.pesos().tercerNivelCampoAmplio()).isEqualByComparingTo("3");
        assertThat(pesos.pesos().experienciaRelacionada()).isEqualByComparingTo("2.5");
        assertThat(pesos.pesos().cursoRelacionado()).isEqualByComparingTo("1.5");
        assertThat(pesos.pesos().topeCursos()).isEqualByComparingTo("4");
        assertThat(pesos.minimoAfinidad()).isEqualByComparingTo("3.5");
    }

    @Test
    void dadoUnPeriodoSinVersion_cuandoSePiden_entoncesVacio() {
        assertThat(datos.pesos(PERIODO)).isEmpty();
    }

    @Test
    void dadaLaFormacion_cuandoSePide_entoncesLaPasaASusTipos() {
        receptor.responderConsulta(
                RUTA_FORMACION,
                200,
                "{\"tercerNivel\":{\"nombre\":\"Ingeniería\",\"campoAmplio\":\"06\","
                        + "\"campoEspecifico\":\"061\"},"
                        + "\"cuartoNivel\":[{\"nombre\":\"Maestría\",\"campoEspecifico\":\"061\"}],"
                        + "\"experiencia\":[{\"nombre\":\"Analista\",\"campoEspecifico\":\"062\"}],"
                        + "\"cursos\":[{\"nombre\":\"Java\",\"campoEspecifico\":\"061\"}]}");

        assertThat(datos.formacion(DOCENTE))
                .contains(
                        new FormacionDelDocente(
                                new TituloDeTercerNivel("Ingeniería", "06", "061"),
                                List.of(new ElementoDeFormacion("Maestría", "061")),
                                List.of(new ElementoDeFormacion("Analista", "062")),
                                List.of(new ElementoDeFormacion("Java", "061"))));
    }

    @Test
    void dadoUnDocenteQueNoExiste_cuandoSePide_entoncesVacio() {
        assertThat(datos.formacion(DOCENTE)).isEmpty();
    }

    @Test
    void dadoUnParalelo_cuandoSePide_entoncesLoPasaASusTipos() {
        receptor.responderConsulta(RUTA_PARALELO, 200, paralelo("OFERTADA"));

        assertThat(datos.paralelo(PERIODO, "POO-204", "A_NOCTURNA"))
                .contains(
                        new AsignaturaParalelo(
                                new AsignaturaOfertada("POO-204", "Programación", "06", "061"),
                                "A_NOCTURNA",
                                "TDS",
                                new BigDecimal("2.5"),
                                new BigDecimal("4"),
                                true,
                                false,
                                false));
    }

    @Test
    void dadoUnParaleloRetirado_cuandoSePide_entoncesLoDice() {
        receptor.responderConsulta(RUTA_PARALELO, 200, paralelo("RETIRADA"));

        assertThat(datos.paralelo(PERIODO, "POO-204", "A_NOCTURNA").orElseThrow().retirada())
                .isTrue();
    }

    @Test
    void dadoUnParaleloQueAcademicoNoTiene_cuandoSePide_entoncesVacio() {
        assertThat(datos.paralelo(PERIODO, "POO-204", "A_NOCTURNA")).isEmpty();
    }

    @Test
    void dadoUnCodigoConCaracteresEspeciales_cuandoSePide_entoncesLoEscapaEnLaRuta() {
        // El receptor compara la ruta ya decodificada: sin escapar, ni siquiera sale la consulta.
        receptor.responderConsulta(
                "/interno/academico/periodos/2026-I/oferta/POO-204/A B", 200, paralelo("OFERTADA"));

        assertThat(datos.paralelo(PERIODO, "POO-204", "A B")).isPresent();
    }

    @Test
    void dadosLosDocentesActivos_cuandoSePiden_entoncesLosPasaASusTipos() {
        receptor.responderConsulta(
                RUTA_ACTIVOS,
                200,
                "[{\"tipoIdentificacion\":\"PASAPORTE\","
                        + "\"identificacion\":\"0109990010\",\"nombre\":\"PEREZ LUIS\","
                        + "\"dedicacion\":\"MT\",\"horasContratadas\":20,\"carreraBase\":\"C1\","
                        + "\"formacion\":{"
                        + "\"tercerNivel\":{\"nombre\":\"Ingeniería\",\"campoAmplio\":\"06\","
                        + "\"campoEspecifico\":\"061\"},"
                        + "\"cuartoNivel\":[],\"experiencia\":[],\"cursos\":[]}}]");

        assertThat(datos.docentesActivos())
                .containsExactly(
                        new DocenteActivo(
                                TipoDeIdentificacion.PASAPORTE,
                                "0109990010",
                                "PEREZ LUIS",
                                Dedicacion.MT,
                                20,
                                "C1",
                                new FormacionDelDocente(
                                        new TituloDeTercerNivel("Ingeniería", "06", "061"),
                                        List.of(),
                                        List.of(),
                                        List.of())));
    }

    @Test
    void dadoUnActivoSinCarreraBase_cuandoSePiden_entoncesFalla() {
        // Principio XIV: Docentes siempre la envía (D-134).
        receptor.responderConsulta(
                RUTA_ACTIVOS,
                200,
                "[{\"tipoIdentificacion\":\"CEDULA\","
                        + "\"identificacion\":\"0109990010\",\"nombre\":\"PEREZ LUIS\","
                        + "\"dedicacion\":\"MT\",\"horasContratadas\":20,\"formacion\":{"
                        + "\"tercerNivel\":{\"nombre\":\"Ingeniería\",\"campoAmplio\":\"06\","
                        + "\"campoEspecifico\":\"061\"},"
                        + "\"cuartoNivel\":[],\"experiencia\":[],\"cursos\":[]}}]");

        assertThatThrownBy(datos::docentesActivos).isInstanceOf(RuntimeException.class);
    }

    @Test
    void dadoUnActivoSinTipoDeIdentificacion_cuandoSePiden_entoncesFallaEnVezDeCongelarSinEl() {
        // Principio XIV: Docentes siempre lo envía (D-119); sin él la respuesta no es válida.
        receptor.responderConsulta(
                RUTA_ACTIVOS,
                200,
                "[{\"identificacion\":\"0109990010\",\"nombre\":\"PEREZ LUIS\","
                        + "\"dedicacion\":\"MT\",\"horasContratadas\":20,\"formacion\":{"
                        + "\"tercerNivel\":{\"nombre\":\"Ingeniería\",\"campoAmplio\":\"06\","
                        + "\"campoEspecifico\":\"061\"},"
                        + "\"cuartoNivel\":[],\"experiencia\":[],\"cursos\":[]}}]");

        assertThatThrownBy(datos::docentesActivos).isInstanceOf(RuntimeException.class);
    }

    @Test
    void dadoQueNoHayDocentesActivos_cuandoSePiden_entoncesListaVacia() {
        receptor.responderConsulta(RUTA_ACTIVOS, 200, "[]");

        assertThat(datos.docentesActivos()).isEmpty();
    }

    @Test
    void dadoQueLaRutaDeActivosNoResponde_cuandoSePiden_entoncesFallaEnVezDeDecirQueNoHay() {
        assertThatThrownBy(datos::docentesActivos).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void dadoElTablero_cuandoSePide_entoncesLoPasaASuTipo() {
        receptor.responderConsulta(
                RUTA_PREPARACION, 200, "{\"abierto\":true,\"cerrado\":false,\"listo\":true}");

        assertThat(datos.periodoListo(PERIODO)).contains(new PeriodoListo(true, false, true));
    }

    @Test
    void dadoUnPeriodoQueCargasNoTiene_cuandoSePideElTablero_entoncesVacio() {
        assertThat(datos.periodoListo(PERIODO)).isEmpty();
    }

    @Test
    void dadaLaOfertaDelPeriodo_cuandoSePide_entoncesTraeTambienLasRetiradas() {
        receptor.responderConsulta(
                RUTA_OFERTA_COMPLETA,
                200,
                "[" + paralelo("OFERTADA") + "," + paralelo("RETIRADA") + "]");

        assertThat(datos.ofertaDelPeriodo(PERIODO).orElseThrow())
                .extracting(AsignaturaParalelo::retirada)
                .containsExactly(false, true);
    }

    @Test
    void dadoUnPeriodoQueAcademicoNoTiene_cuandoSePideSuOferta_entoncesVacio() {
        assertThat(datos.ofertaDelPeriodo(PERIODO)).isEmpty();
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSePideElParalelo_entoncesLoDice() {
        receptor.responderConsulta(
                RUTA_PARALELO, 200, paralelo("OFERTADA").replace("false}", "true}"));

        assertThat(datos.paralelo(PERIODO, "POO-204", "A_NOCTURNA").orElseThrow().periodoCerrado())
                .isTrue();
    }

    @Test
    void dadoElCatalogo_cuandoSePide_entoncesLoPasaASusTipos() {
        receptor.responderConsulta(
                RUTA_ACTIVIDADES,
                200,
                "{\"periodo\":\"2026-I\",\"version\":2,\"actividades\":["
                        + "{\"codigo\":\"141-a\",\"nombre\":\"Investigar\","
                        + "\"componente\":\"INVESTIGACION\","
                        + "\"tiposDeProyecto\":[\"INVESTIGACION\"],\"cargos\":[]}]}");

        assertThat(datos.catalogo(PERIODO))
                .contains(
                        List.of(
                                new ActividadDelCatalogo(
                                        "141-a",
                                        "Investigar",
                                        Componente.INVESTIGACION,
                                        List.of("INVESTIGACION"),
                                        List.of())));
    }

    @Test
    void dadoUnPeriodoSinVersion_cuandoSePideElCatalogo_entoncesVacio() {
        assertThat(datos.catalogo(PERIODO)).isEmpty();
    }

    @Test
    void dadosLosProyectosYCargos_cuandoSePiden_entoncesLaConsultaLlevaElPeriodo() {
        receptor.responderConsulta(
                RUTA_PROYECTOS_Y_CARGOS,
                200,
                "{\"proyectos\":[{\"codigo\":\"INV-2025-01\",\"nombre\":\"Monitoreo\","
                        + "\"tipo\":\"INVESTIGACION\",\"horasAprobadas\":10,"
                        + "\"unidad\":\"G-INV\"}],\"cargos\":[\"RECTOR\"]}");

        // F08-H02, D-125: las horas aprobadas del participante y la unidad del proyecto.
        assertThat(datos.proyectosYCargos(DOCENTE, PERIODO))
                .contains(
                        new ProyectosYCargosDelDocente(
                                List.of(
                                        new ProyectoDelDocente(
                                                "INV-2025-01",
                                                "Monitoreo",
                                                "INVESTIGACION",
                                                new java.math.BigDecimal("10"),
                                                "G-INV")),
                                List.of("RECTOR")));
        assertThat(receptor.direccionesConsultadas().getLast()).endsWith("?periodo=2026-I");
    }

    @Test
    void dadoUnDocenteQueDocentesNoTiene_cuandoSePidenSusProyectos_entoncesVacio() {
        assertThat(datos.proyectosYCargos(DOCENTE, PERIODO)).isEmpty();
    }

    private static String paralelo(String estado) {
        return "{\"asignatura\":\"POO-204\",\"nombre\":\"Programación\",\"carrera\":\"TDS\","
                + "\"paralelo\":\"A_NOCTURNA\",\"campoAmplio\":\"06\","
                + "\"campoEspecifico\":\"061\",\"troncoComun\":true,"
                + "\"horasSemanales\":2.5,\"horasDeLaAsignatura\":4,\"estado\":\""
                + estado
                + "\",\"periodoCerrado\":false}";
    }
}
