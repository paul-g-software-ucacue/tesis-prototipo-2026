package ec.mdd.usuarios.adaptadores.salida;

import static org.assertj.core.api.Assertions.assertThat;

import ec.mdd.roles.puertos.entrada.Autorizacion;
import ec.mdd.usuarios.puertos.salida.AutorizacionDeUsuario;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Lo que Usuarios toma de la autorización de Roles para el token (D-64, D-124). */
class AutorizacionDesdeRolesTest {

    @Test
    void dadoUnGestorConUnidad_cuandoSeConsulta_entoncesTraeSuUnidad() {
        AutorizacionDesdeRoles adaptador =
                new AutorizacionDesdeRoles(
                        usuario ->
                                new Autorizacion(
                                        usuario,
                                        List.of("GESTOR_UNIDAD"),
                                        List.of("PROYECTOS:LECTURA:PROPIO"),
                                        null,
                                        "G-INV"),
                        (usuario, roles) -> true);

        AutorizacionDeUsuario autorizacion = adaptador.consultar("gestion.demo");

        assertThat(autorizacion.unidad()).isEqualTo("G-INV");
        assertThat(autorizacion.carrera()).isNull();
        assertThat(autorizacion.permisos()).containsExactly("PROYECTOS:LECTURA:PROPIO");
    }

    @Test
    void dadoUnCoordinadorConCarrera_cuandoSeConsulta_entoncesTraeSuCarreraSinUnidad() {
        AutorizacionDesdeRoles adaptador =
                new AutorizacionDesdeRoles(
                        usuario ->
                                new Autorizacion(
                                        usuario,
                                        List.of("COORDINADOR_CARRERA"),
                                        List.of("OFERTA:LECTURA:PROPIO"),
                                        "DS-01",
                                        null),
                        (usuario, roles) -> true);

        AutorizacionDeUsuario autorizacion = adaptador.consultar("coordinacion.demo");

        assertThat(autorizacion.carrera()).isEqualTo("DS-01");
        assertThat(autorizacion.unidad()).isNull();
    }
}
