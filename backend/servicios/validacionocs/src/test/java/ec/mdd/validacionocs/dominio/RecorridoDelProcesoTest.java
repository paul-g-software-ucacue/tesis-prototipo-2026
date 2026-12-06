package ec.mdd.validacionocs.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * El recorrido del distributivo por las etapas (historia 1 del tablero, D-132): los tramos de cada
 * etapa con su plazo, evaluado al día de la salida o a hoy, y los eventos con el rol con el que
 * actuó cada quien.
 */
class RecorridoDelProcesoTest {

    private static final Instant CREADO = Instant.parse("2026-11-01T15:00:00Z");
    private static final String HASH = "a".repeat(64);
    private static final PlazosDeEtapas PLAZOS = PlazosDeEtapas.de(PlazoTest.etapasPorDefecto());
    private static final LocalDate HOY = LocalDate.parse("2026-11-20");

    // Los tramos.

    @Test
    void dadoUnDistributivoRecienCreado_cuandoSeArmaElRecorrido_entoncesTieneUnTramoEnCurso() {
        RecorridoDelProceso recorrido = recorrido(TipoDeEtapa.BORRADOR_CARRERA, List.of());

        assertThat(recorrido.periodo()).isEqualTo("2026-I");
        assertThat(recorrido.tramos())
                .singleElement()
                .satisfies(
                        tramo -> {
                            assertThat(tramo.etapa()).isEqualTo(TipoDeEtapa.BORRADOR_CARRERA);
                            assertThat(tramo.nombreDeEtapa())
                                    .isEqualTo("Nombre de BORRADOR_CARRERA");
                            assertThat(tramo.version()).isEqualTo(1);
                            assertThat(tramo.llegada()).isEqualTo(CREADO);
                            assertThat(tramo.salida()).isEmpty();
                        });
        assertThat(recorrido.eventos()).isEmpty();
    }

    @Test
    void dadasEtapasInactivas_cuandoSeArmaElRecorrido_entoncesTraeSoloLasActivasConSuPlazo() {
        RecorridoDelProceso recorrido = recorrido(TipoDeEtapa.BORRADOR_CARRERA, List.of());

        assertThat(recorrido.etapas())
                .extracting(EtapaDelRecorrido::etapa)
                .doesNotContain(TipoDeEtapa.BORRADOR_UNIDADES, TipoDeEtapa.REMITIDO_ZONAL)
                .startsWith(TipoDeEtapa.BORRADOR_CARRERA, TipoDeEtapa.EN_CONSOLIDACION)
                .endsWith(TipoDeEtapa.PUBLICADO);
        assertThat(recorrido.etapas().getFirst().nombre()).isEqualTo("Nombre de BORRADOR_CARRERA");
        assertThat(recorrido.etapas().getFirst().plazoDias())
                .isEqualTo(PLAZOS.de(TipoDeEtapa.BORRADOR_CARRERA));
        assertThat(recorrido.etapas().getLast().plazoDias()).isEmpty();
    }

    @Test
    void dadosLosEnviosYUnPaso_cuandoSeArmaElRecorrido_entoncesLosEnviosNoAbrenTramos() {
        RecorridoDelProceso recorrido =
                recorrido(
                        TipoDeEtapa.EN_REVISION_VRA,
                        List.of(
                                envio("DS", "2026-11-03T15:00:00Z", TipoDeEtapa.BORRADOR_CARRERA),
                                envio("TDS", "2026-11-04T15:00:00Z", TipoDeEtapa.EN_CONSOLIDACION),
                                paso(
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        "consolidacion.demo",
                                        "2026-11-06T15:00:00Z")));

        assertThat(recorrido.tramos())
                .extracting(TramoDeEtapa::etapa)
                .containsExactly(
                        TipoDeEtapa.BORRADOR_CARRERA,
                        TipoDeEtapa.EN_CONSOLIDACION,
                        TipoDeEtapa.EN_REVISION_VRA);
        assertThat(recorrido.tramos().get(0).salida())
                .contains(Instant.parse("2026-11-04T15:00:00Z"));
        assertThat(recorrido.tramos().get(1).llegada())
                .isEqualTo(Instant.parse("2026-11-04T15:00:00Z"));
        assertThat(recorrido.tramos().get(2).salida()).isEmpty();
        assertThat(recorrido.eventos()).hasSize(3);
    }

