package ec.mdd.firma.adaptadores.entrada;

import ec.mdd.firma.adaptadores.entrada.api.AccionDelPdfDelParcial;
import ec.mdd.firma.adaptadores.entrada.api.EstadoDelPdfDelParcial;
import ec.mdd.firma.adaptadores.entrada.api.PdfDelParcial;
import ec.mdd.firma.adaptadores.entrada.api.PdfDelParcialApi;
import ec.mdd.firma.adaptadores.entrada.api.PdfsDeLosParciales;
import ec.mdd.firma.dominio.EnvioSinPdf;
import ec.mdd.firma.dominio.PdfDeOtraCarrera;
import ec.mdd.firma.puertos.entrada.ArchivoDelPdfDelParcial;
import ec.mdd.firma.puertos.entrada.QuienPideElPdf;
import ec.mdd.plataforma.errores.nucleo.AlcanceDeCarrera;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * El PDF del parcial de cada envío ({@code contratos/firma/openapi.yaml}, F09-H01, D-126). El
 * permiso lo exige el {@code x-mdd-permiso} de cada operación (ADR-021); el alcance de carrera, el
 * caso de uso con lo que dice el token (D-64). El PDF de otra carrera es el mismo 403 común que sin
 * permiso, y un envío sin PDF, el 404 común.
 */
@RestController
class PdfDelParcialControlador implements PdfDelParcialApi {

    private static final String PERMISO_LEER =
            "hasAnyAuthority('PERMISO_OFERTA:LECTURA', 'PERMISO_DISTRIBUTIVO:LECTURA')";
    private static final String APROBAR = "OFERTA:APROBACION";

    private final ec.mdd.firma.puertos.entrada.PdfsDeLosParciales pdfs;

    PdfDelParcialControlador(ec.mdd.firma.puertos.entrada.PdfsDeLosParciales pdfs) {
        this.pdfs = pdfs;
    }

    @Override
    @PreAuthorize(PERMISO_LEER)
    public ResponseEntity<PdfsDeLosParciales> consultarPdfsDeLosParciales(String periodo) {
        QuienPideElPdf quien = quien();
        return ResponseEntity.ok(
                new PdfsDeLosParciales(
                        periodo,
                        pdfs.consultar(periodo, quien).stream()
                                .map(PdfDelParcialControlador::respuesta)
                                .toList()));
    }

    @Override
    @PreAuthorize(PERMISO_LEER)
    public ResponseEntity<Resource> descargarPdfDelParcial(String periodo, UUID envio) {
        QuienPideElPdf quien = quien();
        ArchivoDelPdfDelParcial archivo = conAlcance(() -> pdfs.archivo(periodo, envio, quien));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .eTag("\"" + archivo.sha256() + "\"")
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(archivo.nombre())
                                .build()
                                .toString())
                .body(new ByteArrayResource(archivo.contenido()));
    }

    @Override
    @PreAuthorize("hasAuthority('PERMISO_OFERTA:APROBACION')")
    public ResponseEntity<PdfDelParcial> generarPdfDelParcial(String periodo, UUID envio) {
        QuienPideElPdf quien = quien();
        return ResponseEntity.ok(respuesta(conAlcance(() -> pdfs.generar(periodo, envio, quien))));
    }

    // El PDF de otra carrera: 403 común; un envío sin PDF: 404 común.
    private static <T> T conAlcance(Supplier<T> accion) {
        try {
            return accion.get();
        } catch (PdfDeOtraCarrera otra) {
            throw new AccessDeniedException("El PDF es de otra carrera", otra);
        } catch (EnvioSinPdf sinPdf) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    // Quién es y qué carreras alcanza, del token (D-64).
    private static QuienPideElPdf quien() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        List<String> autoridades =
                autenticacion.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList();
        return new QuienPideElPdf(
                autenticacion.getName(),
                AlcanceDeCarrera.propia(autoridades),
                autoridades.contains("PERMISO_" + APROBAR),
                AlcanceDeCarrera.propia(autoridades, APROBAR));
    }

    private static PdfDelParcial respuesta(
            ec.mdd.firma.puertos.entrada.EstadoDelPdfDelParcial estado) {
        PdfDelParcial respuesta =
                new PdfDelParcial(
                        estado.envio(),
                        estado.carrera(),
                        estado.version(),
                        estado.hashParcial(),
                        estado.enviadoPor(),
                        estado.enviadoEn().atOffset(ZoneOffset.UTC),
                        EstadoDelPdfDelParcial.fromValue(estado.estado().name()),
                        estado.acciones().stream().map(AccionDelPdfDelParcial::fromValue).toList());
        estado.motivo().ifPresent(respuesta::motivo);
        estado.pdf()
                .ifPresent(
                        pdf -> {
                            respuesta.sha256(pdf.sha256());
                            respuesta.tamano(pdf.tamano());
                            respuesta.paginas(pdf.paginas());
                        });
        return respuesta;
    }
}
