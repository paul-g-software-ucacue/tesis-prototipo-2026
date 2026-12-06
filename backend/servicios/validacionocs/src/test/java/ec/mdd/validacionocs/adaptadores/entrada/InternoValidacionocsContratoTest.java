package ec.mdd.validacionocs.adaptadores.entrada;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import ec.mdd.plataforma.errores.ErroresAutoConfiguracion;
import ec.mdd.plataforma.pruebas.ValidadorDeContrato;
import ec.mdd.plataforma.seguridad.SeguridadProcesoAutoConfiguracion;
import ec.mdd.validacionocs.dominio.EstadoDelPlazo;
import ec.mdd.validacionocs.dominio.EtapaDelRecorrido;
import ec.mdd.validacionocs.dominio.EventoDelRecorrido;
import ec.mdd.validacionocs.dominio.Plazo;
import ec.mdd.validacionocs.dominio.RecorridoDelProceso;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.dominio.TipoDeTransicion;
import ec.mdd.validacionocs.dominio.TramoDeEtapa;
import ec.mdd.validacionocs.puertos.entrada.ConsultarFlujo;
import ec.mdd.validacionocs.puertos.entrada.ConsultarPublicaciones;
import ec.mdd.validacionocs.puertos.entrada.ConsultarPublicaciones.PublicacionVigente;
import ec.mdd.validacionocs.puertos.entrada.ConsultarRecorrido;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.Devolucion;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.Parcial;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.PlazoDeLaEtapa;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.Publicacion;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.RechazoEnFirma;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.ReformaEnCurso;
import ec.mdd.validacionocs.puertos.entrada.SinDistributivo;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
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

/**
 * Las consultas internas de Aprobación cumplen su contrato: las publicaciones vigentes (F20-H01) y
 * el flujo para el estado del periodo (F02-H03, D-130) y el recorrido del tablero (D-132), ADR-023.
 */
