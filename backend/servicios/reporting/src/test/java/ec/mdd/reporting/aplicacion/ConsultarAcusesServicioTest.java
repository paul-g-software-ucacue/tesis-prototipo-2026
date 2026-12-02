package ec.mdd.reporting.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.dominio.ContenidoDelDocente;
import ec.mdd.reporting.dominio.ContenidoInconsistente;
import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.Dedicacion;
import ec.mdd.reporting.dominio.DocenteSinDistributivo;
import ec.mdd.reporting.dominio.DocentesDeLaVersion;
import ec.mdd.reporting.dominio.EstadoDelAcuse;
import ec.mdd.reporting.dominio.HorasPorComponente;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.SeguimientoDeAcuses;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.salida.Acuses;
import ec.mdd.reporting.puertos.salida.ContenidoDeLaVersion;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import ec.mdd.reporting.puertos.salida.PublicacionesDelDistributivo;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** El estado del acuse del docente y el seguimiento (F21-H02, D-123): solo leen. */
class ConsultarAcusesServicioTest {

    private static final String DOCENTE = "docente.demo";
    private static final String CEDULA = "0109990341";
    private static final String HASH = "f".repeat(64);
    private static final Instant AHORA = Instant.parse("2026-12-01T15:00:00Z");
    private static final Publicacion VERSION_1 =
            new Publicacion("2026-I", 1, HASH, AHORA, "secretaria.demo", false);
    private static final Publicacion VERSION_2 =
            new Publicacion("2026-I", 2, HASH, AHORA.plusSeconds(86_400), "secretaria.demo", false);

    private final IdentificacionDeCuentas cuentas = mock(IdentificacionDeCuentas.class);
    private final PublicacionesDelDistributivo publicaciones =
            mock(PublicacionesDelDistributivo.class);
    private final ContenidoDeLaVersion contenido = mock(ContenidoDeLaVersion.class);
    private final Acuses acuses = mock(Acuses.class);
    private final ConsultarAcusesServicio servicio =
            new ConsultarAcusesServicio(cuentas, publicaciones, contenido, acuses);

    private void conCarga(Publicacion publicacion) {
        when(cuentas.de(DOCENTE)).thenReturn(Optional.of(CEDULA));
        when(publicaciones.vigentes()).thenReturn(List.of(publicacion));
        when(contenido.contenido("2026-I", publicacion.version(), CEDULA))
                .thenReturn(Optional.of(mock(ContenidoDelDocente.class)));
    }

    @Test
    void dadoSinAcuse_cuandoConsultaElSuyo_entoncesPendienteDeLaVersionVigente() {
        conCarga(VERSION_1);
        when(acuses.delDocente("2026-I", CEDULA)).thenReturn(List.of());

        EstadoDelAcuse estado = servicio.mio("2026-I", DOCENTE);

        assertThat(estado.publicacion()).isEqualTo(VERSION_1);
        assertThat(estado.acuse()).isEmpty();
        assertThat(estado.anterior()).isEmpty();
    }

    @Test
    void dadoElAcuseDeLa1ConLa2Vigente_cuandoConsultaElSuyo_entoncesPendienteConLaAnterior() {
        conCarga(VERSION_2);
        Acuse dela1 = Acuse.de(VERSION_1, CEDULA, DOCENTE, AHORA);
        when(acuses.delDocente("2026-I", CEDULA)).thenReturn(List.of(dela1));

        EstadoDelAcuse estado = servicio.mio("2026-I", DOCENTE);

        assertThat(estado.acuse()).isEmpty();
        assertThat(estado.anterior()).contains(dela1);
    }

    @Test
    void dadoElAcuseDeLaVigente_cuandoConsultaElSuyo_entoncesRegistradoSinAnterior() {
        conCarga(VERSION_2);
        Acuse dela1 = Acuse.de(VERSION_1, CEDULA, DOCENTE, AHORA);
        Acuse dela2 = Acuse.de(VERSION_2, CEDULA, DOCENTE, AHORA.plusSeconds(90_000));
        when(acuses.delDocente("2026-I", CEDULA)).thenReturn(List.of(dela2, dela1));

        EstadoDelAcuse estado = servicio.mio("2026-I", DOCENTE);

        assertThat(estado.acuse()).contains(dela2);
        assertThat(estado.anterior()).isEmpty();
    }

    @Test
    void dadosLosErroresDeMiDistributivo_cuandoConsultaElSuyo_entoncesLosMismos() {
        when(cuentas.de("sin.docente")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.mio("2026-I", "sin.docente"))
                .isInstanceOf(CuentaSinDocente.class);

        conCarga(VERSION_1);
        when(contenido.contenido("2026-I", 1, CEDULA)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> servicio.mio("2027-I", DOCENTE))
                .isInstanceOf(SinPublicacion.class);
        assertThatThrownBy(() -> servicio.mio("2026-I", DOCENTE))
                .isInstanceOf(DocenteSinDistributivo.class);
    }

    @Test
    void dadasLasPublicaciones_cuandoSeListan_entoncesLaMasRecientePrimero() {
        Publicacion otra =
                new Publicacion("2025-II", 1, HASH, AHORA.minusSeconds(86_400), "s", false);
        when(publicaciones.vigentes()).thenReturn(List.of(otra, VERSION_1));

        assertThat(servicio.publicaciones()).containsExactly(VERSION_1, otra);
    }

    @Test
    void dadaLaVersionVigente_cuandoSePideElSeguimiento_entoncesSusDocentesConSusAcuses() {
        when(publicaciones.vigentes()).thenReturn(List.of(VERSION_1));
        when(contenido.docentes("2026-I", 1))
                .thenReturn(
                        Optional.of(
                                new DocentesDeLaVersion(
                                        HASH,
                                        List.of(
                                                new DocentesDeLaVersion.Docente(
                                                        CEDULA,
                                                        "AGUIRRE TAPIA ANDREA VERONICA",
                                                        Dedicacion.TC,
                                                        HorasPorComponente.NINGUNA),
                                                new DocentesDeLaVersion.Docente(
                                                        "0109990010",
                                                        "BRAVO",
                                                        Dedicacion.MT,
                                                        HorasPorComponente.NINGUNA)))));
        when(acuses.delPeriodo("2026-I"))
                .thenReturn(List.of(Acuse.de(VERSION_1, CEDULA, DOCENTE, AHORA)));

        SeguimientoDeAcuses seguimiento = servicio.seguimiento("2026-I");

        assertThat(seguimiento.total()).isEqualTo(2);
        assertThat(seguimiento.acusados()).isEqualTo(1);
        verifyNoInteractions(cuentas);
    }

    @Test
    void dadoSinPublicacionOSinContenido_cuandoSePideElSeguimiento_entoncesSuError() {
        when(publicaciones.vigentes()).thenReturn(List.of(VERSION_1));
        when(contenido.docentes("2026-I", 1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.seguimiento("2027-I")).isInstanceOf(SinPublicacion.class);
        assertThatThrownBy(() -> servicio.seguimiento("2026-I"))
                .isInstanceOf(ContenidoInconsistente.class);
    }
}
