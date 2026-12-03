package ec.mdd.roles.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;

import ec.mdd.plataforma.errores.nucleo.EntradaCatalogo;
import ec.mdd.plataforma.pruebas.VerificadorDeCatalogo;
import ec.mdd.roles.dominio.NombreRepetido;
import ec.mdd.roles.dominio.RolAsignado;
import ec.mdd.roles.dominio.RolPredefinido;
import ec.mdd.roles.dominio.SinAdministrador;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Los errores de Roles coinciden con contratos/comun/errores.md (ADR-016). */
class ErroresRolesTest {

    @Test
    void dadoElCatalogoDeRoles_cuandoSeComparaConElDocumentado_entoncesCoincide() {
        VerificadorDeCatalogo.verificar(new ErroresRoles());
    }

    @Test
    void dadoLasReglasDeLaAdministracion_cuandoSeBuscanSusEntradas_entoncesSonLosCuatro409() {
        assertThat(new ErroresRoles().entradas())
                .extracting(EntradaCatalogo::excepcion, entrada -> entrada.definicion().codigo())
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(
                                NombreRepetido.class, "ROLES_NOMBRE_REPETIDO"),
                        org.assertj.core.groups.Tuple.tuple(
                                RolPredefinido.class, "ROLES_ROL_PREDEFINIDO"),
                        org.assertj.core.groups.Tuple.tuple(
                                RolAsignado.class, "ROLES_ROL_ASIGNADO"),
                        org.assertj.core.groups.Tuple.tuple(
                                SinAdministrador.class, "ROLES_SIN_ADMINISTRADOR"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.dominio.PeriodoCerrado.class, "ROLES_PERIODO_CERRADO"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.puertos.entrada.CarreraSinRol.class,
                                "ROLES_CARRERA_SIN_ROL"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.puertos.entrada.UsuarioSinCarrera.class,
                                "ROLES_USUARIO_SIN_CARRERA"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.puertos.entrada.UnidadSinRol.class,
                                "ROLES_UNIDAD_SIN_ROL"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.puertos.entrada.UsuarioSinUnidad.class,
                                "ROLES_USUARIO_SIN_UNIDAD"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.puertos.entrada.SinResponsable.class,
                                "ROLES_SIN_RESPONSABLE"),
                        org.assertj.core.groups.Tuple.tuple(
                                ec.mdd.roles.aplicacion.EventoNoReconocido.class,
                                "COMUN_EVENTO_NO_RECONOCIDO"));
        assertThat(new ErroresRoles().entradas())
                .filteredOn(entrada -> entrada.definicion().codigo().startsWith("ROLES_"))
                .filteredOn(
                        entrada ->
                                !List.of(
                                                "ROLES_USUARIO_SIN_CARRERA",
                                                "ROLES_USUARIO_SIN_UNIDAD",
                                                "ROLES_SIN_RESPONSABLE")
                                        .contains(entrada.definicion().codigo()))
                .allMatch(entrada -> entrada.definicion().estado() == 409);
    }
}
