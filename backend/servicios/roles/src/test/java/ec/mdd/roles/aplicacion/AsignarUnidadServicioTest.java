package ec.mdd.roles.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.mdd.roles.puertos.entrada.UnidadSinRol;
import ec.mdd.roles.puertos.entrada.UsuarioSinUnidad;
import ec.mdd.roles.puertos.salida.CambioDeRoles;
import ec.mdd.roles.puertos.salida.RegistroDeCambios;
import ec.mdd.roles.puertos.salida.RepositorioAsignacionesDeRol;
import ec.mdd.roles.puertos.salida.RepositorioUnidadesDeGestores;
import ec.mdd.roles.puertos.salida.Transaccion;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Indicar y quitar la unidad de un gestor (F08-H01, D-64), con Mockito. */
class AsignarUnidadServicioTest {

    private static final Instant AHORA = Instant.parse("2026-10-31T15:00:00Z");

    private final RepositorioUnidadesDeGestores unidades =
            mock(RepositorioUnidadesDeGestores.class);
    private final RepositorioAsignacionesDeRol asignaciones =
            mock(RepositorioAsignacionesDeRol.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final Transaccion transaccion =
            new Transaccion() {
                @Override
                public <T> T ejecutar(Supplier<T> trabajo) {
                    return trabajo.get();
                }
            };
    private final AsignarUnidadServicio servicio =
            new AsignarUnidadServicio(
                    unidades,
                    asignaciones,
                    registro,
                    transaccion,
                    Clock.fixed(AHORA, ZoneOffset.UTC));

    @Test
    void dadoUnGestor_cuandoSeIndicaSuUnidad_entoncesSeGuardaYSeRegistra() {
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("GESTOR_UNIDAD"));

        servicio.indicar("gestion.demo", "G-INV", "admin.demo");

        verify(unidades).guardar("gestion.demo", "G-INV", "admin.demo", AHORA);
        CambioDeRoles cambio = registrado();
        assertThat(cambio.accion()).isEqualTo(CambioDeRoles.Accion.INDICAR_UNIDAD);
        assertThat(cambio.usuario()).isEqualTo("admin.demo");
        assertThat(cambio.detalle())
                .isEqualTo(Map.of("usuario", "gestion.demo", "unidad", "G-INV"));
        assertThat(cambio.anterior()).isEmpty();
        assertThat(cambio.nuevo()).isEqualTo(Map.of("unidad", "G-INV"));
    }

    @Test
    void dadoUnGestorConOtraUnidad_cuandoSeIndica_entoncesRegistraLaAnterior() {
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("GESTOR_UNIDAD"));
        when(unidades.de("gestion.demo")).thenReturn(Optional.of("G-VIN"));

        servicio.indicar("gestion.demo", "G-INV", "admin.demo");

        assertThat(registrado().anterior()).isEqualTo(Map.of("unidad", "G-VIN"));
    }

    @Test
    void dadoUnGestorConLaMismaUnidad_cuandoSeIndica_entoncesNoGuardaNiRegistra() {
        // D-94: indicar la unidad que ya tiene no es un cambio.
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("GESTOR_UNIDAD"));
        when(unidades.de("gestion.demo")).thenReturn(Optional.of("G-INV"));

        servicio.indicar("gestion.demo", "G-INV", "admin.demo");

        verify(unidades, never()).guardar(any(), any(), any(), any());
        verify(registro, never()).registrar(any());
    }

    @Test
    void dadoUnUsuarioConMayusculas_cuandoSeIndicaSuUnidad_entoncesSeNormaliza() {
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("GESTOR_UNIDAD"));

        servicio.indicar(" Gestion.Demo ", "G-INV", "admin.demo");

        verify(unidades).guardar("gestion.demo", "G-INV", "admin.demo", AHORA);
    }

    @Test
    void dadoQuienNoTieneElRol_cuandoSeIndicaSuUnidad_entoncesUnidadSinRolSinGuardar() {
        when(asignaciones.rolesDe("docente.demo")).thenReturn(List.of("DOCENTE"));

        assertThatThrownBy(() -> servicio.indicar("docente.demo", "G-INV", "admin.demo"))
                .isInstanceOf(UnidadSinRol.class);
        verify(unidades, never()).guardar(anyString(), anyString(), anyString(), any());
        verify(registro, never()).registrar(any());
    }

    @Test
    void dadoUnGestorConUnidad_cuandoSeQuita_entoncesSeBorraYSeRegistra() {
        when(unidades.de("gestion.demo")).thenReturn(Optional.of("G-INV"));
        when(unidades.quitar("gestion.demo")).thenReturn(true);

        servicio.quitar("gestion.demo", "admin.demo");

        CambioDeRoles cambio = registrado();
        assertThat(cambio.accion()).isEqualTo(CambioDeRoles.Accion.QUITAR_UNIDAD);
        assertThat(cambio.anterior()).isEqualTo(Map.of("unidad", "G-INV"));
        assertThat(cambio.nuevo()).isEmpty();
    }

    @Test
    void dadoQuienNoTieneUnidad_cuandoSeQuita_entoncesUsuarioSinUnidad() {
        assertThatThrownBy(() -> servicio.quitar("gestion.demo", "admin.demo"))
                .isInstanceOf(UsuarioSinUnidad.class);
        verify(registro, never()).registrar(any());
    }

    @Test
    void dadasLasUnidades_cuandoSeListan_entoncesVienenDelRepositorio() {
        when(unidades.todas()).thenReturn(Map.of("gestion.demo", "G-INV"));

        assertThat(servicio.unidades()).containsEntry("gestion.demo", "G-INV");
    }

    private CambioDeRoles registrado() {
        ArgumentCaptor<CambioDeRoles> cambio = ArgumentCaptor.forClass(CambioDeRoles.class);
        verify(registro).registrar(cambio.capture());
        return cambio.getValue();
    }
}
