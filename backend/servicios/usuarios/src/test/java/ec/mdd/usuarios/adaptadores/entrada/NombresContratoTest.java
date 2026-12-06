package ec.mdd.usuarios.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import ec.mdd.usuarios.aplicacion.ConsultarNombresServicio;
import ec.mdd.usuarios.dominio.Usuario;
import ec.mdd.usuarios.puertos.entrada.ConsultarNombres;
import ec.mdd.usuarios.puertos.salida.RepositorioUsuarios;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Los nombres de varias cuentas, solo entre procesos (D-132): la cuenta y el nombre, sin la
 * identificación; las que no existen no vienen; de 1 a 200 cuentas.
 */
@WebMvcTest(NombresControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({NombresContratoTest.Dobles.class, ErroresUsuarios.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class NombresContratoTest {

    private static final Map<String, Usuario> CUENTAS =
            Map.of(
                    "vicerrectorado.demo",
                    new Usuario(
                            "vicerrectorado.demo",
                            "Vicerrectorado (demo)",
                            "hash",
                            true,
                            Optional.of("0109990028")),
                    "coordinacion.demo",
                    new Usuario("coordinacion.demo", "Coordinación (demo)", "hash", false));

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("usuarios");

    @Autowired private MockMvc mvc;

    @Test
    void dadasCuentasQueExistenYUnaQueNo_cuandoLasPideUnProceso_entoncesDaSoloLasQueExisten()
            throws Exception {
        MvcResult resultado =
                mvc.perform(
                                nombres("coordinacion.demo", "nadie.demo", "Vicerrectorado.Demo")
                                        .with(deProceso()))
                        .andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "[{\"usuario\":\"coordinacion.demo\",\"nombre\":\"Coordinación (demo)\"},"
                                + "{\"usuario\":\"Vicerrectorado.Demo\","
                                + "\"nombre\":\"Vicerrectorado (demo)\"}]")
                .doesNotContain("0109990028");
        contrato.validar(resultado);
    }

    @Test
    void dadasNingunaOMasDe200Cuentas_cuandoLasPideUnProceso_entonces400() throws Exception {
        String[] demasiadas =
                IntStream.rangeClosed(1, 201).mapToObj(i -> "cuenta" + i).toArray(String[]::new);
        for (MockHttpServletRequestBuilder pedido :
                List.of(
                        get("/interno/usuarios/nombres"),
                        nombres(demasiadas),
                        nombres("x".repeat(65)))) {
            MvcResult resultado = mvc.perform(pedido.with(deProceso())).andReturn();

            assertThat(resultado.getResponse().getStatus()).isEqualTo(400);
            assertThat(resultado.getResponse().getContentAsString())
                    .contains("COMUN_SOLICITUD_INVALIDA");
        }
    }

    @Test
    void dadoUnTokenDeUsuario_cuandoPideNombres_entonces403() throws Exception {
        MvcResult resultado =
                mvc.perform(
                                nombres("vicerrectorado.demo")
                                        .with(
                                                jwt().jwt(
                                                                token ->
                                                                        token.subject(
                                                                                "vicerrectorado.demo"))
                                                        .authorities(
                                                                new SimpleGrantedAuthority(
                                                                        "ROLE_VICERRECTOR"))))
                        .andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        assertThat(resultado.getResponse().getContentAsString()).doesNotContain("Vicerrectorado");
    }

    private static MockHttpServletRequestBuilder nombres(String... usuarios) {
        return get("/interno/usuarios/nombres").queryParam("usuario", usuarios);
    }

    private static JwtRequestPostProcessor deProceso() {
        return jwt().jwt(token -> token.subject("proceso:salida"))
                .authorities(new SimpleGrantedAuthority("ROLE_PROCESO"));
    }

    @TestConfiguration
    static class Dobles {

        @Bean
        ConsultarNombres consultarNombres() {
            return new ConsultarNombresServicio(
                    new RepositorioUsuarios() {
                        @Override
                        public Optional<Usuario> buscarPorNombre(String nombreUsuario) {
                            return Optional.ofNullable(CUENTAS.get(nombreUsuario));
                        }

                        @Override
                        public Optional<Usuario> buscarPorIdentificacion(String identificacion) {
                            throw new UnsupportedOperationException();
                        }

                        @Override
                        public List<Usuario> todos() {
                            throw new UnsupportedOperationException();
                        }

                        @Override
                        public void guardar(Usuario usuario) {
                            throw new UnsupportedOperationException();
                        }

                        @Override
                        public void actualizar(Usuario usuario) {
                            throw new UnsupportedOperationException();
                        }
                    });
        }
    }
}
