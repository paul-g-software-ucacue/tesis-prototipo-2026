package ec.mdd.roles.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ec.mdd.roles.dominio.Alcance;
import ec.mdd.roles.dominio.Permiso;
import ec.mdd.roles.dominio.Rol;
import ec.mdd.roles.dominio.TipoDePermiso;
import ec.mdd.roles.puertos.entrada.Autorizacion;
import ec.mdd.roles.puertos.entrada.RolDesconocido;
import ec.mdd.roles.puertos.salida.CambioDeRoles;
import ec.mdd.roles.puertos.salida.RegistroDeCambios;
import ec.mdd.roles.puertos.salida.RepositorioAsignacionesDeRol;
import ec.mdd.roles.puertos.salida.RepositorioCarrerasDeCoordinadores;
import ec.mdd.roles.puertos.salida.RepositorioDesignaciones;
import ec.mdd.roles.puertos.salida.RepositorioRoles;
import ec.mdd.roles.puertos.salida.RepositorioUnidadesDeGestores;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Consultar la autorización y dar los roles iniciales (ADR-021, research §8), con Mockito. */
class AutorizacionServiciosTest {

    private static final Instant AHORA = Instant.parse("2026-10-18T15:00:00Z");

    private static final Rol DOCENTE =
            new Rol(
                    "DOCENTE",
                    "Docente",
                    "Consulta su distributivo.",
                    true,
                    List.of(
                            new Permiso("MI_DISTRIBUTIVO", TipoDePermiso.LECTURA, Alcance.PROPIO),
                            new Permiso(
                                    "MI_DISTRIBUTIVO", TipoDePermiso.ESCRITURA, Alcance.PROPIO)));
    private static final Rol RESPONSABLE =
            new Rol(
                    "RESPONSABLE_CONSOLIDACION",
                    "Responsable de consolidación",
                    "Consolida y firma «Elaborado por».",
                    true,
                    List.of(
                            new Permiso("CONSOLIDACION", TipoDePermiso.ESCRITURA, Alcance.TODO),
                            new Permiso("DISTRIBUTIVO", TipoDePermiso.FIRMA, Alcance.TODO)));
    private static final Rol COORDINADOR =
            new Rol(
                    "COORDINADOR_CARRERA",
                    "Coordinador de carrera",
                    "Planifica la oferta.",
                    true,
                    List.of(new Permiso("DOCENTES", TipoDePermiso.LECTURA, Alcance.TODO)));

    private final RepositorioRoles roles = mock(RepositorioRoles.class);
    private final RepositorioAsignacionesDeRol asignaciones =
            mock(RepositorioAsignacionesDeRol.class);
    private final RepositorioDesignaciones designaciones = mock(RepositorioDesignaciones.class);
    private final RepositorioCarrerasDeCoordinadores carreras =
            mock(RepositorioCarrerasDeCoordinadores.class);
    private final RepositorioUnidadesDeGestores unidades =
            mock(RepositorioUnidadesDeGestores.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final Clock reloj = Clock.fixed(AHORA, ZoneOffset.UTC);

    private final ConsultarAutorizacionServicio consultar =
            new ConsultarAutorizacionServicio(
                    roles, asignaciones, designaciones, carreras, unidades);
    private final AsignarRolesInicialesServicio iniciales =
            new AsignarRolesInicialesServicio(
                    roles, asignaciones, registro, new TransaccionDePrueba(), reloj);

    @Test
    void
            dadoUnDocenteDesignadoEnUnPeriodoAbierto_cuandoSeConsulta_entoncesTieneElRolDeResponsable() {
        when(asignaciones.rolesDe("docente.demo")).thenReturn(List.of("DOCENTE"));
        when(designaciones.periodosAbiertosDe("docente.demo")).thenReturn(List.of("2026-2"));
        when(roles.todos()).thenReturn(List.of(COORDINADOR, DOCENTE, RESPONSABLE));

        Autorizacion autorizacion = consultar.consultar("docente.demo");

        assertThat(autorizacion.roles()).containsExactly("DOCENTE", "RESPONSABLE_CONSOLIDACION");
        assertThat(autorizacion.permisos())
                .contains("CONSOLIDACION:ESCRITURA", "DISTRIBUTIVO:FIRMA");
    }

    @Test
    void dadoUnCoordinadorConCarrera_cuandoSeConsulta_entoncesLaTrae() {
        when(asignaciones.rolesDe("coordinacion.demo")).thenReturn(List.of("COORDINADOR_CARRERA"));
        when(roles.todos()).thenReturn(List.of(COORDINADOR));
        when(carreras.de("coordinacion.demo")).thenReturn(Optional.of("DS-01"));

        assertThat(consultar.consultar("coordinacion.demo").carrera()).isEqualTo("DS-01");
    }

    @Test
    void dadoUnGestorConUnidad_cuandoSeConsulta_entoncesLaTrae() {
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("COORDINADOR_CARRERA"));
        when(roles.todos()).thenReturn(List.of(COORDINADOR));
        when(unidades.de("gestion.demo")).thenReturn(Optional.of("G-INV"));

        assertThat(consultar.consultar("gestion.demo").unidad()).isEqualTo("G-INV");
    }

    @Test
    void dadoUnGestorSinUnidad_cuandoSeConsulta_entoncesVieneVacia() {
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("COORDINADOR_CARRERA"));
        when(roles.todos()).thenReturn(List.of(COORDINADOR));

