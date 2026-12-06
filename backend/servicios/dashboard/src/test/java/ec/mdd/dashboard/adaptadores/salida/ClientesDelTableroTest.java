package ec.mdd.dashboard.adaptadores.salida;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.dashboard.dominio.CargaDeDocente;
import ec.mdd.dashboard.dominio.CargaDocente;
import ec.mdd.dashboard.dominio.CarreraDelRecorrido;
import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.EtapaDelRecorrido;
import ec.mdd.dashboard.dominio.Evento;
import ec.mdd.dashboard.dominio.FirmasDeVersion;
import ec.mdd.dashboard.dominio.HorasEnCarrera;
import ec.mdd.dashboard.dominio.InconsistenciasPorCarrera;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.dominio.PlazoDelTramo;
import ec.mdd.dashboard.dominio.Recorrido;
import ec.mdd.dashboard.dominio.TipoDeEvento;
import ec.mdd.dashboard.dominio.Tramo;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import ec.mdd.plataforma.eventos.ProveedorDeTokenDeProceso;
import ec.mdd.plataforma.pruebas.ReceptorSimulado;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/**
 * Los clientes del tablero (D-132): el recorrido de Aprobación, las firmas por versión de Firma,
 * los nombres de Usuarios y las carreras con su sede de Académico. Toda falla de otro proceso, o
 * una respuesta fuera de su esquema, es {@link FuenteNoDisponible}.
 */
class ClientesDelTableroTest {

    private static final String RECORRIDO = "/interno/validacionocs/periodos/2026-I/recorrido";
    private static final String FIRMAS = "/interno/firma/periodos/2026-I/versiones/1/firmas";
    private static final String NOMBRES = "/interno/usuarios/nombres";
    private static final String CARRERAS = "/interno/academico/carreras";
    private static final String POR_CARRERA =
            "/interno/generacion/periodos/2026-I/inconsistencias/por-carrera";
    private static final String CARGA = "/interno/generacion/periodos/2026-I/carga-docente";

    private final ReceptorSimulado receptor = new ReceptorSimulado();
    private final ConsultasEntreProcesos consultas =
            new ConsultasEntreProcesos(
                    RestClient.create(),
                    new ProveedorDeTokenDeProceso(
                            RestClient.create(),
                            receptor.urlToken(),
                            "salida",
                            "clave",
                            Clock.systemUTC()));
    private final RecorridoDesdeAprobacion recorrido =
            new RecorridoDesdeAprobacion(consultas, receptor.base());
    private final FirmasDesdeFirma firmas = new FirmasDesdeFirma(consultas, receptor.base());
    private final NombresDesdeUsuarios nombres =
            new NombresDesdeUsuarios(consultas, receptor.base());
    private final NombresDesdeAcademico carreras =
            new NombresDesdeAcademico(consultas, receptor.base());
    private final InconsistenciasPorCarreraDesdeGeneracion porCarrera =
            new InconsistenciasPorCarreraDesdeGeneracion(consultas, receptor.base());
    private final CargaDocenteDesdeGeneracion carga =
            new CargaDocenteDesdeGeneracion(consultas, receptor.base());

    @AfterEach
    void cerrar() {
        receptor.close();
    }

    // El recorrido.

