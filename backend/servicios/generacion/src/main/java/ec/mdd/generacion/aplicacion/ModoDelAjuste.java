package ec.mdd.generacion.aplicacion;

import ec.mdd.generacion.dominio.Ajuste;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.RevisionEnCurso;
import ec.mdd.generacion.dominio.TipoDeAjuste;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.AjusteDeOtroRol;
import ec.mdd.generacion.puertos.entrada.AjusteHecho;
import ec.mdd.generacion.puertos.entrada.FueraDeLaRevision;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import ec.mdd.generacion.puertos.entrada.SinDistributivo;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * La edición como un ajuste del Vicerrector en la revisión (F11-H01, D-127). Exige la versión no
 * congelada en lugar del parcial editable, y le pregunta a Aprobación, con la versión bloqueada, si
 * el distributivo está en EN_REVISION_VRA y si quien ajusta tiene el rol de la etapa. El primer
 * ajuste de la revisión crea la versión nueva con el motivo {@code AJUSTE}; los demás van a ella.
 * Cada ajuste queda en {@code generacion.ajuste} y, en lugar del cambio de la carrera, como {@code
 * DISTRIBUTIVO_AJUSTADO} en la bitácora.
 *
 * <p>Uno por ajuste: guarda lo que pasó para devolverlo.
 */
final class ModoDelAjuste implements ModoDeEdicion {

    private final String periodo;
    private final String quien;
    private final Set<String> roles;
    private final MotivoDelAjuste motivo;
    private final RepositorioDistributivos distributivos;
    private final RegistroDeCambios registro;
    private final EtapaDelConsolidado etapas;
    private final Instant ahora;

    private RevisionEnCurso revision;
    private UUID destino;
    private int numero;
    private boolean creada;
    private Ajuste ajuste;

    /**
     * @param periodo el código del periodo
     * @param quien quién ajusta
     * @param roles sus roles
     * @param motivo por qué, ya validado
     * @param distributivos las versiones
     * @param registro la bitácora
     * @param etapas la etapa, de Aprobación
     * @param ahora el momento del ajuste
     */
    ModoDelAjuste(
            String periodo,
            String quien,
            Set<String> roles,
            MotivoDelAjuste motivo,
            RepositorioDistributivos distributivos,
            RegistroDeCambios registro,
            EtapaDelConsolidado etapas,
            Instant ahora) {
        this.periodo = periodo;
        this.quien = quien;
        this.roles = Set.copyOf(roles);
        this.motivo = motivo;
        this.distributivos = distributivos;
        this.registro = registro;
        this.etapas = etapas;
        this.ahora = ahora;
    }

    @Override
    public void exigirAntes(VersionDistributivo vigente) {
        vigente.exigirAjustable();
    }

    @Override
    public void exigir(VersionDistributivo bloqueada) {
        // F13-H01: la versión congelada primero, la causa más fuerte.
        bloqueada.exigirAjustable();
        Instant creadoEn = distributivos.creadoEn(periodo).orElseThrow(SinDistributivo::new);
        switch (etapas.revisionParaAjustar(periodo, creadoEn, roles)) {
            case RevisionParaAjustar.Permitida permitida ->
                    revision = new RevisionEnCurso(permitida.inicio());
            case RevisionParaAjustar.FueraDeLaRevision fuera ->
                    throw new FueraDeLaRevision(fuera.etapa());
            case RevisionParaAjustar.RolDeOtraEtapa otra -> throw new AjusteDeOtroRol();
        }
    }

    /** Bloquea la vigente y exige el ajuste, para quien no la bloquea por su cuenta. */
    VersionDistributivo bloquear() {
        VersionDistributivo bloqueada =
                distributivos.bloquearVigente(periodo).orElseThrow(SinDistributivo::new);
        exigir(bloqueada);
        return bloqueada;
    }

