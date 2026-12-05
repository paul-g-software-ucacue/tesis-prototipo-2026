package ec.mdd.validacionocs.adaptadores.entrada;

import ec.mdd.plataforma.errores.nucleo.AlcanceDeCarrera;
import ec.mdd.plataforma.errores.nucleo.CarreraSinIndicar;
import ec.mdd.validacionocs.adaptadores.entrada.api.AccionDelFlujo;
import ec.mdd.validacionocs.adaptadores.entrada.api.AprobacionApi;
import ec.mdd.validacionocs.adaptadores.entrada.api.CongelacionDeLaVersion;
import ec.mdd.validacionocs.adaptadores.entrada.api.DevolucionDeRevisionDelFlujo;
import ec.mdd.validacionocs.adaptadores.entrada.api.DevolucionDelParcial;
import ec.mdd.validacionocs.adaptadores.entrada.api.EstadoDelFlujo;
import ec.mdd.validacionocs.adaptadores.entrada.api.EtapaDelDistributivo;
import ec.mdd.validacionocs.adaptadores.entrada.api.ParcialDelFlujo;
import ec.mdd.validacionocs.adaptadores.entrada.api.PlazoDeLaEtapa;
import ec.mdd.validacionocs.adaptadores.entrada.api.PublicacionDelDistributivo;
import ec.mdd.validacionocs.adaptadores.entrada.api.RechazoEnFirmaDelFlujo;
import ec.mdd.validacionocs.adaptadores.entrada.api.ReformaDelDistributivo;
import ec.mdd.validacionocs.adaptadores.entrada.api.ResolucionDelOcs;
import ec.mdd.validacionocs.adaptadores.entrada.api.SolicitudDeDevolucion;
import ec.mdd.validacionocs.adaptadores.entrada.api.SolicitudDeDevolucionDeRevision;
import ec.mdd.validacionocs.adaptadores.entrada.api.SolicitudDeReforma;
import ec.mdd.validacionocs.adaptadores.entrada.api.TipoDeEtapa;
import ec.mdd.validacionocs.adaptadores.entrada.api.TransicionDelFlujo;
import ec.mdd.validacionocs.adaptadores.entrada.api.UltimoEnvio;
import ec.mdd.validacionocs.dominio.DevolucionDeParcial;
import ec.mdd.validacionocs.dominio.Observacion;
import ec.mdd.validacionocs.dominio.ObservacionInvalida;
import ec.mdd.validacionocs.dominio.ParcialDeOtraCarrera;
import ec.mdd.validacionocs.dominio.RolDeOtraEtapa;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.dominio.Transicion;
import ec.mdd.validacionocs.puertos.entrada.AprobarContenido;
import ec.mdd.validacionocs.puertos.entrada.AvanzarEtapa;
import ec.mdd.validacionocs.puertos.entrada.ConsultarFlujo;
import ec.mdd.validacionocs.puertos.entrada.DescargarResolucion;
import ec.mdd.validacionocs.puertos.entrada.DevolverDesdeLaRevision;
import ec.mdd.validacionocs.puertos.entrada.DevolverParciales;
import ec.mdd.validacionocs.puertos.entrada.EnviarARevision;
import ec.mdd.validacionocs.puertos.entrada.EnviarParcial;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo;
import ec.mdd.validacionocs.puertos.entrada.IniciarReforma;
import ec.mdd.validacionocs.puertos.entrada.PublicarDistributivo;
import ec.mdd.validacionocs.puertos.entrada.RegistrarResolucion;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

/**
 * El flujo del distributivo ({@code contratos/validacionocs/openapi.yaml}, etiqueta {@code
 * Aprobacion}, F12-H02, F10-H03, F12-H05 y F13-H01). El permiso de cada operación lo exige su
 * {@code x-mdd-permiso} (ADR-021); el rol de la etapa y la carrera los exige el dominio con los
 * roles y la carrera del token. Si no corresponden, el mismo 403 común que sin permiso, sin decir
 * qué falta.
 */
@RestController
class FlujoControlador implements AprobacionApi {

    private static final String ROL = "ROLE_";
    private static final String ENVIAR = "OFERTA:APROBACION";

    private final ConsultarFlujo consultar;
    private final EnviarParcial enviar;
    private final AvanzarEtapa avanzar;
    private final EnviarARevision revisar;
    private final DevolverParciales devolver;
    private final AprobarContenido aprobar;
    private final RegistrarResolucion registrar;
    private final DescargarResolucion descargar;
    private final PublicarDistributivo publicar;
    private final IniciarReforma reformar;
    private final DevolverDesdeLaRevision devolverDesdeLaRevision;

