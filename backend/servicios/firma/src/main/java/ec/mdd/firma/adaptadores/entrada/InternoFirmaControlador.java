package ec.mdd.firma.adaptadores.entrada;

import ec.mdd.firma.adaptadores.entrada.api.DocumentoParaElEstadoDelPeriodo;
import ec.mdd.firma.adaptadores.entrada.api.FirmasDeLaVersion;
import ec.mdd.firma.adaptadores.entrada.api.InternoApi;
import ec.mdd.firma.adaptadores.entrada.api.PasoConEstado;
import ec.mdd.firma.adaptadores.entrada.api.PasoDeLaVersion;
import ec.mdd.firma.dominio.FirmasDelDocumento;
import ec.mdd.firma.puertos.entrada.ConsultarDocumentoFirmable;
import ec.mdd.firma.puertos.entrada.ConsultarFirmasDeLaVersion;
import ec.mdd.firma.puertos.entrada.EstadoDelDocumento;
import ec.mdd.firma.puertos.entrada.Solicitante;
import java.time.ZoneOffset;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Las consultas de Firma entre procesos (ADR-023): las firmas de una versión (F19-H02, D-120) y el
 * documento para el estado del periodo (F02-H03, D-130). Solo con el token de proceso, por la ruta
 * {@code /interno/**}; el API Gateway no las enruta.
 *
 * <p>Informa la cadena sin rótulos, nombres ni firmantes (principio IX). El paso en turno sale como
 * PENDIENTE: a quien valida solo le importa si está firmado. La anulación y el rechazo van aparte,
 * porque {@link FirmasDelDocumento#cadenaConEstado()} no los oculta en los pasos.
 */
@RestController
class InternoFirmaControlador implements InternoApi {

    // Quien consulta el documento es otro proceso: sin roles, así que no tiene acciones.
    private static final Solicitante PROCESO = new Solicitante("proceso", Set.of());

    private final ConsultarFirmasDeLaVersion firmas;
    private final ConsultarDocumentoFirmable documento;

    InternoFirmaControlador(
            ConsultarFirmasDeLaVersion firmas, ConsultarDocumentoFirmable documento) {
        this.firmas = firmas;
        this.documento = documento;
    }

    /**
     * El documento firmable con la cadena que ve quien sigue el proceso, sin el motivo del fallo,
     * las acciones ni el detalle de la anulación (principio IX).
     */
    @Override
    public ResponseEntity<DocumentoParaElEstadoDelPeriodo> consultarDocumentoParaElEstadoDelPeriodo(
            String periodo) {
        EstadoDelDocumento estado = documento.estado(periodo, PROCESO);
        DocumentoParaElEstadoDelPeriodo respuesta =
                new DocumentoParaElEstadoDelPeriodo(
                        estado.periodo(),
                        DocumentoParaElEstadoDelPeriodo.EstadoEnum.fromValue(
                                estado.estado().name()),
                        estado.anulacion().isPresent(),
                        estado.cadena().stream().map(InternoFirmaControlador::paso).toList());
        estado.version().ifPresent(respuesta::version);
        return ResponseEntity.ok(respuesta);
    }

    private static PasoConEstado paso(EstadoDelDocumento.Paso paso) {
        PasoConEstado modelo =
                new PasoConEstado(
                        paso.orden(),
                        paso.rotulo(),
                        PasoConEstado.EstadoEnum.fromValue(paso.estado()));
        paso.firmante().ifPresent(modelo::firmante);
        paso.firmadoEn().ifPresent(momento -> modelo.firmadoEn(momento.atOffset(ZoneOffset.UTC)));
        return modelo;
    }

    @Override
    public ResponseEntity<FirmasDeLaVersion> consultarFirmasDeLaVersion(
            String periodo, Integer numero) {
        return firmas.firmas(periodo, numero)
                .map(InternoFirmaControlador::respuesta)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static FirmasDeLaVersion respuesta(FirmasDelDocumento documento) {
        return new FirmasDeLaVersion(
                documento.documento().periodo(),
                documento.documento().version(),
                documento.documento().hashContenido(),
                documento.cadenaConEstado().stream().map(InternoFirmaControlador::paso).toList(),
                documento.anulacion().isPresent(),
                documento.rechazo().isPresent());
    }

    // El rótulo, el firmante y la fecha, para el árbol del tablero (D-132); Reporting no los lee.
    private static PasoDeLaVersion paso(ec.mdd.firma.dominio.PasoConEstado uno) {
        PasoDeLaVersion paso =
                new PasoDeLaVersion(uno.orden(), estado(uno.estado())).rotulo(uno.rotulo());
        uno.firmante().ifPresent(paso::firmante);
        uno.firmadoEn().ifPresent(en -> paso.firmadoEn(en.atOffset(ZoneOffset.UTC)));
        return paso;
    }

    private static PasoDeLaVersion.EstadoEnum estado(
            ec.mdd.firma.dominio.PasoConEstado.Estado estado) {
        return switch (estado) {
            case FIRMADO -> PasoDeLaVersion.EstadoEnum.FIRMADO;
            case EN_TURNO, PENDIENTE -> PasoDeLaVersion.EstadoEnum.PENDIENTE;
            case RECHAZADO -> PasoDeLaVersion.EstadoEnum.RECHAZADO;
        };
    }
}
