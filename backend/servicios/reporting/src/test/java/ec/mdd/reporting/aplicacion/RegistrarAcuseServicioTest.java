package ec.mdd.reporting.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ec.mdd.plataforma.eventos.ProcesoConError;
import ec.mdd.plataforma.eventos.ProcesoSinRespuesta;
import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.dominio.AcuseYaRegistrado;
import ec.mdd.reporting.dominio.ContenidoDelDocente;
import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.DocenteSinDistributivo;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.salida.Acuses;
import ec.mdd.reporting.puertos.salida.ContenidoDeLaVersion;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import ec.mdd.reporting.puertos.salida.PublicacionesDelDistributivo;
import ec.mdd.reporting.puertos.salida.RegistroEnBitacora;
import ec.mdd.reporting.puertos.salida.Transaccion;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * El acuse de recibo (F21-H02, RF-51, D-123): el docente de la cuenta, la versión publicada
 * vigente, una sola vez, con su entrada en la bitácora en la misma transacción.
 */
class RegistrarAcuseServicioTest {

    private static final String DOCENTE = "docente.demo";
    private static final String CEDULA = "0109990341";
    private static final String HASH = "e".repeat(64);
    private static final Instant AHORA = Instant.parse("2026-12-01T15:00:00Z");
    private static final Publicacion VERSION_1 =
            new Publicacion("2026-I", 1, HASH, AHORA, "secretaria.demo", false);

    private final IdentificacionDeCuentas cuentas = mock(IdentificacionDeCuentas.class);
    private final PublicacionesDelDistributivo publicaciones =
            mock(PublicacionesDelDistributivo.class);
    private final ContenidoDeLaVersion contenido = mock(ContenidoDeLaVersion.class);
    private final Acuses acuses = mock(Acuses.class);
    private final RegistroEnBitacora registro = mock(RegistroEnBitacora.class);
    private final Transaccion transaccion = new EnTransaccion();
    private final RegistrarAcuseServicio servicio =
            new RegistrarAcuseServicio(
                    cuentas,
                    publicaciones,
                    contenido,
                    acuses,
                    registro,
                    transaccion,
                    Clock.fixed(AHORA, ZoneOffset.UTC));

    /** La transacción de la prueba: cuenta cuántas veces se abrió. */
    private static final class EnTransaccion implements Transaccion {
        private int abiertas;

        @Override
        public <T> T ejecutar(Supplier<T> trabajo) {
            abiertas++;
            return trabajo.get();
        }
    }

    private void conCarga(Publicacion publicacion) {
        when(cuentas.de(DOCENTE)).thenReturn(Optional.of(CEDULA));
        when(publicaciones.vigentes()).thenReturn(List.of(publicacion));
        when(contenido.contenido("2026-I", publicacion.version(), CEDULA))
                .thenReturn(Optional.of(mock(ContenidoDelDocente.class)));
    }

    @Test
    void dadoElDocenteConCarga_cuandoAcusa_entoncesSeGuardaConLaVersionVigenteYSuEntrada() {
        conCarga(VERSION_1);
        when(acuses.guardarSiNoExiste(any())).thenReturn(Optional.empty());

        Acuse acuse = servicio.registrar("2026-I", DOCENTE);

        assertThat(acuse.periodo()).isEqualTo("2026-I");
        assertThat(acuse.version()).isEqualTo(1);
        assertThat(acuse.hashVersion()).isEqualTo(HASH);
        assertThat(acuse.identificacion()).isEqualTo(CEDULA);
        assertThat(acuse.usuario()).isEqualTo(DOCENTE);
        assertThat(acuse.registradoEn()).isEqualTo(AHORA);
        verify(acuses).guardarSiNoExiste(acuse);
        verify(registro).registrar(acuse);
        assertThat(((EnTransaccion) transaccion).abiertas).isEqualTo(1);
    }

    @Test
    void dadoUnAcuseYaRegistrado_cuandoAcusaOtraVez_entoncesAcuseYaRegistradoSinEntrada() {
        conCarga(VERSION_1);
        Acuse existente = Acuse.de(VERSION_1, CEDULA, DOCENTE, AHORA.minusSeconds(3600));
        when(acuses.guardarSiNoExiste(any())).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> servicio.registrar("2026-I", DOCENTE))
                .isInstanceOfSatisfying(
                        AcuseYaRegistrado.class,
                        rechazo -> assertThat(rechazo.acuse()).isEqualTo(existente));
        verify(registro, never()).registrar(any(Acuse.class));
    }

    @Test
    void dadaUnaCuentaSinDocente_cuandoAcusa_entoncesCuentaSinDocenteSinLeerNiGuardarNada() {
        when(cuentas.de("docente.coordinador.demo")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrar("2026-I", "docente.coordinador.demo"))
                .isInstanceOf(CuentaSinDocente.class);
        verifyNoInteractions(publicaciones, contenido, acuses, registro);
    }

    @Test
    void dadoUnPeriodoSinPublicacionOSinCarga_cuandoAcusa_entoncesSuErrorSinGuardarNada() {
        conCarga(VERSION_1);
        when(contenido.contenido("2026-I", 1, CEDULA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.registrar("2027-I", DOCENTE))
                .isInstanceOf(SinPublicacion.class);
        assertThatThrownBy(() -> servicio.registrar("2026-I", DOCENTE))
                .isInstanceOf(DocenteSinDistributivo.class);
        verifyNoInteractions(acuses, registro);
    }

    @Test
    void dadaUnaReformaEnCurso_cuandoAcusa_entoncesEsDeLaVersionVigenteSinBloquearse() {
        conCarga(new Publicacion("2026-I", 1, HASH, AHORA, "secretaria.demo", true));
        when(acuses.guardarSiNoExiste(any())).thenReturn(Optional.empty());

        assertThat(servicio.registrar("2026-I", DOCENTE).version()).isEqualTo(1);
    }

    @Test
    void dadaLaVersion2PublicadaYElAcuseDeLa1_cuandoAcusa_entoncesSeGuardaElDeLa2() {
        conCarga(new Publicacion("2026-I", 2, HASH, AHORA, "secretaria.demo", false));
        when(acuses.guardarSiNoExiste(any())).thenReturn(Optional.empty());

        assertThat(servicio.registrar("2026-I", DOCENTE).version()).isEqualTo(2);
    }

    @Test
    void dadoQueUnProcesoNoResponde_cuandoAcusa_entoncesSuErrorSinGuardarNiRegistrar() {
        when(cuentas.de(DOCENTE)).thenThrow(new ProcesoSinRespuesta());
        assertThatThrownBy(() -> servicio.registrar("2026-I", DOCENTE))
                .isInstanceOf(ProcesoSinRespuesta.class);

        when(cuentas.de("otra.cuenta")).thenReturn(Optional.of(CEDULA));
        when(publicaciones.vigentes()).thenThrow(new ProcesoConError("Aprobación respondió 500"));
        assertThatThrownBy(() -> servicio.registrar("2026-I", "otra.cuenta"))
                .isInstanceOf(ProcesoConError.class);

        verify(contenido, never()).contenido(anyString(), anyInt(), anyString());
        verifyNoInteractions(acuses, registro);
    }
}