    FlujoControlador(
            ConsultarFlujo consultar,
            EnviarParcial enviar,
            AvanzarEtapa avanzar,
            EnviarARevision revisar,
            DevolverParciales devolver,
            AprobarContenido aprobar,
            RegistrarResolucion registrar,
            DescargarResolucion descargar,
            PublicarDistributivo publicar,
            IniciarReforma reformar,
            DevolverDesdeLaRevision devolverDesdeLaRevision) {
        this.consultar = consultar;
        this.enviar = enviar;
        this.avanzar = avanzar;
        this.revisar = revisar;
        this.devolver = devolver;
        this.aprobar = aprobar;
        this.registrar = registrar;
        this.descargar = descargar;
        this.publicar = publicar;
        this.reformar = reformar;
        this.devolverDesdeLaRevision = devolverDesdeLaRevision;
    }

    @Override
    @PreAuthorize(
            "hasAnyAuthority('PERMISO_DISTRIBUTIVO:LECTURA', 'PERMISO_OFERTA:LECTURA',"
                    + " 'PERMISO_PROYECTOS:LECTURA')")
    public ResponseEntity<EstadoDelFlujo> consultarFlujo(String periodo) {
        // Al consultar, sin carrera indicada solo no ve acciones; el error es al enviar.
        return ResponseEntity.ok(respuesta(consultar.flujo(periodo, solicitante(true))));
    }

    @Override
    @PreAuthorize("hasAuthority('PERMISO_OFERTA:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> enviarParcial(String periodo, String carrera) {
        Solicitante quien = solicitante(false);
        return ResponseEntity.ok(
                respuesta(sinPermiso(() -> enviar.enviar(periodo, carrera, quien))));
    }

    @Override
    public ResponseEntity<EstadoDelFlujo> avanzarEtapa(String periodo) {
        Solicitante quien = solicitante(true);
        return ResponseEntity.ok(respuesta(sinPermiso(() -> avanzar.avanzar(periodo, quien))));
    }

