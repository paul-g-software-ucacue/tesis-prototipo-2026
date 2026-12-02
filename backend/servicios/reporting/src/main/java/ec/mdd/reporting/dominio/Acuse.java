package ec.mdd.reporting.dominio;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * El acuse de recibo (glosario: Acuse; F21-H02, RF-51, C-06, D-123): la constancia, con fecha, de
 * que un docente conoce su carga de una versión publicada. No es una aprobación del distributivo.
 *
 * <p>Uno como mucho por docente, periodo y versión; no se modifica ni se borra (principio VII). El
 * docente sale de la cuenta (D-122) y la versión de la publicación vigente al registrarlo, nunca
 * del pedido. El hash de la versión queda como evidencia de qué versión conocía el docente.
 *
 * @param id el identificador del registro
 * @param periodo el código del periodo
 * @param version la versión publicada vigente al registrarlo
 * @param hashVersion su hash, el de la publicación
 * @param identificacion la identificación del docente de la cuenta
 * @param usuario la cuenta que lo registró
 * @param registradoEn cuándo, según el reloj del servidor
 */
public record Acuse(
        UUID id,
        String periodo,
        int version,
        String hashVersion,
        String identificacion,
        String usuario,
        Instant registradoEn) {

    private static final Pattern PERIODO = Pattern.compile("^[A-Za-z0-9._-]{1,20}$");
    private static final Pattern HASH = Pattern.compile("^[0-9a-f]{64}$");
    private static final int MAXIMO_IDENTIFICACION = 20;
    private static final int MAXIMO_USUARIO = 64;

    /** Exige los datos y sus reglas (data-model.md). */
    public Acuse {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(hashVersion, "hashVersion");
        Objects.requireNonNull(identificacion, "identificacion");
        Objects.requireNonNull(usuario, "usuario");
        Objects.requireNonNull(registradoEn, "registradoEn");
        if (!PERIODO.matcher(periodo).matches()) {
            throw new IllegalArgumentException("periodo con caracteres o largo no admitidos");
        }
        if (version < 1) {
            throw new IllegalArgumentException("versión desde 1");
        }
        if (!HASH.matcher(hashVersion).matches()) {
            throw new IllegalArgumentException("hash que no es SHA-256 en hexadecimal");
        }
        if (identificacion.isBlank() || identificacion.length() > MAXIMO_IDENTIFICACION) {
            throw new IllegalArgumentException("identificación vacía o de más de 20 caracteres");
        }
        if (usuario.isBlank() || usuario.length() > MAXIMO_USUARIO) {
            throw new IllegalArgumentException("usuario vacío o de más de 64 caracteres");
        }
    }

    /**
     * @param publicacion la versión publicada vigente al registrarlo
     * @param identificacion la identificación del docente de la cuenta
     * @param usuario la cuenta que lo registra
     * @param momento el momento del servidor, en microsegundos como lo guarda la base: así la fecha
     *     que se responde al registrarlo es la misma que se lee después
     * @return el acuse nuevo, con su propio identificador
     */
    public static Acuse de(
            Publicacion publicacion, String identificacion, String usuario, Instant momento) {
        return new Acuse(
                UUID.randomUUID(),
                publicacion.periodo(),
                publicacion.version(),
                publicacion.hash(),
                identificacion,
                usuario,
                momento.truncatedTo(ChronoUnit.MICROS));
    }
}