    @Test
    void
            dadaUnaDevolucionDesdeLaRevision_cuandoSeArmaElRecorrido_entoncesConsolidacionTieneDosTramos() {
        RecorridoDelProceso recorrido =
                recorrido(
                        TipoDeEtapa.EN_CONSOLIDACION,
                        List.of(
                                envio("DS", "2026-11-03T15:00:00Z", TipoDeEtapa.EN_CONSOLIDACION),
                                paso(
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        "consolidacion.demo",
                                        "2026-11-05T15:00:00Z"),
                                devolucionDeRevision("2026-11-07T15:00:00Z")));

        assertThat(recorrido.tramos())
                .extracting(TramoDeEtapa::etapa)
                .containsExactly(
                        TipoDeEtapa.BORRADOR_CARRERA,
                        TipoDeEtapa.EN_CONSOLIDACION,
                        TipoDeEtapa.EN_REVISION_VRA,
                        TipoDeEtapa.EN_CONSOLIDACION);
        EventoDelRecorrido devolucion = recorrido.eventos().getLast();
        assertThat(devolucion.rol()).contains("VICERRECTOR");
        assertThat(devolucion.observacion()).contains("Falta una asignatura de Software.");
    }

    @Test
    void
            dadoUnRechazoEnFirmaYLaVersionNueva_cuandoSeArmaElRecorrido_entoncesLaRevisionVuelveConLaVersion2() {
        RechazoDelFirmante rechazo =
                new RechazoDelFirmante(
                        2,
                        "VICERRECTOR",
                        "vicerrectorado.demo",
                        Instant.parse("2026-11-09T14:59:00Z"),
                        new Observacion("Falta la carga de un docente."));
        RecorridoDelProceso recorrido =
                recorrido(
                        TipoDeEtapa.EN_REVISION_VRA,
                        List.of(
                                envio("DS", "2026-11-03T15:00:00Z", TipoDeEtapa.EN_CONSOLIDACION),
                                paso(
                                        TipoDeEtapa.EN_CONSOLIDACION,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        "consolidacion.demo",
                                        "2026-11-05T15:00:00Z"),
                                paso(
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        TipoDeEtapa.CONGELADO_EN_FIRMA,
                                        "vicerrectorado.demo",
                                        "2026-11-07T15:00:00Z"),
                                new Transicion(
                                        TipoDeTransicion.RECHAZO_EN_FIRMA,
                                        TipoDeEtapa.CONGELADO_EN_FIRMA,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        Optional.empty(),
                                        1,
                                        HASH,
                                        ProcesoAprobacion.SISTEMA,
                                        Instant.parse("2026-11-09T15:00:00Z"),
                                        Map.of(),
                                        Optional.of(rechazo)),
                                transicion(
                                        TipoDeTransicion.VERSION_NUEVA,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        TipoDeEtapa.EN_REVISION_VRA,
                                        2,
                                        ProcesoAprobacion.SISTEMA,
                                        "2026-11-09T15:01:00Z")));

        TramoDeEtapa ultimo = recorrido.tramos().getLast();
        assertThat(ultimo.etapa()).isEqualTo(TipoDeEtapa.EN_REVISION_VRA);
        assertThat(ultimo.version()).isEqualTo(2);
        assertThat(recorrido.tramos().get(3).etapa()).isEqualTo(TipoDeEtapa.CONGELADO_EN_FIRMA);
        assertThat(recorrido.tramos().get(3).version()).isEqualTo(1);

        EventoDelRecorrido delRechazo = recorrido.eventos().get(3);
        assertThat(delRechazo.quien()).isEqualTo("vicerrectorado.demo");
        assertThat(delRechazo.rol()).contains("VICERRECTOR");
        assertThat(delRechazo.observacion()).contains("Falta la carga de un docente.");
        EventoDelRecorrido versionNueva = recorrido.eventos().getLast();
        assertThat(versionNueva.quien()).isEqualTo(ProcesoAprobacion.SISTEMA);
        assertThat(versionNueva.rol()).isEmpty();
    }

    // Los plazos.

