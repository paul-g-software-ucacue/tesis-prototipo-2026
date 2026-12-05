package ec.mdd.generacion.adaptadores.entrada;

import ec.mdd.generacion.adaptadores.entrada.api.ActividadAjustada;
import ec.mdd.generacion.adaptadores.entrada.api.AjusteDeActividad;
import ec.mdd.generacion.adaptadores.entrada.api.AjusteDePropuesta;
import ec.mdd.generacion.adaptadores.entrada.api.AjusteDelVicerrector;
import ec.mdd.generacion.adaptadores.entrada.api.AjusteRegistrado;
import ec.mdd.generacion.adaptadores.entrada.api.AjustesApi;
import ec.mdd.generacion.adaptadores.entrada.api.AjustesDeLaVersion;
import ec.mdd.generacion.adaptadores.entrada.api.InconsistenciaAjustada;
import ec.mdd.generacion.adaptadores.entrada.api.JustificacionNueva;
import ec.mdd.generacion.adaptadores.entrada.api.MotivoDeVersion;
import ec.mdd.generacion.adaptadores.entrada.api.ResultadoDePropuesta;
import ec.mdd.generacion.adaptadores.entrada.api.ResultadoDelAjusteDePropuesta;
import ec.mdd.generacion.adaptadores.entrada.api.RetiroDeActividadEnAjuste;
import ec.mdd.generacion.adaptadores.entrada.api.RetiroEnAjuste;
import ec.mdd.generacion.adaptadores.entrada.api.TipoDeAjuste;
import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.HorasNoValidas;
import ec.mdd.generacion.dominio.JustificacionObligatoria;
import ec.mdd.generacion.dominio.TipoDeInconsistencia;
import ec.mdd.generacion.puertos.entrada.Ajustado;
import ec.mdd.generacion.puertos.entrada.AjustarDistributivo;
import ec.mdd.generacion.puertos.entrada.AjusteDeOtroRol;
import ec.mdd.generacion.puertos.entrada.AjusteHecho;
import ec.mdd.generacion.puertos.entrada.SolicitudDeAjuste;
import ec.mdd.plataforma.errores.nucleo.DetalleRespuesta;
import ec.mdd.plataforma.errores.nucleo.SolicitudInvalida;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.RestController;

/**
 * El ajuste del Vicerrector en la revisión (F11-H01, D-127). El permiso es el de escribir el
 * distributivo; si además tiene el rol de la etapa lo decide Aprobación, con los roles del token.
 * Sin el rol, el mismo 403 común que sin permiso.
 */
@RestController
class AjustesControlador implements AjustesApi {

    private static final String AJUSTAR = "hasAuthority('PERMISO_DISTRIBUTIVO:ESCRITURA')";
    private static final String LEER =
            "hasAnyAuthority('PERMISO_CONSOLIDACION:LECTURA', 'PERMISO_DISTRIBUTIVO:LECTURA')";
    private static final String ROL = "ROLE_";
    private static final String OTRO_ROL = "El ajuste es del rol de la revisión";

    private final AjustarDistributivo ajustar;

    /** Recibe el caso de uso. */
    AjustesControlador(AjustarDistributivo ajustar) {
        this.ajustar = ajustar;
    }