    @Test
    void dadoElRecorridoDeAprobacion_cuandoSePide_entoncesLoTraduceConLaCuentaComoNombre() {
        receptor.responderConsulta(
                RECORRIDO,
                200,
                "{\"periodo\":\"2026-I\",\"etapas\":[{\"etapa\":\"BORRADOR_CARRERA\","
                        + "\"nombre\":\"Borrador\",\"plazoDias\":1},{\"etapa\":\"PUBLICADO\","
                        + "\"nombre\":\"Publicado\"}],\"tramos\":["
                        + "{\"etapa\":\"BORRADOR_CARRERA\",\"nombreDeEtapa\":\"Borrador\","
                        + "\"version\":1,\"llegada\":\"2026-12-01T13:00:00Z\","
                        + "\"salida\":\"2026-12-03T13:00:00Z\",\"plazo\":{\"dias\":1,"
                        + "\"fechaLimite\":\"2026-12-02\",\"estado\":\"VENCIDO\","
                        + "\"diasVencidos\":1}},"
                        + "{\"etapa\":\"PUBLICADO\",\"nombreDeEtapa\":\"Publicado\","
                        + "\"version\":1,\"llegada\":\"2026-12-03T13:00:00Z\"}],"
                        + "\"eventos\":[{\"tipo\":\"DEVOLUCION\",\"desde\":\"EN_CONSOLIDACION\","
                        + "\"hacia\":\"BORRADOR_CARRERA\",\"carrera\":\"DSW\",\"version\":1,"
                        + "\"quien\":\"consolidacion.demo\",\"rol\":\"RESPONSABLE_CONSOLIDACION\","
                        + "\"momento\":\"2026-12-02T13:00:00Z\",\"observacion\":\"Corrige\"}]}");

        Recorrido leido = recorrido.recorrido("2026-I").orElseThrow();

        assertThat(leido.etapas())
                .containsExactly(
                        new EtapaDelRecorrido("BORRADOR_CARRERA", "Borrador", OptionalInt.of(1)),
                        new EtapaDelRecorrido("PUBLICADO", "Publicado", OptionalInt.empty()));
        assertThat(leido.tramos())
                .containsExactly(
                        new Tramo(
                                "BORRADOR_CARRERA",
                                "Borrador",
                                1,
                                Instant.parse("2026-12-01T13:00:00Z"),
                                Optional.of(Instant.parse("2026-12-03T13:00:00Z")),
                                Optional.of(
                                        new PlazoDelTramo(
                                                1,
                                                LocalDate.parse("2026-12-02"),
                                                EstadoDelPlazo.VENCIDO,
                                                1))),
                        new Tramo(
                                "PUBLICADO",
                                "Publicado",
                                1,
                                Instant.parse("2026-12-03T13:00:00Z"),
                                Optional.empty(),
                                Optional.empty()));
        assertThat(leido.eventos())
                .containsExactly(
                        new Evento(
                                TipoDeEvento.DEVOLUCION,
                                "EN_CONSOLIDACION",
                                "BORRADOR_CARRERA",
                                Optional.of("DSW"),
                                1,
                                "consolidacion.demo",
                                "consolidacion.demo",
                                Optional.of("RESPONSABLE_CONSOLIDACION"),
                                Instant.parse("2026-12-02T13:00:00Z"),
                                Optional.of("Corrige")));
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSePideElRecorrido_entoncesVacio() {
        receptor.responderConsulta(RECORRIDO, 404, "{}");

        assertThat(recorrido.recorrido("2026-I")).isEmpty();
    }

    @Test
    void dadoUnRecorridoFueraDeSuEsquemaOUnError_cuandoSePide_entoncesNoEstaDisponible() {
        receptor.responderConsulta(RECORRIDO, 200, "{\"periodo\":\"2026-I\",\"eventos\":[]}");
        receptor.responderConsulta(
                RECORRIDO,
                200,
                "{\"periodo\":\"2026-I\",\"etapas\":[],\"tramos\":[],\"eventos\":[{\"tipo\":\"OTRO\","
                        + "\"desde\":\"A\",\"hacia\":\"B\",\"version\":1,\"quien\":\"x\","
                        + "\"momento\":\"2026-12-02T13:00:00Z\"}]}");
        receptor.responderConsulta(RECORRIDO, 500, "{}");

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> recorrido.recorrido("2026-I"))
                    .isInstanceOf(FuenteNoDisponible.class);
        }
    }

    // Las inconsistencias por carrera (D-133).

    @Test
    void dadasLasCuentasDeGeneracion_cuandoSePiden_entoncesSinCarreraEsVacio() {
        receptor.responderConsulta(
                POR_CARRERA,
                200,
                "{\"periodo\":\"2026-I\",\"creado\":true,\"version\":2,\"carreras\":["
                        + "{\"carrera\":\"DSW\",\"duras\":1,\"blandas\":2,\"justificadas\":0},"
                        + "{\"duras\":0,\"blandas\":1,\"justificadas\":1}]}");

        assertThat(porCarrera.porCarrera("2026-I"))
                .contains(
                        new InconsistenciasPorCarrera(
                                2,
                                List.of(
                                        new InconsistenciasPorCarrera.DeCarrera(
                                                Optional.of("DSW"), 1, 2, 0),
                                        new InconsistenciasPorCarrera.DeCarrera(
                                                Optional.empty(), 0, 1, 1))));
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSePidenLasCuentas_entoncesVacio() {
        receptor.responderConsulta(POR_CARRERA, 200, "{\"periodo\":\"2026-I\",\"creado\":false}");

        assertThat(porCarrera.porCarrera("2026-I")).isEmpty();
    }

    @Test
    void dadasCuentasFueraDeSuEsquemaUn404OUnError_cuandoSePiden_entoncesNoEstaDisponible() {
        receptor.responderConsulta(
                POR_CARRERA, 200, "{\"periodo\":\"2026-I\",\"creado\":true,\"version\":2}");
        receptor.responderConsulta(POR_CARRERA, 404, "{}");
        receptor.responderConsulta(POR_CARRERA, 500, "{}");

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> porCarrera.porCarrera("2026-I"))
                    .isInstanceOf(FuenteNoDisponible.class);
        }
    }

    // La carga docente (D-134).

    @Test
    void dadaLaCargaDeGeneracion_cuandoSePide_entoncesElContratoSoloDeLosActivos() {
        receptor.responderConsulta(
                CARGA,
                200,
                "{\"periodo\":\"2026-I\",\"creado\":true,\"version\":2,\"docentes\":["
                        + "{\"nombre\":\"PEREZ ANA\",\"dedicacion\":\"TC\",\"horasContratadas\":40,"
                        + "\"limite\":40,\"asignadas\":36.5,\"faltan\":3.5,\"sobran\":0,"
                        + "\"carreraBase\":\"DSW\",\"clase\":[{\"carrera\":\"DSW\",\"horas\":20.5}],"
                        + "\"noLectivas\":16},"
                        + "{\"nombre\":\"VEGA LUIS\",\"asignadas\":3,\"clase\":[],\"noLectivas\":3}]}");

        CargaDocente leida = carga.carga("2026-I").orElseThrow();

        assertThat(leida.version()).isEqualTo(2);
        assertThat(leida.docentes().getFirst().contrato())
                .contains(
                        new CargaDeDocente.Contrato(
                                "TC",
                                40,
                                new BigDecimal("40"),
                                new BigDecimal("3.5"),
                                new BigDecimal("0"),
                                "DSW"));
        assertThat(leida.docentes().getFirst().clase())
                .containsExactly(new HorasEnCarrera("DSW", new BigDecimal("20.5")));
        assertThat(leida.docentes().get(1).contrato()).isEmpty();
        assertThat(leida.docentes().get(1).noLectivas()).isEqualByComparingTo("3");
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSePideLaCarga_entoncesVacia() {
        receptor.responderConsulta(CARGA, 200, "{\"periodo\":\"2026-I\",\"creado\":false}");

        assertThat(carga.carga("2026-I")).isEmpty();
    }

    @Test
    void dadaUnaCargaFueraDeSuEsquemaUn404OUnError_cuandoSePide_entoncesNoEstaDisponible() {
        receptor.responderConsulta(
                CARGA, 200, "{\"periodo\":\"2026-I\",\"creado\":true,\"version\":2}");
        receptor.responderConsulta(CARGA, 404, "{}");
        receptor.responderConsulta(CARGA, 500, "{}");

        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> carga.carga("2026-I")).isInstanceOf(FuenteNoDisponible.class);
        }
    }

    // Las firmas.

    @Test
    void dadaUnaCadenaVigente_cuandoSePide_entoncesElPrimerPendienteEstaEnTurno() {
        receptor.responderConsulta(FIRMAS, 200, cadena(false, false));

        FirmasDeVersion leidas = firmas.firmas("2026-I", 1).orElseThrow();

        assertThat(leidas.pasos())
                .extracting(PasoDeFirma::estado)
                .containsExactly(
                        EstadoDelPaso.FIRMADO, EstadoDelPaso.EN_TURNO, EstadoDelPaso.PENDIENTE);
        assertThat(leidas.pasos().getFirst())
                .isEqualTo(
                        new PasoDeFirma(
                                1,
                                "Elaborado por",
                                Optional.of("Docente Uno"),
                                EstadoDelPaso.FIRMADO,
                                Optional.of(Instant.parse("2026-12-05T16:10:00Z"))));
        assertThat(leidas.anulada()).isFalse();
    }

    @Test
    void dadaUnaCadenaAnulada_cuandoSePide_entoncesNingunPasoEstaEnTurno() {
        receptor.responderConsulta(FIRMAS, 200, cadena(true, false));

        FirmasDeVersion leidas = firmas.firmas("2026-I", 1).orElseThrow();

        assertThat(leidas.anulada()).isTrue();
        assertThat(leidas.pasos())
                .extracting(PasoDeFirma::estado)
                .containsExactly(
                        EstadoDelPaso.FIRMADO, EstadoDelPaso.PENDIENTE, EstadoDelPaso.PENDIENTE);
    }

    @Test
    void dadaUnaVersionSinDocumentoUnErrorOUnPasoSinRotulo_cuandoSePide_entoncesVacioOFalla() {
        receptor.responderConsulta(FIRMAS, 404, "{}");
        receptor.responderConsulta(FIRMAS, 409, "{}");
        receptor.responderConsulta(
                FIRMAS,
                200,
                "{\"periodo\":\"2026-I\",\"version\":1,\"hashContenido\":\"a\",\"pasos\":"
                        + "[{\"orden\":1,\"estado\":\"PENDIENTE\"}],\"anulada\":false,"
                        + "\"rechazada\":false}");

        assertThat(firmas.firmas("2026-I", 1)).isEmpty();
        assertThatThrownBy(() -> firmas.firmas("2026-I", 1)).isInstanceOf(FuenteNoDisponible.class);
        assertThatThrownBy(() -> firmas.firmas("2026-I", 1)).isInstanceOf(FuenteNoDisponible.class);
    }

    // Los nombres.

    @Test
    void dadasLasCuentas_cuandoSePidenLosNombres_entoncesLosDaPorCuentaYLasPideEnLaConsulta() {
        receptor.responderConsulta(
                NOMBRES,
                200,
                "[{\"usuario\":\"vicerrectorado.demo\",\"nombre\":\"Vicerrectorado (demo)\"}]");

        Map<String, String> leidos = nombres.nombres(List.of("vicerrectorado.demo", "nadie.demo"));

        assertThat(leidos).isEqualTo(Map.of("vicerrectorado.demo", "Vicerrectorado (demo)"));
        assertThat(receptor.direccionesConsultadas())
                .contains(NOMBRES + "?usuario=vicerrectorado.demo&usuario=nadie.demo");
    }

    @Test
    void dadasMasDe200Cuentas_cuandoSePidenLosNombres_entoncesLasPideDe200En200() {
        receptor.responderConsulta(NOMBRES, 200, "[]");
        receptor.responderConsulta(NOMBRES, 200, "[{\"usuario\":\"c201\",\"nombre\":\"Ultima\"}]");
        List<String> cuentas = IntStream.rangeClosed(1, 201).mapToObj(i -> "c" + i).toList();

        assertThat(nombres.nombres(cuentas)).isEqualTo(Map.of("c201", "Ultima"));
        assertThat(receptor.direccionesConsultadas())
                .filteredOn(una -> una.startsWith(NOMBRES))
                .hasSize(2);
    }

    @Test
    void dadoUnErrorOUnNombreQueFalta_cuandoSePidenLosNombres_entoncesNoEstaDisponible() {
        receptor.responderConsulta(NOMBRES, 500, "{}");
        receptor.responderConsulta(NOMBRES, 200, "[{\"usuario\":\"x\"}]");

        assertThatThrownBy(() -> nombres.nombres(List.of("x")))
                .isInstanceOf(FuenteNoDisponible.class);
        assertThatThrownBy(() -> nombres.nombres(List.of("x")))
                .isInstanceOf(FuenteNoDisponible.class);
    }

    // Las carreras con su sede.

    @Test
    void dadasLasCarrerasConYSinSede_cuandoSePiden_entoncesLasDaConSuSede() {
        receptor.responderConsulta(
                CARRERAS,
                200,
                "[{\"codigo\":\"DSW\",\"nombre\":\"Desarrollo de Software\",\"sede\":\"S01\","
                        + "\"nombreDeSede\":\"Matriz\"},{\"codigo\":\"CON\",\"nombre\":\"Contabilidad\"}]");

        assertThat(carreras.carreras())
                .containsExactly(
                        new CarreraDelRecorrido(
                                "DSW",
                                "Desarrollo de Software",
                                Optional.of("S01"),
                                Optional.of("Matriz")),
                        new CarreraDelRecorrido(
                                "CON", "Contabilidad", Optional.empty(), Optional.empty()));
    }

    @Test
    void dadoUnErrorDeAcademico_cuandoSePidenLasCarreras_entoncesNoEstaDisponible() {
        receptor.responderConsulta(CARRERAS, 500, "{}");
        receptor.responderConsulta(CARRERAS, 200, "[{\"codigo\":\"DSW\"}]");

        assertThatThrownBy(carreras::carreras).isInstanceOf(FuenteNoDisponible.class);
        assertThatThrownBy(carreras::carreras).isInstanceOf(FuenteNoDisponible.class);
    }

    private static String cadena(boolean anulada, boolean rechazada) {
        return "{\"periodo\":\"2026-I\",\"version\":1,\"hashContenido\":\"a\",\"pasos\":["
                + "{\"orden\":1,\"estado\":\"FIRMADO\",\"rotulo\":\"Elaborado por\","
                + "\"firmante\":\"Docente Uno\",\"firmadoEn\":\"2026-12-05T16:10:00Z\"},"
                + "{\"orden\":2,\"estado\":\"PENDIENTE\",\"rotulo\":\"Revisado por\"},"
                + "{\"orden\":3,\"estado\":\"PENDIENTE\",\"rotulo\":\"Aprobado por\"}],"
                + "\"anulada\":"
                + anulada
                + ",\"rechazada\":"
                + rechazada
                + "}";
    }
}
