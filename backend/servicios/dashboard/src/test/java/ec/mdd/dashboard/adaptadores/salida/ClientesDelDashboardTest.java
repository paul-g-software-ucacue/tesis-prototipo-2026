package ec.mdd.dashboard.adaptadores.salida;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelDocumento;
import ec.mdd.dashboard.dominio.EstadoDelParcial;
import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.EstadoDelPlazo;
import ec.mdd.dashboard.dominio.FirmasDelPeriodo;
import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import ec.mdd.dashboard.dominio.Plazo;
import ec.mdd.dashboard.dominio.Publicacion;
import ec.mdd.dashboard.dominio.RechazoEnFirma;
import ec.mdd.dashboard.dominio.Reforma;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import ec.mdd.plataforma.eventos.ProveedorDeTokenDeProceso;
import ec.mdd.plataforma.pruebas.ReceptorSimulado;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/**
 * Los clientes del Dashboard por las rutas internas de Aprobación, Firma, Generación y Académico
 * (ADR-023, F02-H03, D-130). Toda falla de otro proceso, o una respuesta fuera de su esquema, es
 * {@link FuenteNoDisponible}.
 */
class ClientesDelDashboardTest {

    private static final String FLUJO = "/interno/validacionocs/periodos/2026-I/flujo";
    private static final String DOCUMENTO = "/interno/firma/periodos/2026-I/documento";
    private static final String ABIERTAS =
            "/interno/generacion/periodos/2026-I/inconsistencias/abiertas";
    private static final String CARRERAS = "/interno/academico/carreras";
    private static final Instant EN = Instant.parse("2026-12-03T15:00:00Z");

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
    private final FlujoDesdeAprobacion flujo = new FlujoDesdeAprobacion(consultas, receptor.base());
    private final NombresDesdeAcademico nombres =
            new NombresDesdeAcademico(consultas, receptor.base());
    private final DocumentoDesdeFirma documento =
            new DocumentoDesdeFirma(consultas, receptor.base());
    private final InconsistenciasDesdeGeneracion inconsistencias =
            new InconsistenciasDesdeGeneracion(consultas, receptor.base());

    @AfterEach
    void cerrar() {
        receptor.close();
    }

