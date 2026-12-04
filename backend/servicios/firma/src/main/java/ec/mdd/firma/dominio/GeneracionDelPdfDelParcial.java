package ec.mdd.firma.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * La generación del PDF de un envío del parcial (F09-H01, D-126) y su último resultado.
 *
 * <p>Sus reglas:
 *
 * <ul>
 *   <li>empieza EN_CURSO, a nombre de quien envió;
 *   <li>EN_CURSO pasa a GENERADA o a FALLIDA;
 *   <li>empieza otra vez desde EN_CURSO o FALLIDA: un aviso repetido después de una caída retoma la
 *       generación (ADR-018);
 *   <li>GENERADA no cambia: un envío tiene un solo PDF (FR-008);
 *   <li>«Generar el PDF» solo con FALLIDA, para no competir con la generación automática;
 *   <li>el motivo de un fallo tiene hasta 200 caracteres.
 * </ul>
 */
public final class GeneracionDelPdfDelParcial {

    /** El largo máximo del motivo de un fallo, el de la columna. */
    public static final int MOTIVO_MAXIMO = 200;

    private final EnvioDelParcial envio;
    private EstadoDeGeneracion estado;
    private String motivo;
    private String pedidaPor;
    private Instant actualizadaEn;

    private GeneracionDelPdfDelParcial(
            EnvioDelParcial envio,
            EstadoDeGeneracion estado,
            String motivo,
            String pedidaPor,
            Instant actualizadaEn) {
        this.envio = Objects.requireNonNull(envio, "envio");
        this.estado = Objects.requireNonNull(estado, "estado");
        this.motivo = motivo;
        this.pedidaPor = Objects.requireNonNull(pedidaPor, "pedidaPor");
        this.actualizadaEn = Objects.requireNonNull(actualizadaEn, "actualizadaEn");
        if ((estado == EstadoDeGeneracion.FALLIDA) != (motivo != null)) {
            throw new IllegalArgumentException("Solo una generación fallida tiene motivo");
        }
    }

    /**
     * La generación que empieza con el envío.
     *
     * @param envio el envío
     * @param ahora cuándo
     * @return la generación EN_CURSO, a nombre de quien envió
     */
    public static GeneracionDelPdfDelParcial nueva(EnvioDelParcial envio, Instant ahora) {
        return new GeneracionDelPdfDelParcial(
                envio, EstadoDeGeneracion.EN_CURSO, null, envio.enviadoPor(), ahora);
    }

    /** Una generación tal como está guardada. */
    public static GeneracionDelPdfDelParcial de(
            EnvioDelParcial envio,
            EstadoDeGeneracion estado,
            Optional<String> motivo,
            String pedidaPor,
            Instant actualizadaEn) {
        return new GeneracionDelPdfDelParcial(
                envio, estado, motivo.orElse(null), pedidaPor, actualizadaEn);
    }

    /** Si hay que generar: con EN_CURSO o FALLIDA; no con GENERADA. */
    public boolean puedeEmpezar() {
        return estado != EstadoDeGeneracion.GENERADA;
    }

    /** Si «Generar el PDF» puede generar: solo con FALLIDA. */
    public boolean puedeReintentar() {
        return estado == EstadoDeGeneracion.FALLIDA;
    }

    /**
     * Empieza a generar. Con el PDF ya generado no hace nada.
     *
     * @param quien quien envió o quien pide el reintento
     * @param ahora cuándo
     * @return verdadero si hay que generar; falso si ya está GENERADA
     */
    public boolean iniciar(String quien, Instant ahora) {
        if (!puedeEmpezar()) {
            return false;
        }
        estado = EstadoDeGeneracion.EN_CURSO;
        motivo = null;
        pedidaPor = Objects.requireNonNull(quien, "quien");
        actualizadaEn = ahora;
        return true;
    }

    /**
     * La generación falló: queda FALLIDA con el motivo, cortado a {@value #MOTIVO_MAXIMO}
     * caracteres.
     */
    public void fallar(String motivo, Instant ahora) {
        String texto = Objects.requireNonNull(motivo, "motivo").strip();
        this.motivo =
                texto.length() <= MOTIVO_MAXIMO
                        ? texto
                        : texto.substring(0, MOTIVO_MAXIMO - 1) + "…";
        estado = EstadoDeGeneracion.FALLIDA;
        actualizadaEn = ahora;
    }

    /** El PDF quedó registrado. */
    public void completar(Instant ahora) {
        estado = EstadoDeGeneracion.GENERADA;
        motivo = null;
        actualizadaEn = ahora;
    }

    /** El envío. */
    public EnvioDelParcial envio() {
        return envio;
    }

    /** El estado. */
    public EstadoDeGeneracion estado() {
        return estado;
    }

    /** El motivo del fallo; vacío si no falló. */
    public Optional<String> motivo() {
        return Optional.ofNullable(motivo);
    }

    /** Quién la pidió la última vez. */
    public String pedidaPor() {
        return pedidaPor;
    }

    /** Cuándo cambió por última vez. */
    public Instant actualizadaEn() {
        return actualizadaEn;
    }
}
