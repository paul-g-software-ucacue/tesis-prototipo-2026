package ec.mdd.reporting.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.mdd.plataforma.eventos.ProcesoSinRespuesta;
import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.DocenteSinDistributivo;
import ec.mdd.reporting.dominio.Formato;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.ReporteIndividual;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.entrada.ConsultarReportes;
import ec.mdd.reporting.puertos.entrada.DescargarReporte;
import ec.mdd.reporting.puertos.entrada.DescargarReporte.ArchivoDelReporte;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * «Mi distributivo» (F21-H01, RF-51, D-122): el reporte individual del docente de la cuenta, con su
 * identificación de Usuarios, nunca de otro.
 */
class ConsultarMiDistributivoServicioTest {

    private static final String DOCENTE = "docente.demo";
    private static final String CEDULA = "0109990341";

    private final ConsultarReportes reportes = mock(ConsultarReportes.class);
    private final DescargarReporte descargas = mock(DescargarReporte.class);
    private final IdentificacionDeCuentas cuentas = mock(IdentificacionDeCuentas.class);
    private final ConsultarMiDistributivoServicio servicio =
            new ConsultarMiDistributivoServicio(reportes, descargas, cuentas);

    @Test
    void dadaLaCuentaDelDocente_cuandoPideSuDistributivo_entoncesEsSuReporteIndividual() {
        ReporteIndividual reporte = mock(ReporteIndividual.class);
        when(cuentas.de(DOCENTE)).thenReturn(Optional.of(CEDULA));
        when(reportes.reporte("2026-I", CEDULA, DOCENTE)).thenReturn(reporte);

        assertThat(servicio.miDistributivo("2026-I", DOCENTE)).isSameAs(reporte);
    }

    @Test
    void dadaUnaCuentaSinDocente_cuandoPide_entoncesCuentaSinDocenteSinLeerNadaMas() {
        when(cuentas.de("docente.coordinador.demo")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.miDistributivo("2026-I", "docente.coordinador.demo"))
                .isInstanceOf(CuentaSinDocente.class);
        assertThatThrownBy(
                        () -> servicio.descargar("2026-I", Formato.CSV, "docente.coordinador.demo"))
                .isInstanceOf(CuentaSinDocente.class);
        verify(reportes, never()).reporte(anyString(), anyString(), anyString());
        verify(descargas, never()).descargar(anyString(), anyString(), any(), anyString());
    }

    @Test
    void dadoQueUsuariosNoResponde_cuandoPide_entoncesElErrorDelProceso() {
        when(cuentas.de(DOCENTE)).thenThrow(new ProcesoSinRespuesta());

        assertThatThrownBy(() -> servicio.miDistributivo("2026-I", DOCENTE))
                .isInstanceOf(ProcesoSinRespuesta.class);
    }

    @Test
    void dadosLosErroresDelReporte_cuandoPide_entoncesSePropagan() {
        when(cuentas.de(DOCENTE)).thenReturn(Optional.of(CEDULA));
        when(reportes.reporte("2027-I", CEDULA, DOCENTE)).thenThrow(new SinPublicacion("2027-I"));
        when(reportes.reporte("2026-I", CEDULA, DOCENTE))
                .thenThrow(new DocenteSinDistributivo("2026-I", 1));

        assertThatThrownBy(() -> servicio.miDistributivo("2027-I", DOCENTE))
                .isInstanceOf(SinPublicacion.class);
        assertThatThrownBy(() -> servicio.miDistributivo("2026-I", DOCENTE))
                .isInstanceOf(DocenteSinDistributivo.class);
    }

    @Test
    void dadasLasPublicaciones_cuandoSePiden_entoncesLasDeLosReportes() {
        List<Publicacion> publicaciones =
                List.of(
                        new Publicacion(
                                "2026-I", 1, "a".repeat(64), Instant.EPOCH, "secretaria", false));
        when(reportes.publicaciones()).thenReturn(publicaciones);

        assertThat(servicio.publicaciones()).isEqualTo(publicaciones);
    }

    // US2 (T014): la descarga, con la identificación de la cuenta.
    @Test
    void dadaLaCuentaDelDocente_cuandoDescarga_entoncesEsLaDescargaDeSuReporte() {
        ArchivoDelReporte archivo = new ArchivoDelReporte(new byte[] {1}, Formato.CSV, "r.csv");
        when(cuentas.de(DOCENTE)).thenReturn(Optional.of(CEDULA));
        when(descargas.descargar("2026-I", CEDULA, Formato.CSV, DOCENTE)).thenReturn(archivo);

        assertThat(servicio.descargar("2026-I", Formato.CSV, DOCENTE)).isSameAs(archivo);
    }
}