    @Test
    void dadoUnTramoCerradoAntesDelLimite_cuandoSeEvalua_entoncesQuedoATiempo() {
        // BORRADOR_CARRERA tiene 15 días: vence el 16/11; salió el 03/11.
        TramoDeEtapa tramo =
                recorrido(
                                TipoDeEtapa.EN_CONSOLIDACION,
                                List.of(
                                        envio(
                                                "DS",
                                                "2026-11-03T15:00:00Z",
                                                TipoDeEtapa.EN_CONSOLIDACION)))
                        .tramos()
                        .getFirst();

        assertThat(tramo.plazo())
                .hasValueSatisfying(
                        plazo -> {
                            assertThat(plazo.dias()).isEqualTo(15);
                            assertThat(plazo.fechaLimite())
                                    .isEqualTo(LocalDate.parse("2026-11-16"));
                        });
        assertThat(tramo.situacion())
                .hasValueSatisfying(
                        situacion ->
                                assertThat(situacion.estado()).isEqualTo(EstadoDelPlazo.A_TIEMPO));
        assertThat(tramo.diasVencidos()).isZero();
    }

    @Test
    void dadoUnTramoCerradoDespuesDelLimite_cuandoSeEvalua_entoncesQuedoVencidoPorSusDias() {
        TramoDeEtapa tramo =
                recorrido(
                                TipoDeEtapa.EN_CONSOLIDACION,
                                List.of(
                                        envio(
                                                "DS",
                                                "2026-11-18T15:00:00Z",
                                                TipoDeEtapa.EN_CONSOLIDACION)))
                        .tramos()
                        .getFirst();

        assertThat(tramo.situacion())
                .hasValueSatisfying(
                        situacion ->
                                assertThat(situacion.estado()).isEqualTo(EstadoDelPlazo.VENCIDO));
        assertThat(tramo.diasVencidos()).isEqualTo(2);
    }

    @Test
    void dadoUnTramoQueSalioElUltimoDia_cuandoSeEvalua_entoncesVenceEseDia() {
        TramoDeEtapa tramo =
                recorrido(
                                TipoDeEtapa.EN_CONSOLIDACION,
                                List.of(
                                        envio(
                                                "DS",
                                                "2026-11-16T20:00:00Z",
                                                TipoDeEtapa.EN_CONSOLIDACION)))
                        .tramos()
                        .getFirst();

        assertThat(tramo.situacion())
                .hasValueSatisfying(
                        situacion ->
                                assertThat(situacion.estado()).isEqualTo(EstadoDelPlazo.VENCE_HOY));
        assertThat(tramo.diasVencidos()).isZero();
    }

    @Test
    void dadoElTramoEnCurso_cuandoSeEvalua_entoncesUsaHoy() {
        // EN_CONSOLIDACION tiene 5 días desde el 10/11: venció el 15/11; hoy es el 20/11.
        TramoDeEtapa actual =
                recorrido(
                                TipoDeEtapa.EN_CONSOLIDACION,
                                List.of(
                                        envio(
                                                "DS",
                                                "2026-11-10T15:00:00Z",
                                                TipoDeEtapa.EN_CONSOLIDACION)))
                        .tramos()
                        .getLast();

        assertThat(actual.salida()).isEmpty();
        assertThat(actual.situacion())
                .hasValueSatisfying(
                        situacion ->
                                assertThat(situacion.estado()).isEqualTo(EstadoDelPlazo.VENCIDO));
        assertThat(actual.diasVencidos()).isEqualTo(5);
    }

    @Test
    void dadoPublicado_cuandoSeEvalua_entoncesNoTienePlazo() {
        RecorridoDelProceso recorrido =
                recorrido(
                        TipoDeEtapa.PUBLICADO,
                        List.of(
                                paso(
                                        TipoDeEtapa.BORRADOR_CARRERA,
                                        TipoDeEtapa.PUBLICADO,
                                        "secretaria.demo",
                                        "2026-11-03T15:00:00Z")));

        assertThat(recorrido.tramos().getLast().plazo()).isEmpty();
        assertThat(recorrido.tramos().getLast().situacion()).isEmpty();
        assertThat(recorrido.tramos().getLast().diasVencidos()).isZero();
    }

    // Los eventos y sus roles.