    @Override
    @PreAuthorize(LEER)
    public ResponseEntity<AjustesDeLaVersion> consultarAjustes(String periodo) {
        ec.mdd.generacion.puertos.entrada.AjustesDeLaVersion version = ajustar.ajustes(periodo);
        AjustesDeLaVersion respuesta =
                new AjustesDeLaVersion(
                        version.version(),
                        version.ajustes().stream().map(AjustesControlador::ajuste).toList());
        version.motivo().ifPresent(uno -> respuesta.setMotivo(MotivoDeVersion.valueOf(uno.name())));
        return ResponseEntity.ok(respuesta);
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<ResultadoDelAjusteDePropuesta> ajustarPropuesta(
            String periodo, String asignatura, String paralelo, AjusteDePropuesta nuevo) {
        Ajustado<ec.mdd.generacion.puertos.entrada.ResultadoDePropuesta> ajustado =
                conElRol(
                        () -> {
                            try {
                                return ajustar.proponer(
                                        solicitud(periodo, nuevo.getMotivo()),
                                        asignatura,
                                        paralelo,
                                        nuevo.getDocente(),
                                        nuevo.getTexto());
                            } catch (JustificacionObligatoria error) {
                                throw new SolicitudInvalida(
                                        List.of(
                                                new DetalleRespuesta(
                                                        "texto",
                                                        "Escribe por qué propones a este docente,"
                                                                + " en 10 a 500 caracteres.")));
                            }
                        });
        ResultadoDePropuesta resultado = DistributivoControlador.resultado(ajustado.resultado());
        ResultadoDelAjusteDePropuesta respuesta =
                new ResultadoDelAjusteDePropuesta(resultado.getGuardada());
        respuesta.setPropuesta(resultado.getPropuesta());
        respuesta.setAdvertencia(resultado.getAdvertencia());
        ajustado.ajuste().ifPresent(uno -> respuesta.setAjuste(registrado(uno)));
        return ResponseEntity.ok(respuesta);
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<AjusteRegistrado> quitarPropuestaEnAjuste(
            String periodo, String asignatura, String paralelo, RetiroEnAjuste retiro) {
        return ResponseEntity.ok(
                registrado(
                        conElRol(
                                () ->
                                        ajustar.quitarPropuesta(
                                                solicitud(periodo, retiro.getMotivo()),
                                                asignatura,
                                                paralelo))));
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<ActividadAjustada> ajustarActividadDeCarrera(
            String periodo,
            String carrera,
            String docente,
            String actividad,
            AjusteDeActividad nuevo) {
        return ResponseEntity.ok(
                actividad(
                        conHoras(
                                () ->
                                        ajustar.asignarActividad(
                                                solicitud(periodo, nuevo.getMotivo()),
                                                carrera,
                                                docente,
                                                actividad,
                                                nuevo.getHoras(),
                                                nuevo.getProyecto()))));
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<AjusteRegistrado> quitarActividadDeCarreraEnAjuste(
            String periodo,
            String carrera,
            String docente,
            String actividad,
            RetiroDeActividadEnAjuste retiro) {
        return ResponseEntity.ok(
                registrado(
                        conElRol(
                                () ->
                                        ajustar.quitarActividad(
                                                solicitud(periodo, retiro.getMotivo()),
                                                carrera,
                                                docente,
                                                actividad,
                                                retiro.getProyecto()))));
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<ActividadAjustada> ajustarActividadDeUnidad(
            String periodo,
            String unidad,
            String docente,
            String actividad,
            AjusteDeActividad nuevo) {
        if (nuevo.getProyecto() == null) {
            throw new SolicitudInvalida(
                    List.of(new DetalleRespuesta("proyecto", "Elige el proyecto.")));
        }
        return ResponseEntity.ok(
                actividad(
                        conHoras(
                                () ->
                                        ajustar.confirmarHorasDeUnidad(
                                                solicitud(periodo, nuevo.getMotivo()),
                                                unidad,
                                                docente,
                                                actividad,
                                                nuevo.getHoras(),
                                                nuevo.getProyecto()))));
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<AjusteRegistrado> quitarActividadDeUnidadEnAjuste(
            String periodo,
            String unidad,
            String docente,
            String actividad,
            RetiroDeActividadEnAjuste retiro) {
        if (retiro.getProyecto() == null) {
            throw new SolicitudInvalida(
                    List.of(new DetalleRespuesta("proyecto", "Elige el proyecto.")));
        }
        return ResponseEntity.ok(
                registrado(
                        conElRol(
                                () ->
                                        ajustar.quitarHorasDeUnidad(
                                                solicitud(periodo, retiro.getMotivo()),
                                                unidad,
                                                docente,
                                                actividad,
                                                retiro.getProyecto()))));
    }

    @Override
    @PreAuthorize(AJUSTAR)
    public ResponseEntity<InconsistenciaAjustada> justificarEnAjuste(
            String periodo, JustificacionNueva nueva) {
        // El texto de la justificación es el motivo del ajuste (FR-016).
        Ajustado<ec.mdd.generacion.dominio.EntradaDelPanel> ajustado =
                conElRol(
                        () ->
                                ajustar.justificar(
                                        solicitud(periodo, nueva.getTexto()),
                                        TipoDeInconsistencia.valueOf(nueva.getTipo().name()),
                                        nueva.getObjeto()));
        InconsistenciaAjustada respuesta =
                new InconsistenciaAjustada(PanelControlador.respuesta(ajustado.resultado()));
        ajustado.ajuste().ifPresent(uno -> respuesta.setAjuste(registrado(uno)));
        return ResponseEntity.ok(respuesta);
    }

    // Sin el rol de la etapa, el 403 común (D-64).
    private static <T> T conElRol(Supplier<T> operacion) {
        try {
            return operacion.get();
        } catch (AjusteDeOtroRol error) {
            throw new AccessDeniedException(OTRO_ROL, error);
        }
    }

    private static Ajustado<ec.mdd.generacion.puertos.entrada.ActividadGuardada> conHoras(
            Supplier<Ajustado<ec.mdd.generacion.puertos.entrada.ActividadGuardada>> operacion) {
        try {
            return conElRol(operacion);
        } catch (HorasNoValidas error) {
            throw new SolicitudInvalida(
                    List.of(
                            new DetalleRespuesta(
                                    "horas",
                                    "Escribe unas horas mayores que 0 y hasta 40, con hasta dos"
                                            + " decimales.")));
        }
    }

    private static ActividadAjustada actividad(
            Ajustado<ec.mdd.generacion.puertos.entrada.ActividadGuardada> ajustado) {
        ActividadAjustada respuesta =
                new ActividadAjustada(
                        ActividadesControlador.asignada(ajustado.resultado().actividad()));
        ajustado.ajuste().ifPresent(uno -> respuesta.setAjuste(registrado(uno)));
        return respuesta;
    }

    private static AjusteRegistrado registrado(AjusteHecho hecho) {
        return new AjusteRegistrado(hecho.id(), hecho.version(), hecho.versionCreada());
    }

    private static AjusteDelVicerrector ajuste(Ajuste uno) {
        AjusteDelVicerrector respuesta =
                new AjusteDelVicerrector(
                        uno.id(),
                        TipoDeAjuste.valueOf(uno.tipo().name()),
                        uno.objeto(),
                        uno.motivo().texto(),
                        uno.por(),
                        uno.en().atOffset(ZoneOffset.UTC));
        respuesta.setCarrera(uno.carrera());
        respuesta.setUnidad(uno.unidad());
        respuesta.setDocente(uno.docente());
        if (!uno.anterior().isEmpty()) {
            respuesta.setAnterior(uno.anterior());
        }
        if (!uno.nuevo().isEmpty()) {
            respuesta.setNuevo(uno.nuevo());
        }
        return respuesta;
    }

    // Quién ajusta, con los roles del token, sin el prefijo, para que Aprobación decida.
    private static SolicitudDeAjuste solicitud(String periodo, String motivo) {
        Authentication autenticacion = DistributivoControlador.autenticacion();
        Set<String> roles =
                autenticacion.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .filter(una -> una.startsWith(ROL))
                        .map(una -> una.substring(ROL.length()))
                        .collect(Collectors.toSet());
        return new SolicitudDeAjuste(periodo, autenticacion.getName(), roles, motivo);
    }
}
