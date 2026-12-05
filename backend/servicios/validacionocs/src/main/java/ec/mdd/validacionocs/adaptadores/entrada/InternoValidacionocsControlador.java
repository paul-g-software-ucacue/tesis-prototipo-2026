package ec.mdd.validacionocs.adaptadores.entrada;

import ec.mdd.validacionocs.adaptadores.entrada.api.FlujoParaElEstadoDelPeriodo;
import ec.mdd.validacionocs.adaptadores.entrada.api.InternoApi;
import ec.mdd.validacionocs.adaptadores.entrada.api.ParcialParaElEstadoDelPeriodo;
import ec.mdd.validacionocs.adaptadores.entrada.api.PlazoDeLaEtapa;
import ec.mdd.validacionocs.adaptadores.entrada.api.PublicacionParaElEstadoDelPeriodo;
import ec.mdd.validacionocs.adaptadores.entrada.api.PublicacionVigente;
import ec.mdd.validacionocs.adaptadores.entrada.api.RechazoParaElEstadoDelPeriodo;
import ec.mdd.validacionocs.adaptadores.entrada.api.ReformaParaElEstadoDelPeriodo;
import ec.mdd.validacionocs.adaptadores.entrada.api.TipoDeEtapa;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.puertos.entrada.ConsultarFlujo;
import ec.mdd.validacionocs.puertos.entrada.ConsultarPublicaciones;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo.Parcial;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Las consultas de Aprobación entre procesos (ADR-023): las publicaciones vigentes (F20-H01, D-115)
 * y el flujo para el estado del periodo (F02-H03, D-130). Solo con el token de proceso, por la ruta
 * {@code /interno/**}; el API Gateway no las enruta.
 */
@RestController
class InternoValidacionocsControlador implements InternoApi {

    // Quien consulta el flujo es otro proceso: sin roles ni carrera propia, así que ve todas las
    // carreras y no tiene acciones.
    private static final Solicitante PROCESO =
            new Solicitante("proceso", Set.of(), Optional.empty());

    private final ConsultarPublicaciones publicaciones;
    private final ConsultarFlujo flujo;

    InternoValidacionocsControlador(ConsultarPublicaciones publicaciones, ConsultarFlujo flujo) {
        this.publicaciones = publicaciones;
        this.flujo = flujo;
    }

    @Override
    public ResponseEntity<List<PublicacionVigente>> consultarPublicacionesVigentes() {
        return ResponseEntity.ok(
                publicaciones.vigentes().stream()
                        .map(
                                una ->
                                        new PublicacionVigente(
                                                una.periodo(),
                                                una.version(),
                                                una.hash(),
                                                una.publicadaPor(),
                                                una.publicadaEn().atOffset(ZoneOffset.UTC),
                                                una.enReforma()))
                        .toList());
    }

    @Override
    public ResponseEntity<FlujoParaElEstadoDelPeriodo> consultarFlujoParaElEstadoDelPeriodo(
            String periodo) {
        return ResponseEntity.ok(respuesta(flujo.flujo(periodo, PROCESO)));
    }

    // Lo mínimo que muestra el Dashboard (principio IX): sin acciones, transiciones, observaciones
    // ni el motivo de la reforma.
    private static FlujoParaElEstadoDelPeriodo respuesta(FlujoDelDistributivo flujo) {
        FlujoParaElEstadoDelPeriodo respuesta =
                new FlujoParaElEstadoDelPeriodo(
                        flujo.periodo(),
                        TipoDeEtapa.fromValue(flujo.etapa().name()),
                        flujo.nombreDeEtapa(),
                        flujo.version(),
                        flujo.parciales().stream()
                                .map(
                                        parcial ->
                                                new ParcialParaElEstadoDelPeriodo(
                                                        parcial.carrera(), estado(parcial)))
                                .toList());
        flujo.plazo()
                .ifPresent(
                        uno ->
                                respuesta.plazo(
                                        new PlazoDeLaEtapa(
                                                TipoDeEtapa.fromValue(uno.etapa().name()),
                                                uno.llegada().atOffset(ZoneOffset.UTC),
                                                uno.dias(),
                                                uno.fechaLimite(),
                                                uno.diasRestantes(),
                                                PlazoDeLaEtapa.EstadoEnum.fromValue(
                                                        uno.estado().name()))));
        flujo.rechazoEnFirma()
                .ifPresent(
                        uno -> {
                            RechazoParaElEstadoDelPeriodo rechazo =
                                    new RechazoParaElEstadoDelPeriodo(
                                            uno.orden(),
                                            uno.rol(),
                                            uno.por(),
                                            uno.en().atOffset(ZoneOffset.UTC),
                                            uno.versionAnulada());
                            uno.versionNueva().ifPresent(rechazo::versionNueva);
                            respuesta.rechazoEnFirma(rechazo);
                        });
        flujo.publicacion()
                .ifPresent(
                        una ->
                                respuesta.publicacion(
                                        new PublicacionParaElEstadoDelPeriodo(
                                                una.version(),
                                                una.publicadaEn().atOffset(ZoneOffset.UTC))));
        flujo.reforma()
                .ifPresent(
                        una ->
                                respuesta.reforma(
                                        new ReformaParaElEstadoDelPeriodo(
                                                una.versionPublicada(),
                                                una.version(),
                                                una.iniciadaEn().atOffset(ZoneOffset.UTC))));
        return respuesta;
    }

    // Enviado si Aprobación lo registró; devuelto si tiene una devolución vigente; si no, en
    // elaboración. Uno pendiente de confirmar todavía no está enviado para Aprobación (research
    // §2).
    private static ParcialParaElEstadoDelPeriodo.EstadoEnum estado(Parcial parcial) {
        if (parcial.enviado()) {
            return ParcialParaElEstadoDelPeriodo.EstadoEnum.ENVIADO;
        }
        if (parcial.devolucion().isPresent()) {
            return ParcialParaElEstadoDelPeriodo.EstadoEnum.DEVUELTO;
        }
        return ParcialParaElEstadoDelPeriodo.EstadoEnum.EN_ELABORACION;
    }
}
