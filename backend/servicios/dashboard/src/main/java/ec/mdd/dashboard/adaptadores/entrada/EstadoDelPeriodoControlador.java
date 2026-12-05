package ec.mdd.dashboard.adaptadores.entrada;

import ec.mdd.dashboard.adaptadores.entrada.api.EstadoDelPeriodoApi;
import ec.mdd.dashboard.adaptadores.entrada.api.PlazoDelPeriodo;
import ec.mdd.dashboard.adaptadores.entrada.api.PublicacionDelPeriodo;
import ec.mdd.dashboard.adaptadores.entrada.api.RechazoEnFirmaDelPeriodo;
import ec.mdd.dashboard.adaptadores.entrada.api.ReformaDelPeriodo;
import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.FirmasDelPeriodo;
import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.puertos.entrada.ConsultarEstadoDelPeriodo;
import ec.mdd.plataforma.errores.nucleo.AlcanceDeCarrera;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.RestController;

/**
 * El estado del periodo (F02-H03, D-17, D-130). Lo abre quien lee el distributivo sobre toda la
 * institución: con la lectura solo sobre lo propio, como el coordinador, responde el 403 común. Los
 * nombres de los DTO generados coinciden con los del dominio, así que estos van con su paquete.
 */
@RestController
class EstadoDelPeriodoControlador implements EstadoDelPeriodoApi {

    private static final String LECTURA = "DISTRIBUTIVO:LECTURA";

    private final ConsultarEstadoDelPeriodo consultar;

    EstadoDelPeriodoControlador(ConsultarEstadoDelPeriodo consultar) {
        this.consultar = consultar;
    }

    @Override
    @PreAuthorize("hasAuthority('PERMISO_DISTRIBUTIVO:LECTURA')")
    public ResponseEntity<ec.mdd.dashboard.adaptadores.entrada.api.EstadoDelPeriodo>
            consultarEstadoDelPeriodo(String periodo) {
        if (!AlcanceDeCarrera.sobreTodo(autoridades(), LECTURA)) {
            throw new AccessDeniedException("El estado del periodo es de toda la institución");
        }
        return ResponseEntity.ok(respuesta(consultar.estado(periodo)));
    }

