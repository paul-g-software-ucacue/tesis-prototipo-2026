package ec.mdd.validacionocs.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.eventos.ErroresEntreProcesos;
import ec.mdd.plataforma.pruebas.VerificadorDePermisos;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import ec.mdd.validacionocs.aplicacion.FlujoDelDistributivoServicio;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * La prueba de autorización por operación (RNF-SEG-03): sin el permiso que declara el contrato,
 * cada operación responde 403, y con él pasa (FR-021, FR-022).
 */
@WebMvcTest({ConfiguracionControlador.class, FlujoControlador.class})
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({
    ConfiguracionContratoTest.Dobles.class,
    PermisosValidacionocsTest.FlujoFijo.class,
    ErroresValidacionocs.class,
    ErroresEntreProcesos.class
})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class PermisosValidacionocsTest {

    private final VerificadorDePermisos verificador = VerificadorDePermisos.para("validacionocs");

    @Autowired private MockMvc mvc;

    @Autowired private JwtAuthenticationConverter conversor;

    @Test
    void dadoElContrato_cuandoSeVerificaCadaOperacion_entoncesExigeSuPermiso() {
        assertThat(verificador.operaciones())
                .extracting(VerificadorDePermisos.OperacionProtegida::toString)
                // F18-H02: iniciar la reforma, con DISTRIBUTIVO:APROBACION (D-113). F11-H02:
                // devolver
                // desde la revisión, con el mismo permiso (D-129).
                .hasSize(13)
                .anySatisfy(
                        operacion ->
                                assertThat(operacion)
                                        .contains("/devolucion-de-revision")
                                        .contains("DISTRIBUTIVO:APROBACION"))
                .anySatisfy(
                        operacion ->
                                assertThat(operacion)
                                        .contains("/reforma")
                                        .contains("DISTRIBUTIVO:APROBACION"))
                .anySatisfy(operacion -> assertThat(operacion).contains("FLUJO_FIRMAS:LECTURA"))
                .anySatisfy(operacion -> assertThat(operacion).contains("FLUJO_FIRMAS:ESCRITURA"))
                .anySatisfy(operacion -> assertThat(operacion).contains("PROYECTOS:LECTURA"))
                .anySatisfy(operacion -> assertThat(operacion).contains("OFERTA:APROBACION"))
                .anySatisfy(operacion -> assertThat(operacion).contains("CONSOLIDACION:APROBACION"))
                .anySatisfy(operacion -> assertThat(operacion).contains("DISTRIBUTIVO:APROBACION"))
                // F15-H01: registrar y descargar la resolución (D-16, D-107).
                .anySatisfy(operacion -> assertThat(operacion).contains("RESOLUCION_OCS:ESCRITURA"))
                .anySatisfy(operacion -> assertThat(operacion).contains("RESOLUCION_OCS:LECTURA"))
                // F18-H01: publicar (D-16, D-111).
                .anySatisfy(operacion -> assertThat(operacion).contains("PUBLICACION:APROBACION"));

        verificador.verificar(mvc, conversor);
    }

    /**
     * El flujo con una respuesta fija (F12-H02): esta prueba mira solo el permiso del contrato; el
     * rol de la etapa y la carrera los prueba {@code FlujoContratoTest}.
     */
    @TestConfiguration
    static class FlujoFijo {

        @Bean
        ec.mdd.validacionocs.puertos.entrada.IniciarReforma iniciarReforma() {
            return org.mockito.Mockito.mock(
                    ec.mdd.validacionocs.puertos.entrada.IniciarReforma.class);
        }

        @Bean
        FlujoDelDistributivoServicio flujoDelDistributivo() {
            FlujoDelDistributivoServicio servicio = mock(FlujoDelDistributivoServicio.class);
            FlujoDelDistributivo fijo =
                    new FlujoDelDistributivo(
                            "2026-I",
                            TipoDeEtapa.BORRADOR_CARRERA,
                            "Propuesta de carrera",
                            1,
                            List.of(),
                            List.of(),
                            List.of());
            when(servicio.flujo(anyString(), any())).thenReturn(fijo);
            when(servicio.enviar(anyString(), anyString(), any())).thenReturn(fijo);
            when(servicio.avanzar(anyString(), any())).thenReturn(fijo);
            when(servicio.enviarARevision(anyString(), any())).thenReturn(fijo);
            when(servicio.devolver(anyString(), any(), any())).thenReturn(fijo);
            when(servicio.aprobarContenido(anyString(), any())).thenReturn(fijo);
            when(servicio.devolverDesdeLaRevision(anyString(), any(), any())).thenReturn(fijo);
            return servicio;
        }

        /** F15-H01: solo el permiso del contrato. */
        @Bean
        ec.mdd.validacionocs.puertos.entrada.RegistrarResolucion registrarResolucion() {
            return org.mockito.Mockito.mock(
                    ec.mdd.validacionocs.puertos.entrada.RegistrarResolucion.class);
        }

        /** F18-H01: solo el permiso del contrato. */
        @Bean
        ec.mdd.validacionocs.puertos.entrada.PublicarDistributivo publicarDistributivo() {
            ec.mdd.validacionocs.puertos.entrada.PublicarDistributivo publicar =
                    org.mockito.Mockito.mock(
                            ec.mdd.validacionocs.puertos.entrada.PublicarDistributivo.class);
            when(publicar.publicar(anyString(), any()))
                    .thenReturn(
                            new FlujoDelDistributivo(
                                    "2026-I",
                                    TipoDeEtapa.PUBLICADO,
                                    "Publicado",
                                    1,
                                    List.of(),
                                    List.of(),
                                    List.of()));
            return publicar;
        }

        @Bean
        ec.mdd.validacionocs.puertos.entrada.DescargarResolucion descargarResolucion() {
            return org.mockito.Mockito.mock(
                    ec.mdd.validacionocs.puertos.entrada.DescargarResolucion.class);
        }
    }
}