@WebMvcTest(InternoValidacionocsControlador.class)
@ImportAutoConfiguration({SeguridadProcesoAutoConfiguracion.class, ErroresAutoConfiguracion.class})
@Import({InternoValidacionocsContratoTest.Dobles.class, ErroresValidacionocs.class})
@TestPropertySource(
        properties =
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://127.0.0.1:9/jwks")
class InternoValidacionocsContratoTest {

    private static final String RUTA = "/interno/validacionocs/publicaciones";
    private static final String RUTA_FLUJO = "/interno/validacionocs/periodos/2026-I/flujo";
    private static final List<PublicacionVigente> PUBLICACIONES = new ArrayList<>();
    private static final AtomicReference<FlujoDelDistributivo> FLUJO = new AtomicReference<>();
    private static final AtomicReference<Solicitante> QUIEN = new AtomicReference<>();
    private static final String RUTA_RECORRIDO = "/interno/validacionocs/periodos/2026-I/recorrido";
    private static final AtomicReference<RecorridoDelProceso> RECORRIDO = new AtomicReference<>();
    private static final Instant EN = Instant.parse("2026-12-03T15:00:00Z");

    private final ValidadorDeContrato contrato = ValidadorDeContrato.para("validacionocs");

    @Autowired private MockMvc mvc;

    @BeforeEach
    void limpiar() {
        PUBLICACIONES.clear();
        FLUJO.set(null);
        QUIEN.set(null);
        RECORRIDO.set(null);
    }

    @Test
    void dadaUnaDevolucionDesdeLaRevision_cuandoUnProcesoPideElRecorrido_entoncesDaTramosYEventos()
            throws Exception {
        Instant creado = Instant.parse("2026-12-01T13:00:00Z");
        Instant enviado = Instant.parse("2026-12-02T15:00:00Z");
        Instant aRevision = Instant.parse("2026-12-03T15:00:00Z");
        Instant devuelto = Instant.parse("2026-12-04T15:00:00Z");
        Plazo deConsolidacion = Plazo.de(TipoDeEtapa.EN_CONSOLIDACION, devuelto, 5);
        RECORRIDO.set(
                new RecorridoDelProceso(
                        "2026-I",
                        List.of(
                                new EtapaDelRecorrido(
                                        TipoDeEtapa.BORRADOR_CARRERA,
                                        "Propuesta de carrera",
                                        OptionalInt.of(10)),
                                new EtapaDelRecorrido(
                                        TipoDeEtapa.PUBLICADO, "Publicado", OptionalInt.empty())),
                        List.of(
                                tramo(TipoDeEtapa.BORRADOR_CARRERA, creado, enviado, 10),
                                tramo(TipoDeEtapa.EN_CONSOLIDACION, enviado, aRevision, 5),
                                new TramoDeEtapa(
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        "Revisión del Vicerrectorado",
                                        1,
                                        aRevision,
                                        Optional.of(devuelto),
                                        Optional.of(
                                                Plazo.de(
                                                        TipoDeEtapa.EN_REVISION_VRA, aRevision, 1)),
                                        Optional.of(
                                                Plazo.de(TipoDeEtapa.EN_REVISION_VRA, aRevision, 1)
                                                        .en(LocalDate.parse("2026-12-06")))),
                                new TramoDeEtapa(
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        "Consolidación",
                                        1,
                                        devuelto,
                                        Optional.empty(),
                                        Optional.of(deConsolidacion),
                                        Optional.of(
                                                deConsolidacion.en(
                                                        LocalDate.parse("2026-12-05"))))),
                        List.of(
                                new EventoDelRecorrido(
                                        TipoDeTransicion.ENVIO_PARCIAL,
                                        TipoDeEtapa.BORRADOR_CARRERA,
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        Optional.of("DSW"),
                                        1,
                                        "coordinacion.demo",
                                        Optional.of("COORDINADOR_CARRERA"),
                                        enviado,
                                        Optional.empty()),
                                new EventoDelRecorrido(
                                        TipoDeTransicion.DEVOLUCION_DE_REVISION,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        Optional.empty(),
                                        1,
                                        "vicerrectorado.demo",
                                        Optional.of("VICERRECTOR"),
                                        devuelto,
                                        Optional.of("Falta una asignatura de Software.")),
                                new EventoDelRecorrido(
                                        TipoDeTransicion.VERSION_NUEVA,
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        Optional.empty(),
                                        1,
                                        "sistema",
                                        Optional.empty(),
                                        devuelto,
                                        Optional.empty()))));

        MvcResult resultado = mvc.perform(get(RUTA_RECORRIDO).with(deProceso())).andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        String cuerpo = resultado.getResponse().getContentAsString();
        assertThat(cuerpo)
                .contains(
                        "\"etapas\":[{\"etapa\":\"BORRADOR_CARRERA\",\"nombre\":\"Propuesta de carrera\","
                                + "\"plazoDias\":10},{\"etapa\":\"PUBLICADO\",\"nombre\":\"Publicado\"}]")
                .contains(
                        "{\"etapa\":\"BORRADOR_CARRERA\",\"nombreDeEtapa\":\"Consolidación\","
                                .replace("Consolidación", "Nombre de BORRADOR_CARRERA"))
                .contains(
                        "\"plazo\":{\"dias\":1,\"fechaLimite\":\"2026-12-04\",\"estado\":\"VENCIDO\","
                                + "\"diasVencidos\":2},\"salida\":\"2026-12-04T15:00:00Z\"}")
                .contains(
                        "\"llegada\":\"2026-12-04T15:00:00Z\",\"plazo\":{\"dias\":5,"
                                + "\"fechaLimite\":\"2026-12-09\",\"estado\":\"A_TIEMPO\","
                                + "\"diasVencidos\":0}}]")
                .contains(
                        "{\"tipo\":\"DEVOLUCION_DE_REVISION\",\"desde\":\"EN_REVISION_VRA\","
                                + "\"hacia\":\"EN_CONSOLIDACION\",\"version\":1,"
                                + "\"quien\":\"vicerrectorado.demo\","
                                + "\"momento\":\"2026-12-04T15:00:00Z\","
                                + "\"observacion\":\"Falta una asignatura de Software.\","
                                + "\"rol\":\"VICERRECTOR\"}")
                .contains("\"carrera\":\"DSW\"")
                .contains(
                        "{\"tipo\":\"VERSION_NUEVA\",\"desde\":\"EN_CONSOLIDACION\","
                                + "\"hacia\":\"EN_CONSOLIDACION\",\"version\":1,"
                                + "\"quien\":\"sistema\","
                                + "\"momento\":\"2026-12-04T15:00:00Z\"}");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoUnProcesoPideElRecorrido_entonces404()
            throws Exception {
        MvcResult resultado = mvc.perform(get(RUTA_RECORRIDO).with(deProceso())).andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(404);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("VALIDACIONOCS_SIN_DISTRIBUTIVO");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnTokenDeUsuario_cuandoPideElRecorrido_entonces403() throws Exception {
        MvcResult resultado =
                mvc.perform(
                                get(RUTA_RECORRIDO)
                                        .with(
                                                jwt().authorities(
                                                                new SimpleGrantedAuthority(
                                                                        "ROLE_VICERRECTOR"))))
                        .andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
    }

    private static TramoDeEtapa tramo(
            TipoDeEtapa etapa, Instant llegada, Instant salida, int dias) {
        Plazo plazo = Plazo.de(etapa, llegada, dias);
        return new TramoDeEtapa(
                etapa,
                "Nombre de " + etapa,
                1,
                llegada,
                Optional.of(salida),
                Optional.of(plazo),
                Optional.of(plazo.en(LocalDate.ofInstant(salida, java.time.ZoneOffset.UTC))));
    }

    @Test
    void
            dadosParcialesEnCadaEstado_cuandoUnProcesoPideElFlujo_entoncesLosDaSinAccionesNiObservaciones()
                    throws Exception {
        FLUJO.set(
                flujo(
                        TipoDeEtapa.BORRADOR_CARRERA,
                        List.of(
                                parcial("DSW", true, false, Optional.empty()),
                                parcial(
                                        "CON",
                                        false,
                                        false,
                                        Optional.of(
                                                new Devolucion(
                                                        "consolidacion.demo",
                                                        EN,
                                                        "Corrige el paralelo A"))),
                                parcial("RED", false, false, Optional.empty()),
                                parcial("ADM", false, true, Optional.empty())),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty()));

        MvcResult resultado = mvc.perform(get(RUTA_FLUJO).with(deProceso())).andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "{\"periodo\":\"2026-I\",\"etapa\":\"BORRADOR_CARRERA\","
                                + "\"nombreDeEtapa\":\"Elaboración de las carreras\",\"version\":2,"
                                + "\"parciales\":[{\"carrera\":\"DSW\",\"estado\":\"ENVIADO\"},"
                                + "{\"carrera\":\"CON\",\"estado\":\"DEVUELTO\"},"
                                + "{\"carrera\":\"RED\",\"estado\":\"EN_ELABORACION\"},"
                                + "{\"carrera\":\"ADM\",\"estado\":\"EN_ELABORACION\"}],"
                                + "\"plazo\":{\"etapa\":\"BORRADOR_CARRERA\","
                                + "\"llegada\":\"2026-12-01T13:00:00Z\",\"dias\":10,"
                                + "\"fechaLimite\":\"2026-12-11\",\"diasRestantes\":6,"
                                + "\"estado\":\"A_TIEMPO\"}}");
        assertThat(QUIEN.get().roles()).isEmpty();
        assertThat(QUIEN.get().carreraPropia()).isEmpty();
        contrato.validar(resultado);
    }

    @Test
    void dadosElRechazoLaPublicacionYLaReforma_cuandoUnProcesoPideElFlujo_entoncesLosDaSinTextos()
            throws Exception {
        FLUJO.set(
                flujo(
                        TipoDeEtapa.EN_CONSOLIDACION,
                        List.of(),
                        Optional.of(
                                new RechazoEnFirma(
                                        2,
                                        "RECTOR",
                                        "rectorado.demo",
                                        EN,
                                        "No corresponde la carga",
                                        1,
                                        OptionalInt.of(2))),
                        Optional.of(new Publicacion(1, "secretaria.demo", EN)),
                        Optional.of(
                                new ReformaEnCurso(
                                        1, 2, "Cambio de docente", "vicerrectorado.demo", EN))));

        MvcResult resultado = mvc.perform(get(RUTA_FLUJO).with(deProceso())).andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        String cuerpo = resultado.getResponse().getContentAsString();
        assertThat(cuerpo)
                .contains(
                        "\"rechazoEnFirma\":{\"orden\":2,\"rol\":\"RECTOR\","
                                + "\"por\":\"rectorado.demo\",\"en\":\"2026-12-03T15:00:00Z\","
                                + "\"versionAnulada\":1,\"versionNueva\":2}",
                        "\"publicacion\":{\"version\":1,\"en\":\"2026-12-03T15:00:00Z\"}",
                        "\"reforma\":{\"versionPublicada\":1,\"version\":2,"
                                + "\"iniciadaEn\":\"2026-12-03T15:00:00Z\"}")
                .doesNotContain("No corresponde", "Cambio de docente", "secretaria.demo");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnPeriodoSinDistributivo_cuandoUnProcesoPideElFlujo_entonces404() throws Exception {
        MvcResult resultado = mvc.perform(get(RUTA_FLUJO).with(deProceso())).andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(404);
        assertThat(resultado.getResponse().getContentAsString())
                .contains("VALIDACIONOCS_SIN_DISTRIBUTIVO");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnTokenDeUsuarioInclusoDelVicerrector_cuandoPideElFlujo_entonces403()
            throws Exception {
        MvcResult resultado =
                mvc.perform(
                                get(RUTA_FLUJO)
                                        .with(
                                                jwt().authorities(
                                                                new SimpleGrantedAuthority(
                                                                        "ROLE_VICERRECTOR"),
                                                                new SimpleGrantedAuthority(
                                                                        "PERMISO_DISTRIBUTIVO:LECTURA"))))
                        .andReturn();

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
    }

    private static FlujoDelDistributivo flujo(
            TipoDeEtapa etapa,
            List<Parcial> parciales,
            Optional<RechazoEnFirma> rechazo,
            Optional<Publicacion> publicacion,
            Optional<ReformaEnCurso> reforma) {
        return new FlujoDelDistributivo(
                "2026-I",
                etapa,
                "Elaboración de las carreras",
                2,
                parciales,
                List.of(),
                List.of(),
                Optional.empty(),
                rechazo,
                Optional.empty(),
                publicacion,
                reforma,
                Optional.of(
                        new PlazoDeLaEtapa(
                                etapa,
                                Instant.parse("2026-12-01T13:00:00Z"),
                                10,
                                LocalDate.parse("2026-12-11"),
                                6,
                                EstadoDelPlazo.A_TIEMPO)),
                List.of());
    }

    private static Parcial parcial(
            String carrera,
            boolean enviado,
            boolean pendienteDeConfirmar,
            Optional<Devolucion> devolucion) {
        return new Parcial(
                carrera,
                enviado,
                pendienteDeConfirmar,
                Optional.empty(),
                Optional.empty(),
                devolucion,
                Optional.empty());
    }

    @Test
    void sinPublicaciones_cuandoUnProcesoConsulta_entonces200ConLaListaVacia() throws Exception {
        MvcResult resultado = pedir(deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString()).isEqualTo("[]");
        contrato.validar(resultado);
    }

    @Test
    void conUnaPublicacionEnReforma_cuandoUnProcesoConsulta_entonces200ConLaVigente()
            throws Exception {
        PUBLICACIONES.add(
                new PublicacionVigente(
                        "2026-I",
                        1,
                        "d".repeat(64),
                        "secretaria.demo",
                        Instant.parse("2026-11-18T15:00:00Z"),
                        true));

        MvcResult resultado = pedir(deProceso());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(200);
        assertThat(resultado.getResponse().getContentAsString())
                .isEqualTo(
                        "[{\"periodo\":\"2026-I\",\"version\":1,\"hash\":\""
                                + "d".repeat(64)
                                + "\",\"publicadaPor\":\"secretaria.demo\","
                                + "\"publicadaEn\":\"2026-11-18T15:00:00Z\",\"enReforma\":true}]");
        contrato.validar(resultado);
    }

    @Test
    void dadoUnTokenDeUsuario_cuandoConsulta_entonces403() throws Exception {
        MvcResult resultado = pedir(jwt());

        assertThat(resultado.getResponse().getStatus()).isEqualTo(403);
        contrato.validar(resultado);
    }

    private MvcResult pedir(JwtRequestPostProcessor token) throws Exception {
        return mvc.perform(get(RUTA).with(token)).andReturn();
    }

    private static JwtRequestPostProcessor deProceso() {
        return jwt().jwt(token -> token.subject("proceso:salida"))
                .authorities(new SimpleGrantedAuthority("ROLE_PROCESO"));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Dobles {

        @Bean
        ConsultarPublicaciones consultarPublicaciones() {
            return () -> List.copyOf(PUBLICACIONES);
        }

        @Bean
        ConsultarRecorrido consultarRecorrido() {
            return periodo -> {
                RecorridoDelProceso recorrido = RECORRIDO.get();
                if (recorrido == null) {
                    throw new SinDistributivo();
                }
                return recorrido;
            };
        }

        @Bean
        ConsultarFlujo consultarFlujo() {
            return (periodo, quien) -> {
                QUIEN.set(quien);
                FlujoDelDistributivo flujo = FLUJO.get();
                if (flujo == null) {
                    throw new SinDistributivo();
                }
                return flujo;
            };
        }
    }
}