    private static Set<String> autoridades() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
    }

    private static ec.mdd.dashboard.adaptadores.entrada.api.EstadoDelPeriodo respuesta(
            ec.mdd.dashboard.dominio.EstadoDelPeriodo estado) {
        Set<ec.mdd.dashboard.adaptadores.entrada.api.Seccion> sinCargar =
                EnumSet.noneOf(ec.mdd.dashboard.adaptadores.entrada.api.Seccion.class);
        estado.seccionesSinCargar().stream()
                .sorted()
                .map(una -> ec.mdd.dashboard.adaptadores.entrada.api.Seccion.fromValue(una.name()))
                .forEach(sinCargar::add);
        ec.mdd.dashboard.adaptadores.entrada.api.EstadoDelPeriodo respuesta =
                new ec.mdd.dashboard.adaptadores.entrada.api.EstadoDelPeriodo(
                        estado.periodo(),
                        estado.consultadoEn().atOffset(ZoneOffset.UTC),
                        estado.creado(),
                        sinCargar);
        estado.distributivo()
                .map(EstadoDelPeriodoControlador::distributivo)
                .ifPresent(respuesta::distributivo);
        estado.firmas().map(EstadoDelPeriodoControlador::firmas).ifPresent(respuesta::firmas);
        estado.inconsistencias()
                .map(EstadoDelPeriodoControlador::inconsistencias)
                .ifPresent(respuesta::inconsistencias);
        return respuesta;
    }

    private static ec.mdd.dashboard.adaptadores.entrada.api.DistributivoDelPeriodo distributivo(
            DistributivoDelPeriodo distributivo) {
        ec.mdd.dashboard.adaptadores.entrada.api.DistributivoDelPeriodo respuesta =
                new ec.mdd.dashboard.adaptadores.entrada.api.DistributivoDelPeriodo(
                        distributivo.etapa(),
                        distributivo.nombreDeEtapa(),
                        distributivo.version(),
                        distributivo.parciales().stream()
                                .map(
                                        parcial ->
                                                new ec.mdd.dashboard.adaptadores.entrada.api
                                                        .ParcialDeCarrera(
                                                        parcial.carrera(),
                                                        parcial.nombre(),
                                                        ec.mdd.dashboard.adaptadores.entrada.api
                                                                .ParcialDeCarrera.EstadoEnum
                                                                .fromValue(
                                                                        parcial.estado().name())))
                                .toList());
        distributivo
                .plazo()
                .ifPresent(
                        plazo ->
                                respuesta.plazo(
                                        new PlazoDelPeriodo(
                                                plazo.fechaLimite(),
                                                PlazoDelPeriodo.EstadoEnum.fromValue(
                                                        plazo.estado().name()))));
        distributivo
                .rechazoEnFirma()
                .ifPresent(
                        rechazo -> {
                            RechazoEnFirmaDelPeriodo modelo =
                                    new RechazoEnFirmaDelPeriodo(
                                            rechazo.orden(),
                                            rechazo.rol(),
                                            rechazo.por(),
                                            rechazo.en().atOffset(ZoneOffset.UTC),
                                            rechazo.versionAnulada());
                            rechazo.versionNueva().ifPresent(modelo::versionNueva);
                            respuesta.rechazoEnFirma(modelo);
                        });
        distributivo
                .publicacion()
                .ifPresent(
                        una ->
                                respuesta.publicacion(
                                        new PublicacionDelPeriodo(
                                                una.version(), una.en().atOffset(ZoneOffset.UTC))));
        distributivo
                .reforma()
                .ifPresent(
                        una ->
                                respuesta.reforma(
                                        new ReformaDelPeriodo(
                                                una.versionPublicada(),
                                                una.version(),
                                                una.iniciadaEn().atOffset(ZoneOffset.UTC))));
        return respuesta;
    }

    private static ec.mdd.dashboard.adaptadores.entrada.api.FirmasDelPeriodo firmas(
            FirmasDelPeriodo firmas) {
        ec.mdd.dashboard.adaptadores.entrada.api.FirmasDelPeriodo respuesta =
                new ec.mdd.dashboard.adaptadores.entrada.api.FirmasDelPeriodo(
                        ec.mdd.dashboard.adaptadores.entrada.api.FirmasDelPeriodo.DocumentoEnum
                                .fromValue(firmas.documento().name()),
                        firmas.anulado(),
                        firmas.pendientes(),
                        firmas.cadena().stream().map(EstadoDelPeriodoControlador::paso).toList());
        firmas.version().ifPresent(respuesta::version);
        return respuesta;
    }

    private static ec.mdd.dashboard.adaptadores.entrada.api.PasoDeFirma paso(PasoDeFirma paso) {
        ec.mdd.dashboard.adaptadores.entrada.api.PasoDeFirma modelo =
                new ec.mdd.dashboard.adaptadores.entrada.api.PasoDeFirma(
                        paso.orden(),
                        paso.rotulo(),
                        ec.mdd.dashboard.adaptadores.entrada.api.PasoDeFirma.EstadoEnum.fromValue(
                                paso.estado().name()));
        paso.firmante().ifPresent(modelo::firmante);
        paso.firmadoEn().ifPresent(momento -> modelo.firmadoEn(momento.atOffset(ZoneOffset.UTC)));
        return modelo;
    }

    private static ec.mdd.dashboard.adaptadores.entrada.api.InconsistenciasAbiertas inconsistencias(
            InconsistenciasAbiertas abiertas) {
        return new ec.mdd.dashboard.adaptadores.entrada.api.InconsistenciasAbiertas(
                abiertas.version(), abiertas.duras(), abiertas.blandas(), abiertas.total());
    }
}