    @Test
    void dadoUnEnvio_cuandoSeArmaElEvento_entoncesLlevaLaCarreraYElRolDelBorrador() {
        EventoDelRecorrido envio =
                recorrido(
                                TipoDeEtapa.BORRADOR_CARRERA,
                                List.of(
                                        envio(
                                                "DS",
                                                "2026-11-03T15:00:00Z",
                                                TipoDeEtapa.BORRADOR_CARRERA)))
                        .eventos()
                        .getFirst();

        assertThat(envio.tipo()).isEqualTo(TipoDeTransicion.ENVIO_PARCIAL);
        assertThat(envio.carrera()).contains("DS");
        assertThat(envio.quien()).isEqualTo("coordinacion.demo");
        assertThat(envio.rol()).contains("COORDINADOR_CARRERA");
        assertThat(envio.momento()).isEqualTo(Instant.parse("2026-11-03T15:00:00Z"));
        assertThat(envio.observacion()).isEmpty();
    }

    @Test
    void
            dadaUnaDevolucionDeDosParciales_cuandoSeArmanLosEventos_entoncesHayUnoPorCarreraConSuObservacion() {
        Transicion devolucion =
                new Transicion(
                        TipoDeTransicion.DEVOLUCION,
                        TipoDeEtapa.EN_CONSOLIDACION,
                        TipoDeEtapa.BORRADOR_CARRERA,
                        Optional.empty(),
                        1,
                        HASH,
                        "consolidacion.demo",
                        Instant.parse("2026-11-06T15:00:00Z"),
                        Map.of(
                                "TDS", new Observacion("Falta un docente."),
                                "DS", new Observacion("Sobra una asignatura.")),
                        Optional.empty());
        RecorridoDelProceso recorrido =
                recorrido(
                        TipoDeEtapa.BORRADOR_CARRERA,
                        List.of(
                                envio("DS", "2026-11-03T15:00:00Z", TipoDeEtapa.EN_CONSOLIDACION),
                                devolucion));

        assertThat(recorrido.eventos()).hasSize(3);
        assertThat(recorrido.eventos().subList(1, 3))
                .allSatisfy(
                        evento -> {
                            assertThat(evento.tipo()).isEqualTo(TipoDeTransicion.DEVOLUCION);
                            assertThat(evento.rol()).contains("RESPONSABLE_CONSOLIDACION");
                        })
                .extracting(
                        evento ->
                                evento.carrera().orElseThrow()
                                        + ": "
                                        + evento.observacion().orElseThrow())
                .containsExactly("DS: Sobra una asignatura.", "TDS: Falta un docente.");
    }