    @Override
    public UUID destino(VersionDistributivo bloqueada) {
        if (destino != null) {
            return destino;
        }
        boolean deAjuste =
                distributivos
                        .motivoDe(periodo, bloqueada.numero())
                        .filter(uno -> uno == MotivoDeVersion.AJUSTE)
                        .isPresent();
        Instant creadaEn = distributivos.creadaEn(periodo, bloqueada.numero()).orElse(null);
        if (revision.incluye(deAjuste, creadaEn)) {
            destino = bloqueada.id();
            numero = bloqueada.numero();
            creada = false;
        } else {
            destino =
                    distributivos.crearVersionNueva(
                            bloqueada.id(), MotivoDeVersion.AJUSTE, quien, ahora);
            numero = bloqueada.numero() + 1;
            creada = true;
        }
        return destino;
    }

    @Override
    public void registrar(CambioDeDistributivo cambio) {
        Map<String, Object> detalle = cambio.detalle();
        TipoDeAjuste tipo = TipoDeAjuste.valueOf(cambio.accion().name());
        ajuste =
                new Ajuste(
                        UUID.randomUUID(),
                        tipo,
                        texto(detalle.get("carrera")),
                        texto(detalle.get("unidad")),
                        docente(cambio),
                        objeto(tipo, detalle),
                        textos(cambio.anterior()),
                        textos(cambio.nuevo()),
                        motivo,
                        quien,
                        ahora);
        distributivos.guardarAjuste(destino, ajuste);
        Map<String, Object> entrada = new LinkedHashMap<>();
        entrada.put("periodo", periodo);
        entrada.put("version", numero);
        entrada.put("versionCreada", creada);
        entrada.put("tipo", tipo.name());
        ajuste.laCarrera().ifPresent(carrera -> entrada.put("carrera", carrera));
        ajuste.laUnidad().ifPresent(unidad -> entrada.put("unidad", unidad));
        if (ajuste.docente() != null) {
            entrada.put("docente", ajuste.docente());
        }
        entrada.put("objeto", ajuste.objeto());
        entrada.put("motivo", motivo.texto());
        registro.registrar(
                new CambioDeDistributivo(
                        ahora,
                        quien,
                        CambioDeDistributivo.Accion.DISTRIBUTIVO_AJUSTADO,
                        entrada,
                        cambio.anterior(),
                        cambio.nuevo()));
    }

    /** El ajuste que quedó; vacío si no cambió nada (D-94) o no se guardó. */
    Optional<AjusteHecho> hecho() {
        return Optional.ofNullable(ajuste).map(uno -> new AjusteHecho(uno.id(), numero, creada));
    }

    // El docente del cambio: el nuevo, o el que se quitó.
    private static String docente(CambioDeDistributivo cambio) {
        Object docente = cambio.detalle().get("docente");
        if (docente == null) {
            docente = cambio.anterior().get("docente");
        }
        return texto(docente);
    }

    // Qué se ajustó, con las claves del detalle de la operación de la carrera.
    private static Map<String, String> objeto(TipoDeAjuste tipo, Map<String, Object> detalle) {
        Map<String, String> objeto = new LinkedHashMap<>();
        switch (tipo) {
            case PROPUESTA_GUARDADA, PROPUESTA_QUITADA -> {
                objeto.put("asignatura", texto(detalle.get("asignatura")));
                objeto.put("paralelo", texto(detalle.get("paralelo")));
            }
            case ACTIVIDAD_GUARDADA, ACTIVIDAD_QUITADA -> {
                objeto.put("actividad", texto(detalle.get("actividad")));
                Optional.ofNullable(detalle.get("proyecto"))
                        .ifPresent(proyecto -> objeto.put("proyecto", texto(proyecto)));
            }
            case INCONSISTENCIA_JUSTIFICADA -> {
                objeto.put("tipo", texto(detalle.get("tipo")));
                objeto.put("objeto", texto(detalle.get("objeto")));
            }
        }
        objeto.values().removeIf(Objects::isNull);
        return objeto;
    }

    private static Map<String, String> textos(Map<String, Object> valores) {
        Map<String, String> textos = new LinkedHashMap<>();
        valores.forEach(
                (clave, valor) -> {
                    if (valor != null) {
                        textos.put(clave, texto(valor));
                    }
                });
        return textos;
    }

    private static String texto(Object valor) {
        return valor == null ? null : valor.toString();
    }
}