        assertThat(consultar.consultar("gestion.demo").unidad()).isNull();
    }

    @Test
    void dadoUnCoordinadorSinCarrera_cuandoSeConsulta_entoncesVieneVacia() {
        when(asignaciones.rolesDe("coordinacion.demo")).thenReturn(List.of("COORDINADOR_CARRERA"));
        when(roles.todos()).thenReturn(List.of(COORDINADOR));

        assertThat(consultar.consultar("coordinacion.demo").carrera()).isNull();
    }

    @Test
    void dadoUnDocenteConSuUnicoPeriodoCerrado_cuandoSeConsulta_entoncesYaNoTieneElRol() {
        when(asignaciones.rolesDe("docente.demo")).thenReturn(List.of("DOCENTE"));
        when(designaciones.periodosAbiertosDe("docente.demo")).thenReturn(List.of());
        when(roles.todos()).thenReturn(List.of(COORDINADOR, DOCENTE, RESPONSABLE));

        assertThat(consultar.consultar("docente.demo").roles()).containsExactly("DOCENTE");
    }

    @Test
    void dadoElRolAsignadoAMano_cuandoSeConsultaSinDesignaciones_entoncesLoConserva() {
        when(asignaciones.rolesDe("gestion.demo")).thenReturn(List.of("RESPONSABLE_CONSOLIDACION"));
        when(designaciones.periodosAbiertosDe("gestion.demo")).thenReturn(List.of());
        when(roles.todos()).thenReturn(List.of(RESPONSABLE));

        assertThat(consultar.consultar("gestion.demo").roles())
                .containsExactly("RESPONSABLE_CONSOLIDACION");
    }

    @Test
    void dadoUnUsuarioSinRolesPeroDesignado_cuandoSeConsulta_entoncesTieneElRolDeResponsable() {
        when(asignaciones.rolesDe("sin.roles")).thenReturn(List.of());
        when(designaciones.periodosAbiertosDe("sin.roles")).thenReturn(List.of("2026-2"));
        when(roles.todos()).thenReturn(List.of(RESPONSABLE));

        assertThat(consultar.consultar("sin.roles").roles())
                .containsExactly("RESPONSABLE_CONSOLIDACION");
    }

    @Test
    void dadoUnUsuarioConDosRoles_cuandoSeConsulta_entoncesTieneLaUnionDeSusPermisos() {
        when(asignaciones.rolesDe("docente.coordinador.demo"))
                .thenReturn(List.of("COORDINADOR_CARRERA", "DOCENTE"));
        when(roles.todos()).thenReturn(List.of(COORDINADOR, DOCENTE));

        Autorizacion autorizacion = consultar.consultar(" Docente.Coordinador.Demo ");

        assertThat(autorizacion.usuario()).isEqualTo("docente.coordinador.demo");
        assertThat(autorizacion.roles()).containsExactly("COORDINADOR_CARRERA", "DOCENTE");
        assertThat(autorizacion.permisos())
                .containsExactly(
                        "DOCENTES:LECTURA",
                        "MI_DISTRIBUTIVO:ESCRITURA:PROPIO",
                        "MI_DISTRIBUTIVO:LECTURA:PROPIO");
    }

    @Test
    void dadoUnUsuarioSinRoles_cuandoSeConsulta_entoncesNoTieneNada() {
        when(asignaciones.rolesDe("nadie.demo")).thenReturn(List.of());

        Autorizacion autorizacion = consultar.consultar("nadie.demo");

        assertThat(autorizacion.roles()).isEmpty();
        assertThat(autorizacion.permisos()).isEmpty();
    }

    @Test
    void dadoUnUsuarioNuevo_cuandoSePidenSusRolesIniciales_entoncesSeAsignanYSeRegistran() {
        when(roles.todos()).thenReturn(List.of(COORDINADOR, DOCENTE));
        when(asignaciones.inicializar("docente.demo", List.of("DOCENTE"), AHORA)).thenReturn(true);

        assertThat(iniciales.asignar("Docente.Demo", List.of("DOCENTE"))).isTrue();

        ArgumentCaptor<CambioDeRoles> cambio = ArgumentCaptor.forClass(CambioDeRoles.class);
        verify(registro).registrar(cambio.capture());
        assertThat(cambio.getValue().accion()).isEqualTo(CambioDeRoles.Accion.INICIALIZAR);
        assertThat(cambio.getValue().usuario()).isEqualTo("sistema");
        assertThat(cambio.getValue().momento()).isEqualTo(AHORA);
        assertThat(cambio.getValue().detalle())
                .isEqualTo(Map.of("usuario", "docente.demo", "roles", List.of("DOCENTE")));
        assertThat(cambio.getValue().anterior()).isEmpty();
        assertThat(cambio.getValue().nuevo()).isEqualTo(Map.of("roles", List.of("DOCENTE")));
    }

    @Test
    void dadoUnUsuarioYaInicializado_cuandoSePidenSusRolesIniciales_entoncesNoHaceNada() {
        when(roles.todos()).thenReturn(List.of(DOCENTE));
        when(asignaciones.inicializar("docente.demo", List.of("DOCENTE"), AHORA)).thenReturn(false);

        assertThat(iniciales.asignar("docente.demo", List.of("DOCENTE"))).isFalse();

        verify(registro, never()).registrar(any());
    }

    @Test
    void dadoUnRolQueNoExiste_cuandoSePidenLosRolesIniciales_entoncesFallaYDiceCual() {
        when(roles.todos()).thenReturn(List.of(DOCENTE));

        assertThatThrownBy(() -> iniciales.asignar("docente.demo", List.of("DOCENTE", "BRUJO")))
                .isInstanceOf(RolDesconocido.class)
                .hasMessageContaining("BRUJO")
                .hasMessageNotContaining("DOCENTE,");
        verify(asignaciones, never()).inicializar(anyString(), anyCollection(), any());
    }
}