    @Test
    void dadoElFlujoDeAprobacion_cuandoSePide_entoncesLoTraduceConElCodigoComoNombre() {
        receptor.responderConsulta(
                FLUJO,
                200,
                "{\"periodo\":\"2026-I\",\"etapa\":\"CONGELADO_EN_FIRMA\","
                        + "\"nombreDeEtapa\":\"En firma\",\"version\":2,"
                        + "\"plazo\":{\"etapa\":\"CONGELADO_EN_FIRMA\","
                        + "\"llegada\":\"2026-12-01T13:00:00Z\",\"dias\":5,"
                        + "\"fechaLimite\":\"2026-12-06\",\"diasRestantes\":1,"
                        + "\"estado\":\"VENCE_HOY\"},"
                        + "\"parciales\":[{\"carrera\":\"DSW\",\"estado\":\"ENVIADO\"},"
                        + "{\"carrera\":\"CON\",\"estado\":\"DEVUELTO\"}],"
                        + "\"rechazoEnFirma\":{\"orden\":2,\"rol\":\"RECTOR\","
                        + "\"por\":\"rectorado.demo\",\"en\":\"2026-12-03T15:00:00Z\","
                        + "\"versionAnulada\":1,\"versionNueva\":2},"
                        + "\"publicacion\":{\"version\":1,\"en\":\"2026-12-03T15:00:00Z\"},"
                        + "\"reforma\":{\"versionPublicada\":1,\"version\":2,"
                        + "\"iniciadaEn\":\"2026-12-03T15:00:00Z\"}}");

        DistributivoDelPeriodo leido = flujo.flujo("2026-I").orElseThrow();

        assertThat(leido.etapa()).isEqualTo("CONGELADO_EN_FIRMA");
        assertThat(leido.nombreDeEtapa()).isEqualTo("En firma");
        assertThat(leido.version()).isEqualTo(2);
        assertThat(leido.plazo())
                .contains(new Plazo(LocalDate.parse("2026-12-06"), EstadoDelPlazo.VENCE_HOY));
        assertThat(leido.parcialesPor(EstadoDelParcial.ENVIADO)).isEqualTo(1);
        assertThat(leido.parcialesPor(EstadoDelParcial.DEVUELTO)).isEqualTo(1);
        assertThat(leido.parciales()).allMatch(una -> una.nombre().equals(una.carrera()));
        assertThat(leido.rechazoEnFirma())
                .contains(new RechazoEnFirma(2, "RECTOR", "rectorado.demo", EN, 1, Optional.of(2)));
        assertThat(leido.publicacion()).contains(new Publicacion(1, EN));
        assertThat(leido.reforma()).contains(new Reforma(1, 2, EN));
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoSePideElFlujo_entoncesVacio() {
        receptor.responderConsulta(FLUJO, 404, "{}");

        assertThat(flujo.flujo("2026-I")).isEmpty();
    }

    @Test
    void dadoUnFlujoSinEtapaOConUnEstadoDesconocido_cuandoSePide_entoncesNoEstaDisponible() {
        receptor.responderConsulta(
                FLUJO, 200, "{\"periodo\":\"2026-I\",\"nombreDeEtapa\":\"x\",\"version\":1}");
        receptor.responderConsulta(
                FLUJO,
                200,
                "{\"periodo\":\"2026-I\",\"etapa\":\"PUBLICADO\",\"nombreDeEtapa\":\"x\","
                        + "\"version\":1,\"parciales\":[{\"carrera\":\"DSW\","
                        + "\"estado\":\"APROBADO\"}]}");

        assertThatThrownBy(() -> flujo.flujo("2026-I")).isInstanceOf(FuenteNoDisponible.class);
        assertThatThrownBy(() -> flujo.flujo("2026-I")).isInstanceOf(FuenteNoDisponible.class);
    }

    @Test
    void dadoUnErrorDeAprobacion_cuandoSePideElFlujo_entoncesNoEstaDisponible() {
        receptor.responderConsulta(FLUJO, 500, "{}");

        assertThatThrownBy(() -> flujo.flujo("2026-I")).isInstanceOf(FuenteNoDisponible.class);
    }

    @Test
    void dadoUnPeriodoConCaracteresEspeciales_cuandoSePideElFlujo_entoncesLaRutaVaCodificada() {
        receptor.responderConsulta("/interno/validacionocs/periodos/2026%20I/flujo", 404, "{}");

        assertThat(flujo.flujo("2026 I")).isEmpty();
        assertThat(receptor.direccionesConsultadas())
                .contains("/interno/validacionocs/periodos/2026%20I/flujo");
    }

    @Test
    void dadasLasCarrerasDeAcademico_cuandoSePiden_entoncesDaElNombrePorCodigo() {
        receptor.responderConsulta(
                CARRERAS,
                200,
                "[{\"codigo\":\"DSW\",\"nombre\":\"Desarrollo de Software\"},"
                        + "{\"codigo\":\"CON\",\"nombre\":\"Contabilidad\"}]");

        assertThat(nombres.nombres())
                .isEqualTo(Map.of("DSW", "Desarrollo de Software", "CON", "Contabilidad"));
    }

    @Test
    void dadoUnErrorOUnaRespuestaIncompletaDeAcademico_cuandoSePiden_entoncesNoEstaDisponible() {
        receptor.responderConsulta(CARRERAS, 500, "{}");
        receptor.responderConsulta(CARRERAS, 200, "[{\"codigo\":\"DSW\"}]");
        receptor.responderConsulta(CARRERAS, 404, "{}");

        assertThatThrownBy(nombres::nombres).isInstanceOf(FuenteNoDisponible.class);
        assertThatThrownBy(nombres::nombres).isInstanceOf(FuenteNoDisponible.class);
        assertThatThrownBy(nombres::nombres).isInstanceOf(FuenteNoDisponible.class);
    }

    @Test
    void dadoElDocumentoDeFirma_cuandoSePide_entoncesLoTraduceConSuCadena() {
        receptor.responderConsulta(
                DOCUMENTO,
                200,
                "{\"periodo\":\"2026-I\",\"estado\":\"GENERADO\",\"anulado\":false,"
                        + "\"cadena\":[{\"orden\":1,\"rotulo\":\"Elaborado por\","
                        + "\"estado\":\"FIRMADO\",\"firmadoEn\":\"2026-12-03T15:00:00Z\","
                        + "\"firmante\":\"PEREZ ANA\"},"
                        + "{\"orden\":2,\"rotulo\":\"Revisado por\",\"estado\":\"EN_TURNO\"},"
                        + "{\"orden\":3,\"rotulo\":\"Aprobado por\",\"estado\":\"PENDIENTE\"}],"
                        + "\"version\":2}");

        FirmasDelPeriodo leido = documento.documento("2026-I");

        assertThat(leido.documento()).isEqualTo(EstadoDelDocumento.GENERADO);
        assertThat(leido.version()).contains(2);
        assertThat(leido.anulado()).isFalse();
        assertThat(leido.pendientes()).isEqualTo(2);
        assertThat(leido.cadena().get(0).estado()).isEqualTo(EstadoDelPaso.FIRMADO);
        assertThat(leido.cadena().get(0).firmante()).contains("PEREZ ANA");
        assertThat(leido.cadena().get(0).firmadoEn()).contains(EN);
    }

    @Test
    void dadoUnDocumentoSinPedido_cuandoSePide_entoncesSinGenerarSinVersion() {
        receptor.responderConsulta(
                DOCUMENTO,
                200,
                "{\"periodo\":\"2026-I\",\"estado\":\"SIN_GENERAR\",\"anulado\":false,"
                        + "\"cadena\":[]}");

        FirmasDelPeriodo leido = documento.documento("2026-I");

        assertThat(leido.documento()).isEqualTo(EstadoDelDocumento.SIN_GENERAR);
        assertThat(leido.version()).isEmpty();
        assertThat(leido.pendientes()).isZero();
    }

    @Test
    void dadoUnDocumentoFueraDeSuEsquema_cuandoSePide_entoncesNoEstaDisponible() {
        receptor.responderConsulta(
                DOCUMENTO,
                200,
                "{\"periodo\":\"2026-I\",\"estado\":\"FIRMADO\",\"anulado\":false,"
                        + "\"cadena\":[]}");
        receptor.responderConsulta(
                DOCUMENTO,
                200,
                "{\"periodo\":\"2026-I\",\"estado\":\"GENERADO\",\"anulado\":false,"
                        + "\"cadena\":[{\"rotulo\":\"Elaborado por\",\"estado\":\"FIRMADO\"}]}");
        receptor.responderConsulta(
                DOCUMENTO,
                200,
                "{\"periodo\":\"2026-I\",\"estado\":\"GENERADO\",\"anulado\":false,"
                        + "\"cadena\":[{\"orden\":1,\"rotulo\":\"Elaborado por\"}]}");
        receptor.responderConsulta(DOCUMENTO, 404, "{}");

        for (int vez = 0; vez < 4; vez++) {
            assertThatThrownBy(() -> documento.documento("2026-I"))
                    .isInstanceOf(FuenteNoDisponible.class);
        }
    }

    @Test
    void dadaLaCuentaDeGeneracion_cuandoSePide_entoncesLaTraduce() {
        receptor.responderConsulta(
                ABIERTAS,
                200,
                "{\"periodo\":\"2026-I\",\"creado\":true,"
                        + "\"abiertas\":{\"duras\":2,\"blandas\":3},\"version\":4}");

        assertThat(inconsistencias.abiertas("2026-I"))
                .contains(new InconsistenciasAbiertas(4, 2, 3));
    }

    @Test
    void dadoUnPeriodoSinDistributivoEnGeneracion_cuandoSePide_entoncesVacio() {
        receptor.responderConsulta(ABIERTAS, 200, "{\"periodo\":\"2026-I\",\"creado\":false}");

        assertThat(inconsistencias.abiertas("2026-I")).isEmpty();
    }

    @Test
    void dadaUnaCuentaIncompletaUn404OUn409_cuandoSePide_entoncesNoEstaDisponible() {
        receptor.responderConsulta(
                ABIERTAS, 200, "{\"periodo\":\"2026-I\",\"creado\":true,\"version\":1}");
        receptor.responderConsulta(ABIERTAS, 404, "{}");
        receptor.responderConsulta(ABIERTAS, 409, "{}");

        for (int vez = 0; vez < 3; vez++) {
            assertThatThrownBy(() -> inconsistencias.abiertas("2026-I"))
                    .isInstanceOf(FuenteNoDisponible.class);
        }
    }
}
