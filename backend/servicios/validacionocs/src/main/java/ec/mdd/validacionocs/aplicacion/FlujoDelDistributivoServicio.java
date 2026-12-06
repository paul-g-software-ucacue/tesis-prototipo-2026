package ec.mdd.validacionocs.aplicacion;

import ec.mdd.validacionocs.dominio.CondicionesDeRevision;
import ec.mdd.validacionocs.dominio.DevolucionDeParcial;
import ec.mdd.validacionocs.dominio.EstadoDeEnvio;
import ec.mdd.validacionocs.dominio.EstadoDelPeriodo;
import ec.mdd.validacionocs.dominio.EtapaDelProceso;
import ec.mdd.validacionocs.dominio.Observacion;
import ec.mdd.validacionocs.dominio.ParcialesPendientes;
import ec.mdd.validacionocs.dominio.Plazo;
import ec.mdd.validacionocs.dominio.PlazosDeEtapas;
import ec.mdd.validacionocs.dominio.ProcesoAprobacion;
import ec.mdd.validacionocs.dominio.RecorridoDelProceso;
import ec.mdd.validacionocs.dominio.Solicitante;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.dominio.TipoDeTransicion;
import ec.mdd.validacionocs.dominio.Transicion;
import ec.mdd.validacionocs.puertos.entrada.AprobarContenido;
import ec.mdd.validacionocs.puertos.entrada.AvanzarEtapa;
import ec.mdd.validacionocs.puertos.entrada.ConsultarFlujo;
import ec.mdd.validacionocs.puertos.entrada.ConsultarRecorrido;
import ec.mdd.validacionocs.puertos.entrada.DevolverDesdeLaRevision;
import ec.mdd.validacionocs.puertos.entrada.DevolverParciales;
import ec.mdd.validacionocs.puertos.entrada.EnviarARevision;
import ec.mdd.validacionocs.puertos.entrada.EnviarParcial;
import ec.mdd.validacionocs.puertos.entrada.FlujoDelDistributivo;
import ec.mdd.validacionocs.puertos.entrada.PeriodoCerrado;
import ec.mdd.validacionocs.puertos.entrada.PeriodoNoEncontrado;
import ec.mdd.validacionocs.puertos.entrada.SinDistributivo;
import ec.mdd.validacionocs.puertos.salida.AvisoDeFirma;
import ec.mdd.validacionocs.puertos.salida.AvisoDeParcialEnviado;
import ec.mdd.validacionocs.puertos.salida.CambioDeFlujo;
import ec.mdd.validacionocs.puertos.salida.DatosDelPeriodo;
import ec.mdd.validacionocs.puertos.salida.Distributivo;
import ec.mdd.validacionocs.puertos.salida.Distributivo.DistributivoActual;
import ec.mdd.validacionocs.puertos.salida.Distributivo.ParcialEnviadoEnGeneracion;
import ec.mdd.validacionocs.puertos.salida.Distributivo.VersionCongeladaEnAprobacion;
import ec.mdd.validacionocs.puertos.salida.NotificacionDeTransiciones;
import ec.mdd.validacionocs.puertos.salida.RegistroDeCambios;
import ec.mdd.validacionocs.puertos.salida.RepositorioProceso;
import ec.mdd.validacionocs.puertos.salida.Transaccion;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * El flujo del distributivo (F12-H02): consultarlo, enviar el parcial de una carrera y el avance
 * genérico; desde F10-H03, enviar el consolidado a revisión, sin notificar (D-97); desde F12-H05,
 * devolver parciales desde EN_CONSOLIDACION, sin notificar (D-98); desde F13-H01, aprobar el
 * contenido y congelar la versión, sin notificar (D-100). Las reglas son de {@link
 * ProcesoAprobacion}; este servicio coordina con Generación y con la bitácora.
 *
 * <p>Enviar son dos transacciones, una por servicio (principio V, research §2): primero Generación
 * marca el parcial y calcula su hash, en la suya; después se registra la transición y, si era el
 * último, el paso de etapa, en la de Validación OCS, con su entrada en la bitácora (D-95). Si la
 * segunda falla, reenviar la completa con el mismo hash: Generación es idempotente. Antes de tocar
 * Generación, {@link ProcesoAprobacion#validarEnvio} rechaza lo que no cabe (FR-013).
 */
public final class FlujoDelDistributivoServicio
        implements ConsultarFlujo,
                ConsultarRecorrido,
                EnviarParcial,
                AvanzarEtapa,
                EnviarARevision,
                DevolverParciales,
                DevolverDesdeLaRevision,
                AprobarContenido {

    private final Distributivo distributivo;
    private final RepositorioProceso procesos;
    private final EtapasAlCrearse etapas;
    private final DatosDelPeriodo datos;
    private final RegistroDeCambios registro;
    private final Transaccion transaccion;
    private final Clock reloj;
    private final AvisoDeFirma aviso;
    private final NotificacionDeTransiciones notificacion;
    private final AvisoDeParcialEnviado avisoDeEnvio;

    /**
     * Recibe los puertos, las etapas al crearse, el reloj, el aviso de firma (F13-H02), la
     * notificación de cada transición (F16-H01) y el aviso de cada envío (F09-H01).
     */
    public FlujoDelDistributivoServicio(
            Distributivo distributivo,
            RepositorioProceso procesos,
            EtapasAlCrearse etapas,
            DatosDelPeriodo datos,
            RegistroDeCambios registro,
            Transaccion transaccion,
            Clock reloj,
            AvisoDeFirma aviso,
            NotificacionDeTransiciones notificacion,
            AvisoDeParcialEnviado avisoDeEnvio) {
        this.distributivo = distributivo;
        this.procesos = procesos;
        this.etapas = etapas;
        this.datos = datos;
        this.registro = registro;
        this.transaccion = transaccion;
        this.reloj = reloj;
        this.aviso = aviso;
        this.notificacion = notificacion;
        this.avisoDeEnvio = avisoDeEnvio;
    }

    @Override
    public FlujoDelDistributivo flujo(String periodo, Solicitante quien) {
        DistributivoActual actual = actual(periodo);
        ProcesoAprobacion proceso = transaccion.ejecutar(() -> proceso(periodo, actual, false));
        return vista(proceso, actual, quien);
    }

    // Lee el proceso como la consulta del flujo; los plazos con los días de la configuración que
    // regía al crear el distributivo (D-114) y el día de hoy en la zona del proceso.
    @Override
    public RecorridoDelProceso recorrido(String periodo) {
        DistributivoActual actual = actual(periodo);
        ProcesoAprobacion proceso = transaccion.ejecutar(() -> proceso(periodo, actual, false));
        PlazosDeEtapas plazos = etapas.plazos(proceso.periodo(), proceso.distributivoCreadoEn());
        return RecorridoDelProceso.de(
                proceso, plazos, LocalDate.ofInstant(reloj.instant(), ProcesoAprobacion.ZONA));
    }

    @Override
    public FlujoDelDistributivo enviar(String periodo, String carrera, Solicitante quien) {
        exigirAbierto(periodo);
        DistributivoActual antes = actual(periodo);
        ProcesoAprobacion leido = transaccion.ejecutar(() -> proceso(periodo, antes, false));
        leido.validarEnvio(carrera, quien);
        ParcialEnviadoEnGeneracion marcado = distributivo.marcarEnviado(periodo, carrera);
        // F13-H01, D-100: si el último parcial lleva el distributivo a la firma, congela antes.
        String hashDelDistributivo =
                leido.esElUltimoParcial(carrera) && leido.congelaAlAvanzar()
                        ? distributivo.congelar(periodo).hash()
                        : distributivo.hash(periodo);
        DistributivoActual despues = actual(periodo);
        Instant ahora = reloj.instant();
        ProcesoAprobacion proceso =
                transaccion.ejecutar(
                        () -> {
                            ProcesoAprobacion bloqueado = proceso(periodo, despues, true);
                            List<Transicion> nuevas =
                                    bloqueado.enviarParcial(
                                            carrera,
                                            quien,
                                            marcado.version(),
                                            marcado.hash(),
                                            hashDelDistributivo,
                                            ahora);
                            procesos.guardar(bloqueado, nuevas);
                            avisarEnvios(periodo, nuevas);
                            notificacion.notificar(bloqueado, nuevas);
                            avisarSiEntraEnFirma(bloqueado, nuevas);
                            nuevas.forEach(
                                    una ->
                                            registro.registrar(
                                                    cambio(periodo, una, Optional.empty())));
                            return bloqueado;
                        });
        return vista(proceso, despues, quien);
    }

    @Override
    public FlujoDelDistributivo avanzar(String periodo, Solicitante quien) {
        exigirAbierto(periodo);
        DistributivoActual actual = actual(periodo);
        ProcesoAprobacion leido = transaccion.ejecutar(() -> proceso(periodo, actual, false));
        leido.validarAvance(quien);
        String hashDelDistributivo = hashAlAvanzar(periodo, leido);
        Instant ahora = reloj.instant();
        ProcesoAprobacion proceso =
                transaccion.ejecutar(
                        () -> {
                            ProcesoAprobacion bloqueado = proceso(periodo, actual, true);
                            List<Transicion> nuevas =
                                    bloqueado.avanzar(
                                            quien, actual.version(), hashDelDistributivo, ahora);
                            procesos.guardar(bloqueado, nuevas);
                            notificacion.notificar(bloqueado, nuevas);
                            avisarSiEntraEnFirma(bloqueado, nuevas);
                            nuevas.forEach(
                                    una ->
                                            registro.registrar(
                                                    cambio(periodo, una, Optional.empty())));
                            return bloqueado;
                        });
        return vista(proceso, actual, quien);
    }

    // F10-H03, research §2: primero lo que no necesita a Generación; después las condiciones, fuera
    // de una transacción porque el panel llama a Datos (D-83), y en cada envío (FR-008); al final,
    // con el proceso bloqueado, el agregado vuelve a comprobar y registra.
    @Override
    public FlujoDelDistributivo enviarARevision(String periodo, Solicitante quien) {
        exigirAbierto(periodo);
        DistributivoActual actual = actual(periodo);
        ProcesoAprobacion leido = transaccion.ejecutar(() -> proceso(periodo, actual, false));
        leido.validarRevision(quien);
        // F12-H05, research §2: una devolución que Generación marcó y Aprobación no registró deja
        // el parcial editable; no pasa a revisión hasta que se complete.
        if (actual.enviados().containsValue(false)) {
            throw new ParcialesPendientes();
        }
        CondicionesDeRevision condiciones = distributivo.condicionesDeRevision(periodo);
        // F13-H01, research §3: con EN_REVISION_VRA desactivada el envío llega a la firma; congela
        // solo si el envío cabe.
        if (leido.congelaAlAvanzar()) {
            leido.validarRevision(quien, condiciones);
        }
        String hashDelDistributivo = hashAlAvanzar(periodo, leido);
        ProcesoAprobacion proceso =
                transaccion.ejecutar(
                        () -> {
                            ProcesoAprobacion bloqueado = proceso(periodo, actual, true);
                            // #215, research §2: el momento, ya con el bloqueo. Si el envío esperó
                            // a una operación de Generación sobre el consolidado, queda después.
                            Instant ahora = reloj.instant();
                            List<Transicion> nuevas =
                                    bloqueado.enviarARevision(
                                            quien,
                                            condiciones,
                                            actual.version(),
                                            hashDelDistributivo,
                                            ahora);
                            procesos.guardar(bloqueado, nuevas);
                            notificacion.notificar(bloqueado, nuevas);
                            avisarSiEntraEnFirma(bloqueado, nuevas);
                            nuevas.forEach(
                                    una ->
                                            registro.registrar(
                                                    cambio(periodo, una, condiciones.informe())));
                            return bloqueado;
                        });
        return vista(proceso, actual, quien);
    }

    // F12-H05, research §2: como enviar un parcial. Primero el dominio sin cambiar nada; después
    // Generación marca los parciales, todos o ninguno, en su transacción; al final, con el proceso
    // bloqueado, el agregado vuelve a comprobar y registra. Si la última falla, repetir la
    // devolución la completa: Generación es idempotente.
    @Override
    public FlujoDelDistributivo devolver(
            String periodo, List<DevolucionDeParcial> devoluciones, Solicitante quien) {
        exigirAbierto(periodo);
        DistributivoActual antes = actual(periodo);
        transaccion
                .ejecutar(() -> proceso(periodo, antes, false))
                .validarDevolucion(quien, devoluciones);
        int version =
                distributivo.marcarDevueltos(
                        periodo, devoluciones.stream().map(DevolucionDeParcial::carrera).toList());
        String hashDelDistributivo = distributivo.hash(periodo);
        DistributivoActual despues = actual(periodo);
        Instant ahora = reloj.instant();
        ProcesoAprobacion proceso =
                transaccion.ejecutar(
                        () -> {
                            ProcesoAprobacion bloqueado = proceso(periodo, despues, true);
                            List<Transicion> nuevas =
                                    bloqueado.devolver(
                                            quien,
                                            devoluciones,
                                            version,
                                            hashDelDistributivo,
                                            ahora);
                            procesos.guardar(bloqueado, nuevas);
                            notificacion.notificar(bloqueado, nuevas);
                            avisarSiEntraEnFirma(bloqueado, nuevas);
                            nuevas.forEach(
                                    una ->
                                            registro.registrar(
                                                    cambio(periodo, una, Optional.empty())));
                            return bloqueado;
                        });
        return vista(proceso, despues, quien);
    }

    // F13-H01, research §1: como enviar un parcial. Primero el dominio sin cambiar nada; después
    // Generación congela la versión en su transacción, de forma idempotente; al final, con el
    // proceso bloqueado, el agregado vuelve a comprobar y registra el paso a CONGELADO_EN_FIRMA con
    // la versión y el hash que devolvió Generación. Si la última falla, volver a aprobar la
    // completa. Dos aprobaciones a la vez: la segunda espera el bloqueo y el agregado la rechaza.
    @Override
    public FlujoDelDistributivo aprobarContenido(String periodo, Solicitante quien) {
        exigirAbierto(periodo);
        DistributivoActual actual = actual(periodo);
        ProcesoAprobacion leido = transaccion.ejecutar(() -> proceso(periodo, actual, false));
        leido.validarAprobacion(quien);
        // F11-H01, D-127: los ajustes cambian el contenido durante la revisión; MD-07 se exige otra
        // vez antes de congelar, para que un rechazo no deje la versión congelada.
        leido.validarAprobacion(quien, distributivo.condicionesDeRevision(periodo));
        VersionCongeladaEnAprobacion congelada = distributivo.congelar(periodo);
        ProcesoAprobacion proceso =
                transaccion.ejecutar(
                        () -> {
                            ProcesoAprobacion bloqueado = proceso(periodo, actual, true);
                            Instant ahora = reloj.instant();
                            List<Transicion> nuevas =
                                    bloqueado.aprobarContenido(
                                            quien, congelada.version(), congelada.hash(), ahora);
                            procesos.guardar(bloqueado, nuevas);
                            notificacion.notificar(bloqueado, nuevas);
                            avisarSiEntraEnFirma(bloqueado, nuevas);
                            nuevas.forEach(
                                    una ->
                                            registro.registrar(
                                                    cambio(periodo, una, Optional.empty())));
                            return bloqueado;
                        });
        return vista(proceso, actual, quien);
    }

    // F11-H02, D-129: sin orden a Generación, porque no hay versión nueva ni parciales que marcar.
    // Primero el dominio sin bloqueo, para que un intento rechazado no lea el hash. Después, con
    // el proceso bloqueado (D-83), el agregado comprueba otra vez: de dos operaciones simultáneas,
    // la segunda encuentra el distributivo fuera de la revisión.
    @Override
    public FlujoDelDistributivo devolverDesdeLaRevision(
            String periodo, Observacion observacion, Solicitante quien) {
        exigirAbierto(periodo);
        DistributivoActual actual = actual(periodo);
        transaccion
                .ejecutar(() -> proceso(periodo, actual, false))
                .validarDevolucionDeRevision(quien);
        String hashDelDistributivo = distributivo.hash(periodo);
        ProcesoAprobacion proceso =
                transaccion.ejecutar(
                        () -> {
                            ProcesoAprobacion bloqueado = proceso(periodo, actual, true);
                            List<Transicion> nuevas =
                                    bloqueado.devolverDeRevision(
                                            quien,
                                            observacion,
                                            actual.version(),
                                            hashDelDistributivo,
                                            reloj.instant());
                            procesos.guardar(bloqueado, nuevas);
                            notificacion.notificar(bloqueado, nuevas);
                            nuevas.forEach(
                                    una ->
                                            registro.registrar(
                                                    cambio(periodo, una, Optional.empty())));
                            return bloqueado;
                        });
        return vista(proceso, actual, quien);
    }

    // F13-H01, D-100: todo paso hacia CONGELADO_EN_FIRMA congela antes la versión; el hash es el
    // mismo del distributivo.
    private String hashAlAvanzar(String periodo, ProcesoAprobacion leido) {
        return leido.congelaAlAvanzar()
                ? distributivo.congelar(periodo).hash()
                : distributivo.hash(periodo);
    }

    // F13-H02, MD-05, D-101: en la misma transacción del paso, el aviso de que entró en firma, con
    // la cadena de la copia de la configuración y el rol de la etapa. Después de confirmar, el
    // oyente se los entrega a Firma. Vale para los cuatro caminos que llegan a la etapa.
    private void avisarSiEntraEnFirma(ProcesoAprobacion proceso, List<Transicion> nuevas) {
        nuevas.stream()
                .filter(una -> una.tipo() == TipoDeTransicion.PASO_DE_ETAPA)
                .filter(una -> una.hacia() == TipoDeEtapa.CONGELADO_EN_FIRMA)
                .findFirst()
                .ifPresent(
                        paso ->
                                aviso.avisar(
                                        new AvisoDeFirma.DistributivoEnFirma(
                                                proceso.periodo(),
                                                paso.version(),
                                                paso.hash(),
                                                etapas
                                                        .cadenaDelConsolidado(
                                                                proceso.periodo(),
                                                                proceso.distributivoCreadoEn())
                                                        .stream()
                                                        .map(
                                                                una ->
                                                                        new AvisoDeFirma.Paso(
                                                                                una.orden(),
                                                                                una.etiqueta(),
                                                                                una.rol()))
                                                        .toList(),
                                                rolDe(proceso, TipoDeEtapa.CONGELADO_EN_FIRMA),
                                                paso.momento())));
    }

    private static String rolDe(ProcesoAprobacion proceso, TipoDeEtapa tipo) {
        return proceso.etapas().stream()
                .filter(una -> una.tipo() == tipo)
                .findFirst()
                .orElseThrow()
                .rol();
    }

    private DistributivoActual actual(String periodo) {
        return distributivo.actual(periodo).orElseThrow(SinDistributivo::new);
    }

    private void exigirAbierto(String periodo) {
        EstadoDelPeriodo estado = datos.estado(periodo).orElseThrow(PeriodoNoEncontrado::new);
        if (estado.cerrado()) {
            throw new PeriodoCerrado();
        }
    }

    // El proceso del distributivo actual: lo crea la primera vez, o si el guardado es de un
    // distributivo anterior (research §5); y suma los parciales que Generación agregó después.
    private ProcesoAprobacion proceso(String periodo, DistributivoActual actual, boolean bloquear) {
        Optional<ProcesoAprobacion> guardado =
                bloquear ? procesos.bloquear(periodo) : procesos.de(periodo);
        if (guardado.filter(uno -> uno.distributivoCreadoEn().equals(actual.creadoEn()))
                .isEmpty()) {
            ProcesoAprobacion nuevo =
                    ProcesoAprobacion.nuevo(
                            periodo,
                            etapas.de(periodo, actual.creadoEn()),
                            actual.creadoEn(),
                            actual.enviados().keySet());
            procesos.crear(nuevo, reloj.instant());
            return bloquear ? procesos.bloquear(periodo).orElseThrow() : nuevo;
        }
        ProcesoAprobacion proceso = guardado.get();
        if (!proceso.parciales().keySet().containsAll(actual.enviados().keySet())) {
            proceso.sumarParciales(actual.enviados().keySet());
            procesos.guardar(proceso, List.of());
        }
        return proceso;
    }

    // Una entrada por transición (D-95). Un paso desde EN_CONSOLIDACION solo viene del envío a
    // revisión, porque el avance genérico rechaza esa etapa: lleva su propia acción y la huella del
    // informe (F10-H03, research §5). Uno desde EN_REVISION_VRA solo viene de aprobar el contenido
    // (F13-H01, research §5). Uno desde CONGELADO_EN_FIRMA, de la cadena de firmas completa
    // (F14-H03).
    static CambioDeFlujo cambio(String periodo, Transicion transicion, Optional<String> informe) {
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("periodo", periodo);
        transicion.carrera().ifPresent(carrera -> detalle.put("carrera", carrera));
        detalle.put("version", transicion.version());
        detalle.put("hash", transicion.hash());
        informe.ifPresent(huella -> detalle.put("informe", huella));
        if (transicion.tipo() == TipoDeTransicion.ENVIO_PARCIAL) {
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.PARCIAL_ENVIADO,
                    detalle,
                    Map.of("estado", transicion.desde().name(), "parcial", "PENDIENTE"),
                    Map.of("estado", transicion.hacia().name(), "parcial", "ENVIADO"));
        }
        // F11-H02, D-129: la devolución desde la revisión, con su observación (D-95).
        if (transicion.tipo() == TipoDeTransicion.DEVOLUCION_DE_REVISION) {
            detalle.put("observacion", transicion.observacionDeRevision().orElseThrow().texto());
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.DISTRIBUTIVO_DEVUELTO,
                    detalle,
                    Map.of("estado", transicion.desde().name()),
                    Map.of("estado", transicion.hacia().name()));
        }
        if (transicion.tipo() == TipoDeTransicion.DEVOLUCION) {
            Map<String, Object> devueltos = new LinkedHashMap<>();
            transicion
                    .observaciones()
                    .forEach((carrera, observacion) -> devueltos.put(carrera, observacion.texto()));
            detalle.put("devueltos", devueltos);
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.DISTRIBUTIVO_DEVUELTO,
                    detalle,
                    Map.of("estado", transicion.desde().name()),
                    Map.of("estado", transicion.hacia().name()));
        }
        // F14-H04: el paso, su rol, quién rechazó y la observación (D-105).
        if (transicion.tipo() == TipoDeTransicion.RECHAZO_EN_FIRMA) {
            transicion
                    .rechazo()
                    .ifPresent(
                            rechazo -> {
                                detalle.put("orden", rechazo.orden());
                                detalle.put("rol", rechazo.rol());
                                detalle.put("rechazadoPor", rechazo.rechazadoPor());
                                detalle.put("observacion", rechazo.observacion().texto());
                            });
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.DISTRIBUTIVO_RECHAZADO_EN_FIRMA,
                    detalle,
                    Map.of("estado", transicion.desde().name()),
                    Map.of("estado", transicion.hacia().name()));
        }
        // F15-H01: la resolución del OCS, con su número, su fecha y la huella del PDF (D-107).
        if (transicion.resolucion().isPresent()) {
            detalle.put("numero", transicion.resolucion().get().numero());
            detalle.put("fecha", transicion.resolucion().get().fecha().toString());
            detalle.put("sha256", transicion.resolucion().get().sha256());
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.RESOLUCION_REGISTRADA,
                    detalle,
                    Map.of("estado", transicion.desde().name()),
                    Map.of("estado", transicion.hacia().name()));
        }
        // F18-H02, D-113: la versión publicada que se reforma, la nueva y el motivo.
        if (transicion.tipo() == TipoDeTransicion.REFORMA) {
            transicion
                    .reforma()
                    .ifPresent(
                            reforma -> {
                                detalle.put("versionPublicada", reforma.versionPublicada());
                                detalle.put("motivo", reforma.motivo().texto());
                            });
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.REFORMA_INICIADA,
                    detalle,
                    Map.of("estado", transicion.desde().name()),
                    Map.of("estado", transicion.hacia().name()));
        }
        // F12-H04: la versión anulada es la anterior a la nueva; hoy el único motivo es el rechazo.
        if (transicion.tipo() == TipoDeTransicion.VERSION_NUEVA) {
            detalle.put("versionAnulada", transicion.version() - 1);
            detalle.put("motivo", "RECHAZO_EN_FIRMA");
            return new CambioDeFlujo(
                    transicion.momento(),
                    transicion.quien(),
                    CambioDeFlujo.Accion.DISTRIBUTIVO_VERSION_NUEVA,
                    detalle,
                    Map.of("version", transicion.version() - 1),
                    Map.of("version", transicion.version()));
        }
        return new CambioDeFlujo(
                transicion.momento(),
                transicion.quien(),
                switch (transicion.desde()) {
                    case EN_CONSOLIDACION -> CambioDeFlujo.Accion.CONSOLIDADO_ENVIADO_A_REVISION;
                    case EN_REVISION_VRA -> CambioDeFlujo.Accion.CONTENIDO_APROBADO;
                    case CONGELADO_EN_FIRMA -> CambioDeFlujo.Accion.CADENA_DE_FIRMAS_COMPLETA;
                    // F18-H01, D-111: la publicación.
                    case APROBADO -> CambioDeFlujo.Accion.DISTRIBUTIVO_PUBLICADO;
                    default -> CambioDeFlujo.Accion.ETAPA_AVANZADA;
                },
                detalle,
                Map.of("estado", transicion.desde().name()),
                Map.of("estado", transicion.hacia().name()));
    }

    // F09-H01, D-126: cada envío nuevo pide su PDF a Firma con el id de su transición, que se
    // lee en la misma transacción, ya guardada.
    private void avisarEnvios(String periodo, List<Transicion> nuevas) {
        List<Transicion> envios =
                nuevas.stream()
                        .filter(una -> una.tipo() == TipoDeTransicion.ENVIO_PARCIAL)
                        .toList();
        if (envios.isEmpty()) {
            return;
        }
        Map<String, RepositorioProceso.UltimoEnvio> ultimos = procesos.ultimosEnvios(periodo);
        for (Transicion envio : envios) {
            String carrera = envio.carrera().orElseThrow();
            avisoDeEnvio.avisar(
                    new AvisoDeParcialEnviado.ParcialEnviado(
                            ultimos.get(carrera).id(),
                            periodo,
                            carrera,
                            envio.version(),
                            envio.hash(),
                            envio.quien(),
                            envio.momento()));
        }
    }

    private FlujoDelDistributivo vista(
            ProcesoAprobacion proceso, DistributivoActual actual, Solicitante quien) {
        PlazosDeEtapas plazos = etapas.plazos(proceso.periodo(), proceso.distributivoCreadoEn());
        Map<String, RepositorioProceso.UltimoEnvio> ultimos =
                procesos.ultimosEnvios(proceso.periodo());
        List<FlujoDelDistributivo.Parcial> parciales =
                proceso.parciales().entrySet().stream()
                        .map(
                                parcial ->
                                        parcial(
                                                proceso,
                                                actual,
                                                parcial.getKey(),
                                                parcial.getValue(),
                                                Optional.ofNullable(ultimos.get(parcial.getKey()))))
                        .toList();
        return new FlujoDelDistributivo(
                proceso.periodo(),
                proceso.estado(),
                proceso.nombreDeLaEtapa(),
                actual.version(),
                parciales,
                proceso.acciones(quien),
                proceso.transiciones(),
                proceso.congelacion()
                        .map(
                                una ->
                                        new FlujoDelDistributivo.Congelacion(
                                                una.version(),
                                                una.hash(),
                                                una.quien(),
                                                una.momento())),
                // F12-H04: el rechazo de la versión vigente, con la versión nueva que creó.
                proceso.rechazoVigente()
                        .flatMap(
                                transicion ->
                                        transicion
                                                .rechazo()
                                                .map(
                                                        rechazo ->
                                                                new FlujoDelDistributivo
                                                                        .RechazoEnFirma(
                                                                        rechazo.orden(),
                                                                        rechazo.rol(),
                                                                        rechazo.rechazadoPor(),
                                                                        rechazo.rechazadoEn(),
                                                                        rechazo.observacion()
                                                                                .texto(),
                                                                        transicion.version(),
                                                                        versionNueva(
                                                                                proceso,
                                                                                transicion)))),
                // F15-H01: la resolución del OCS, si ya se registró. F18-H02: solo la de la versión
                // de
                // trabajo; durante una reforma, la de la publicada sigue en la base y la bitácora.
                proceso.resolucion()
                        .filter(transicion -> transicion.version() == actual.version())
                        .flatMap(
                                transicion ->
                                        transicion
                                                .resolucion()
                                                .map(
                                                        una ->
                                                                new FlujoDelDistributivo.Resolucion(
                                                                        una.numero(),
                                                                        una.fecha(),
                                                                        transicion.quien(),
                                                                        transicion.momento(),
                                                                        una.sha256(),
                                                                        una.nombre(),
                                                                        una.tamano()))),
                // F18-H01: la publicación, si ya se publicó (D-111).
                proceso.publicacion()
                        .map(
                                una ->
                                        new FlujoDelDistributivo.Publicacion(
                                                una.version(), una.quien(), una.momento())),
                // F18-H02: la reforma en curso, con la versión publicada que se reforma (D-113).
                proceso.reformaEnCurso()
                        .flatMap(
                                transicion ->
                                        transicion
                                                .reforma()
                                                .map(
                                                        reforma ->
                                                                new FlujoDelDistributivo
                                                                        .ReformaEnCurso(
                                                                        reforma.versionPublicada(),
                                                                        transicion.version(),
                                                                        reforma.motivo().texto(),
                                                                        transicion.quien(),
                                                                        transicion.momento()))),
                plazo(proceso, plazos),
                etapasDelDistributivo(proceso, plazos),
                // F11-H02, D-129: la observación del Vicerrector, hasta que vuelve a la revisión.
                proceso.devolucionDeRevisionVigente()
                        .flatMap(
                                transicion ->
                                        transicion
                                                .observacionDeRevision()
                                                .map(
                                                        observacion ->
                                                                new FlujoDelDistributivo.Devolucion(
                                                                        transicion.quien(),
                                                                        transicion.momento(),
                                                                        observacion.texto()))));
    }

    // F12-H03, D-114: el plazo de la etapa actual con el mismo reloj que la revisión diaria, para
    // que la tarjeta y el aviso digan la misma fecha.
    private Optional<FlujoDelDistributivo.PlazoDeLaEtapa> plazo(
            ProcesoAprobacion proceso, PlazosDeEtapas plazos) {
        LocalDate hoy = LocalDate.ofInstant(reloj.instant(), ProcesoAprobacion.ZONA);
        return proceso.plazoActual(plazos)
                .map(
                        plazo -> {
                            Plazo.Situacion situacion = plazo.en(hoy);
                            return new FlujoDelDistributivo.PlazoDeLaEtapa(
                                    plazo.etapa(),
                                    plazo.llegada(),
                                    plazo.dias(),
                                    plazo.fechaLimite(),
                                    situacion.diasRestantes(),
                                    situacion.estado());
                        });
    }

    // Las etapas activas de la copia de la configuración, con los días de la configuración que
    // regía al crear el distributivo.
    private static List<FlujoDelDistributivo.EtapaDelDistributivo> etapasDelDistributivo(
            ProcesoAprobacion proceso, PlazosDeEtapas plazos) {
        return proceso.etapas().stream()
                .filter(EtapaDelProceso::activa)
                .map(
                        etapa ->
                                new FlujoDelDistributivo.EtapaDelDistributivo(
                                        etapa.tipo(),
                                        etapa.nombre(),
                                        plazos.de(etapa.tipo()),
                                        etapa.tipo() == proceso.estado()))
                .toList();
    }

    // F12-H04: la versión nueva registrada justo después del rechazo, si ya llegó.
    private static java.util.OptionalInt versionNueva(
            ProcesoAprobacion proceso, Transicion rechazo) {
        List<Transicion> transiciones = proceso.transiciones();
        int despues = transiciones.lastIndexOf(rechazo) + 1;
        return despues < transiciones.size()
                        && transiciones.get(despues).tipo() == TipoDeTransicion.VERSION_NUEVA
                ? java.util.OptionalInt.of(transiciones.get(despues).version())
                : java.util.OptionalInt.empty();
    }

    // Enviado: con su transición registrada. Pendiente de confirmar: Generación lo marcó y la
    // transición todavía no se registró (research §2).
    private static FlujoDelDistributivo.Parcial parcial(
            ProcesoAprobacion proceso,
            DistributivoActual actual,
            String carrera,
            EstadoDeEnvio estado,
            Optional<RepositorioProceso.UltimoEnvio> ultimo) {
        boolean enviado = estado == EstadoDeEnvio.ENVIADO;
        Optional<Transicion> envio = envioDe(proceso, carrera);
        return new FlujoDelDistributivo.Parcial(
                carrera,
                enviado,
                !enviado && actual.enviados().getOrDefault(carrera, false),
                envio.map(Transicion::quien),
                envio.map(Transicion::momento),
                estado == EstadoDeEnvio.DEVUELTO
                        ? devolucionDe(proceso, carrera)
                        : Optional.empty(),
                ultimo.map(una -> new FlujoDelDistributivo.UltimoEnvio(una.id(), una.conPdf())));
    }

    // La última devolución que incluye la carrera, con su observación (FR-015).
    private static Optional<FlujoDelDistributivo.Devolucion> devolucionDe(
            ProcesoAprobacion proceso, String carrera) {
        return proceso.transiciones().stream()
                .filter(una -> una.tipo() == TipoDeTransicion.DEVOLUCION)
                .filter(una -> una.observaciones().containsKey(carrera))
                .reduce((primera, ultima) -> ultima)
                .map(
                        una ->
                                new FlujoDelDistributivo.Devolucion(
                                        una.quien(),
                                        una.momento(),
                                        una.observaciones().get(carrera).texto()));
    }

    private static Optional<Transicion> envioDe(ProcesoAprobacion proceso, String carrera) {
        return proceso.transiciones().stream()
                .filter(una -> una.tipo() == TipoDeTransicion.ENVIO_PARCIAL)
                .filter(una -> una.carrera().filter(carrera::equals).isPresent())
                .reduce((primera, ultima) -> ultima);
    }
}