    @Test
    void dadaUnaReforma_cuandoSeArmaElEvento_entoncesElRolEsElDeLaRevision() {
        Transicion reforma =
                new Transicion(
                        TipoDeTransicion.REFORMA,
                        TipoDeEtapa.PUBLICADO,
                        TipoDeEtapa.EN_CONSOLIDACION,
                        Optional.empty(),
                        2,
                        HASH,
                        "vicerrectorado.demo",
                        Instant.parse("2026-11-08T15:00:00Z"),
                        Map.of(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.of(new Reforma(1, new Observacion("Cambio de un docente."))),
                        Optional.empty());
        RecorridoDelProceso recorrido =
                recorrido(
                        TipoDeEtapa.EN_CONSOLIDACION,
                        List.of(
                                paso(
                                        TipoDeEtapa.BORRADOR_CARRERA,
                                        TipoDeEtapa.PUBLICADO,
                                        "secretaria.demo",
                                        "2026-11-03T15:00:00Z"),
                                reforma));

        EventoDelRecorrido evento = recorrido.eventos().getLast();
        assertThat(evento.rol()).contains("VICERRECTOR");
        assertThat(evento.observacion()).contains("Cambio de un docente.");
        assertThat(recorrido.tramos().getLast().version()).isEqualTo(2);
    }

    @Test
    void
            dadoUnPasoDeLaEtapaDeSecretaria_cuandoSeArmaElEvento_entoncesElRolEsElDeLaEtapaDeLaQueSale() {
        EventoDelRecorrido paso =
                recorrido(
                                TipoDeEtapa.EN_OCS,
                                List.of(
                                        paso(
                                                TipoDeEtapa.BORRADOR_CARRERA,
                                                TipoDeEtapa.EN_OCS,
                                                "coordinacion.demo",
                                                "2026-11-03T15:00:00Z")))
                        .eventos()
                        .getFirst();

        assertThat(paso.rol()).contains("COORDINADOR_CARRERA");
    }

    // Las invariantes.

    @Test
    void dadoUnTramoSinSalidaQueNoEsElUltimo_cuandoSeArma_entoncesFalla() {
        TramoDeEtapa enCurso =
                new TramoDeEtapa(
                        TipoDeEtapa.BORRADOR_CARRERA,
                        "Borrador",
                        1,
                        CREADO,
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty());

        assertThatThrownBy(
                        () ->
                                new RecorridoDelProceso(
                                        "2026-I", List.of(), List.of(enCurso, enCurso), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void dadoUnPlazoSinSituacion_cuandoSeArmaElTramo_entoncesFalla() {
        assertThatThrownBy(
                        () ->
                                new TramoDeEtapa(
                                        TipoDeEtapa.BORRADOR_CARRERA,
                                        "Borrador",
                                        1,
                                        CREADO,
                                        Optional.empty(),
                                        Optional.of(
                                                Plazo.de(TipoDeEtapa.BORRADOR_CARRERA, CREADO, 3)),
                                        Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // Ayudas.

    private static RecorridoDelProceso recorrido(
            TipoDeEtapa estado, List<Transicion> transiciones) {
        ProcesoAprobacion proceso =
                ProcesoAprobacion.de(
                        "2026-I",
                        etapas(),
                        estado,
                        CREADO,
                        Map.of("DS", EstadoDeEnvio.ENVIADO, "TDS", EstadoDeEnvio.ENVIADO),
                        new ArrayList<>(transiciones));
        return RecorridoDelProceso.de(proceso, PLAZOS, HOY);
    }

    private static Transicion envio(String carrera, String momento, TipoDeEtapa hacia) {
        return new Transicion(
                TipoDeTransicion.ENVIO_PARCIAL,
                TipoDeEtapa.BORRADOR_CARRERA,
                hacia,
                Optional.of(carrera),
                1,
                HASH,
                "coordinacion.demo",
                Instant.parse(momento),
                Map.of(),
                Optional.empty());
    }

    private static Transicion paso(
            TipoDeEtapa desde, TipoDeEtapa hacia, String quien, String momento) {
        return transicion(TipoDeTransicion.PASO_DE_ETAPA, desde, hacia, 1, quien, momento);
    }

    private static Transicion transicion(
            TipoDeTransicion tipo,
            TipoDeEtapa desde,
            TipoDeEtapa hacia,
            int version,
            String quien,
            String momento) {
        return new Transicion(
                tipo,
                desde,
                hacia,
                Optional.empty(),
                version,
                HASH,
                quien,
                Instant.parse(momento),
                Map.of(),
                Optional.empty());
    }

    private static Transicion devolucionDeRevision(String momento) {
        return new Transicion(
                TipoDeTransicion.DEVOLUCION_DE_REVISION,
                TipoDeEtapa.EN_REVISION_VRA,
                TipoDeEtapa.EN_CONSOLIDACION,
                Optional.empty(),
                1,
                HASH,
                "vicerrectorado.demo",
                Instant.parse(momento),
                Map.of(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.of(new Observacion("Falta una asignatura de Software.")));
    }

    private static List<EtapaDelProceso> etapas() {
        return Arrays.stream(TipoDeEtapa.values())
                .map(
                        tipo ->
                                new EtapaDelProceso(
                                        tipo,
                                        tipo != TipoDeEtapa.BORRADOR_UNIDADES
                                                && tipo != TipoDeEtapa.REMITIDO_ZONAL,
                                        "Nombre de " + tipo,
                                        switch (tipo) {
                                            case BORRADOR_CARRERA -> "COORDINADOR_CARRERA";
                                            case BORRADOR_UNIDADES -> "GESTOR_UNIDAD";
                                            case EN_CONSOLIDACION, CONGELADO_EN_FIRMA ->
                                                    "RESPONSABLE_CONSOLIDACION";
                                            case EN_REVISION_VRA, REMITIDO_ZONAL -> "VICERRECTOR";
                                            default -> "SECRETARIA_GENERAL";
                                        },
                                        tipo == TipoDeEtapa.EN_CONSOLIDACION))
                .toList();
    }
}