    // F10-H03: el permiso de la matriz D-16 y, en el dominio, el rol de EN_CONSOLIDACION.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_CONSOLIDACION:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> enviarARevision(String periodo) {
        Solicitante quien = solicitante(true);
        return ResponseEntity.ok(
                respuesta(sinPermiso(() -> revisar.enviarARevision(periodo, quien))));
    }

    // F12-H05: el permiso de la matriz D-16 (aprobación incluye devolver) y, en el dominio, el rol
    // de EN_CONSOLIDACION. La observación se valida al armar cada devolución (research §10).
    @Override
    @PreAuthorize("hasAuthority('PERMISO_CONSOLIDACION:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> devolverParciales(
            String periodo, SolicitudDeDevolucion solicitud) {
        Solicitante quien = solicitante(true);
        List<DevolucionDeParcial> devoluciones =
                solicitud.getDevoluciones().stream()
                        .map(una -> DevolucionDeParcial.de(una.getCarrera(), una.getObservacion()))
                        .toList();
        return ResponseEntity.ok(
                respuesta(sinPermiso(() -> devolver.devolver(periodo, devoluciones, quien))));
    }

    // F13-H01: el permiso de la matriz D-16 (el Rector también lo tiene) y, en el dominio, el rol
    // de
    // EN_REVISION_VRA en la copia de la configuración. Sin cuerpo: no lleva comentario.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> aprobarContenido(String periodo) {
        Solicitante quien = solicitante(true);
        return ResponseEntity.ok(
                respuesta(sinPermiso(() -> aprobar.aprobarContenido(periodo, quien))));
    }

    // F15-H01, D-107: solo el rol de EN_OCS en la copia de la configuración; registrar es aprobar.
    // El PDF llega entero: el proceso corta en 11 MB y el dominio, en 10.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_RESOLUCION_OCS:ESCRITURA')")
    public ResponseEntity<EstadoDelFlujo> registrarResolucion(
            String periodo,
            String numero,
            java.time.LocalDate fecha,
            org.springframework.web.multipart.MultipartFile archivo) {
        Solicitante quien = solicitante(true);
        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (java.io.IOException error) {
            throw new java.io.UncheckedIOException("No se pudo leer el archivo recibido", error);
        }
        return ResponseEntity.ok(
                respuesta(
                        sinPermiso(
                                () ->
                                        registrar.registrar(
                                                periodo,
                                                numero,
                                                fecha,
                                                archivo.getOriginalFilename(),
                                                bytes,
                                                quien))));
    }

    // F18-H01, D-111: el permiso de la matriz D-16 y, en el dominio, el rol de APROBADO.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_PUBLICACION:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> publicarDistributivo(String periodo) {
        Solicitante quien = solicitante(true);
        return ResponseEntity.ok(respuesta(sinPermiso(() -> publicar.publicar(periodo, quien))));
    }

    // F18-H02, D-113: el permiso de la matriz D-16 y, en el dominio, el rol de EN_REVISION_VRA.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> iniciarReforma(
            String periodo, SolicitudDeReforma solicitud) {
        Solicitante quien = solicitante(true);
        return ResponseEntity.ok(
                respuesta(
                        sinPermiso(() -> reformar.iniciar(periodo, solicitud.getMotivo(), quien))));
    }

    // F11-H02, D-129: el permiso de la matriz D-16 y, en el dominio, el rol de EN_REVISION_VRA. La
    // observación se valida al armarla, antes del dominio, como en la devolución de parciales.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:APROBACION')")
    public ResponseEntity<EstadoDelFlujo> devolverDesdeLaRevision(
            String periodo, SolicitudDeDevolucionDeRevision solicitud) {
        Solicitante quien = solicitante(true);
        Observacion observacion;
        try {
            observacion = new Observacion(solicitud.getObservacion());
        } catch (IllegalArgumentException invalida) {
            throw new ObservacionInvalida();
        }
        return ResponseEntity.ok(
                respuesta(
                        sinPermiso(
                                () ->
                                        devolverDesdeLaRevision.devolverDesdeLaRevision(
                                                periodo, observacion, quien))));
    }

    // F15-H01: con el permiso de leer la resolución (D-16, D-107), el PDF con su nombre.
    @Override
    @PreAuthorize("hasAuthority('PERMISO_RESOLUCION_OCS:LECTURA')")
    public ResponseEntity<org.springframework.core.io.Resource> descargarResolucion(
            String periodo) {
        DescargarResolucion.ArchivoDeLaResolucion archivo = descargar.descargar(periodo);
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .header(
                        org.springframework.http.HttpHeaders.CONTENT_DISPOSITION,
                        org.springframework.http.ContentDisposition.attachment()
                                .filename(archivo.nombre(), java.nio.charset.StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(new org.springframework.core.io.ByteArrayResource(archivo.contenido()));
    }

    private static FlujoDelDistributivo sinPermiso(Supplier<FlujoDelDistributivo> caso) {
        try {
            return caso.get();
        } catch (RolDeOtraEtapa | ParcialDeOtraCarrera error) {
            throw new AccessDeniedException("No mueve esta etapa", error);
        }
    }

    // Quién es, sus roles y, si solo puede lo propio al enviar, su carrera (D-64).
    private static Solicitante solicitante(boolean sinCarreraEsVacia) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        List<String> autoridades =
                autenticacion.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList();
        Set<String> roles =
                autoridades.stream()
                        .filter(una -> una.startsWith(ROL))
                        .map(una -> una.substring(ROL.length()))
                        .collect(Collectors.toSet());
        Optional<String> carrera;
        try {
            carrera = AlcanceDeCarrera.propia(autoridades, ENVIAR);
        } catch (CarreraSinIndicar sinCarrera) {
            if (!sinCarreraEsVacia) {
                throw sinCarrera;
            }
            carrera = Optional.of("");
        }
        return new Solicitante(autenticacion.getName(), roles, carrera);
    }

    private static EstadoDelFlujo respuesta(FlujoDelDistributivo flujo) {
        EstadoDelFlujo respuesta =
                new EstadoDelFlujo(
                        flujo.periodo(),
                        TipoDeEtapa.fromValue(flujo.etapa().name()),
                        flujo.nombreDeEtapa(),
                        flujo.version(),
                        flujo.parciales().stream().map(FlujoControlador::parcial).toList(),
                        flujo.acciones().stream()
                                .map(accion -> AccionDelFlujo.fromValue(accion.name()))
                                .toList(),
                        flujo.transiciones().stream().map(FlujoControlador::transicion).toList());
        flujo.congelacion()
                .ifPresent(
                        una ->
                                respuesta.congelacion(
                                        new CongelacionDeLaVersion(
                                                una.version(),
                                                una.hash(),
                                                una.quien(),
                                                una.momento().atOffset(ZoneOffset.UTC))));
        flujo.rechazoEnFirma()
                .ifPresent(
                        una -> {
                            RechazoEnFirmaDelFlujo rechazo =
                                    new RechazoEnFirmaDelFlujo(
                                            una.orden(),
                                            una.rol(),
                                            una.por(),
                                            una.en().atOffset(ZoneOffset.UTC),
                                            una.observacion(),
                                            una.versionAnulada());
                            // F12-H04: la versión nueva, si ya existe.
                            una.versionNueva().ifPresent(rechazo::versionNueva);
                            respuesta.rechazoEnFirma(rechazo);
                        });
        // F15-H01: la resolución, solo a quien tiene el permiso de leerla (D-16, D-107).
        if (puedeLeerLaResolucion()) {
            flujo.resolucion()
                    .ifPresent(
                            una ->
                                    respuesta.resolucion(
                                            new ResolucionDelOcs(
                                                    una.numero(),
                                                    una.fecha(),
                                                    una.registradaPor(),
                                                    una.registradaEn().atOffset(ZoneOffset.UTC),
                                                    una.sha256(),
                                                    una.nombre(),
                                                    una.tamano())));
        }
        // F18-H01: la publicación, para todo el que lee el flujo (D-111).
        flujo.publicacion()
                .ifPresent(
                        una ->
                                respuesta.publicacion(
                                        new PublicacionDelDistributivo(
                                                una.version(),
                                                una.publicadaPor(),
                                                una.publicadaEn().atOffset(ZoneOffset.UTC))));
        // F18-H02: la reforma en curso, para todo el que lee el flujo (D-113).
        flujo.reforma()
                .ifPresent(
                        una ->
                                respuesta.reforma(
                                        new ReformaDelDistributivo(
                                                una.versionPublicada(),
                                                una.version(),
                                                una.motivo(),
                                                una.iniciadaPor(),
                                                una.iniciadaEn().atOffset(ZoneOffset.UTC))));
        // F11-H02, D-129: la observación del Vicerrector, para todo el que lee el flujo.
        flujo.devolucionDeRevision()
                .ifPresent(
                        una ->
                                respuesta.devolucionDeRevision(
                                        new DevolucionDeRevisionDelFlujo(
                                                una.por(),
                                                una.en().atOffset(ZoneOffset.UTC),
                                                una.observacion())));
        // F12-H03: el plazo de la etapa actual y las etapas activas, para todo el que lee el flujo.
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
        respuesta.etapas(
                flujo.etapas().stream()
                        .map(
                                una -> {
                                    EtapaDelDistributivo etapa =
                                            new EtapaDelDistributivo(
                                                    TipoDeEtapa.fromValue(una.etapa().name()),
                                                    una.nombre(),
                                                    una.actual());
                                    una.plazoDias().ifPresent(etapa::plazoDias);
                                    return etapa;
                                })
                        .toList());
        return respuesta;
    }

    private static boolean puedeLeerLaResolucion() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(
                        autoridad ->
                                "PERMISO_RESOLUCION_OCS:LECTURA".equals(autoridad.getAuthority()));
    }

    private static ParcialDelFlujo parcial(FlujoDelDistributivo.Parcial parcial) {
        ParcialDelFlujo respuesta =
                new ParcialDelFlujo(
                        parcial.carrera(), parcial.enviado(), parcial.pendienteDeConfirmar());
        parcial.enviadoPor().ifPresent(respuesta::enviadoPor);
        parcial.enviadoEn().ifPresent(en -> respuesta.enviadoEn(en.atOffset(ZoneOffset.UTC)));
        // F09-H01, D-126: el id del último envío, que es el de su PDF en Firma.
        parcial.ultimoEnvio()
                .ifPresent(una -> respuesta.ultimoEnvio(new UltimoEnvio(una.id(), una.conPdf())));
        parcial.devolucion()
                .ifPresent(
                        una ->
                                respuesta.devolucion(
                                        new DevolucionDelParcial(
                                                una.por(),
                                                una.en().atOffset(ZoneOffset.UTC),
                                                una.observacion())));
        return respuesta;
    }

    private static TransicionDelFlujo transicion(Transicion transicion) {
        TransicionDelFlujo respuesta =
                new TransicionDelFlujo(
                        TransicionDelFlujo.TipoEnum.fromValue(transicion.tipo().name()),
                        TipoDeEtapa.fromValue(transicion.desde().name()),
                        TipoDeEtapa.fromValue(transicion.hacia().name()),
                        transicion.version(),
                        transicion.hash(),
                        transicion.quien(),
                        transicion.momento().atOffset(ZoneOffset.UTC));
        transicion.carrera().ifPresent(respuesta::carrera);
        // F11-H02: la observación de la devolución desde la revisión queda en el historial.
        transicion
                .observacionDeRevision()
                .map(Observacion::texto)
                .ifPresent(respuesta::observacion);
        return respuesta;
    }
}
