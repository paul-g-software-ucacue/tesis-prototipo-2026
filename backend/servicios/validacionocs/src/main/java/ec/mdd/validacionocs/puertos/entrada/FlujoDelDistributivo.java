package ec.mdd.validacionocs.puertos.entrada;

import ec.mdd.validacionocs.dominio.AccionDelProceso;
import ec.mdd.validacionocs.dominio.EstadoDelPlazo;
import ec.mdd.validacionocs.dominio.TipoDeEtapa;
import ec.mdd.validacionocs.dominio.Transicion;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * El estado del flujo del distributivo de un periodo, para quien lo consulta (esquema {@code
 * EstadoDelFlujo}, F12-H02, FR-014).
 *
 * @param periodo el código del periodo
 * @param etapa la etapa actual
 * @param nombreDeEtapa su nombre en la copia de la configuración
 * @param version la versión vigente
 * @param parciales el envío de cada parcial, por carrera
 * @param acciones lo que puede hacer ahora quien consulta
 * @param transiciones las transiciones, en orden
 * @param congelacion la congelación de la versión, desde que el distributivo llegó a
 *     CONGELADO_EN_FIRMA (F13-H01)
 * @param rechazoEnFirma el rechazo en firma por el que volvió, mientras sea la última transición
 *     (F14-H04)
 * @param resolucion la resolución del OCS, si ya se registró (F15-H01)
 * @param publicacion la publicación, si ya se publicó (F18-H01); durante una reforma, la anterior,
 *     que sigue vigente
 * @param reforma la reforma en curso, si la hay (F18-H02)
 * @param plazo el plazo de la etapa actual, salvo en PUBLICADO (F12-H03)
 * @param etapas las etapas activas de la configuración del distributivo, en orden (F12-H03)
 * @param devolucionDeRevision la última devolución desde la revisión, hasta que el distributivo
 *     vuelve a EN_REVISION_VRA (F11-H02, D-129)
 */
public record FlujoDelDistributivo(
        String periodo,
        TipoDeEtapa etapa,
        String nombreDeEtapa,
        int version,
        List<Parcial> parciales,
        List<AccionDelProceso> acciones,
        List<Transicion> transiciones,
        Optional<Congelacion> congelacion,
        Optional<RechazoEnFirma> rechazoEnFirma,
        Optional<Resolucion> resolucion,
        Optional<Publicacion> publicacion,
        Optional<ReformaEnCurso> reforma,
        Optional<PlazoDeLaEtapa> plazo,
        List<EtapaDelDistributivo> etapas,
        Optional<Devolucion> devolucionDeRevision) {

    /** Exige los datos y copia las listas. */
    public FlujoDelDistributivo {
        Objects.requireNonNull(devolucionDeRevision, "devolucionDeRevision");
        Objects.requireNonNull(periodo, "periodo");
        Objects.requireNonNull(etapa, "etapa");
        Objects.requireNonNull(congelacion, "congelacion");
        Objects.requireNonNull(rechazoEnFirma, "rechazoEnFirma");
        Objects.requireNonNull(resolucion, "resolucion");
        Objects.requireNonNull(publicacion, "publicacion");
        Objects.requireNonNull(reforma, "reforma");
        Objects.requireNonNull(plazo, "plazo");
        etapas = List.copyOf(etapas);
        parciales = List.copyOf(parciales);
        acciones = List.copyOf(acciones);
        transiciones = List.copyOf(transiciones);
    }

    /** Un flujo sin devolución desde la revisión, como antes de F11-H02. */
    public FlujoDelDistributivo(
            String periodo,
            TipoDeEtapa etapa,
            String nombreDeEtapa,
            int version,
            List<Parcial> parciales,
            List<AccionDelProceso> acciones,
            List<Transicion> transiciones,
            Optional<Congelacion> congelacion,
            Optional<RechazoEnFirma> rechazoEnFirma,
            Optional<Resolucion> resolucion,
            Optional<Publicacion> publicacion,
            Optional<ReformaEnCurso> reforma,
            Optional<PlazoDeLaEtapa> plazo,
            List<EtapaDelDistributivo> etapas) {
        this(
                periodo,
                etapa,
                nombreDeEtapa,
                version,
                parciales,
                acciones,
                transiciones,
                congelacion,
                rechazoEnFirma,
                resolucion,
                publicacion,
                reforma,
                plazo,
                etapas,
                Optional.empty());
    }

    /** Un flujo sin su plazo ni sus etapas, como antes de F12-H03. */
    public FlujoDelDistributivo(
            String periodo,
            TipoDeEtapa etapa,
            String nombreDeEtapa,
            int version,
            List<Parcial> parciales,
            List<AccionDelProceso> acciones,
            List<Transicion> transiciones,
            Optional<Congelacion> congelacion,
            Optional<RechazoEnFirma> rechazoEnFirma,
            Optional<Resolucion> resolucion,
            Optional<Publicacion> publicacion,
            Optional<ReformaEnCurso> reforma) {
        this(
                periodo,
                etapa,
                nombreDeEtapa,
                version,
                parciales,
                acciones,
                transiciones,
                congelacion,
                rechazoEnFirma,
                resolucion,
                publicacion,
                reforma,
                Optional.empty(),
                List.of());
    }

    /**
     * El plazo de la etapa actual (F12-H03, D-114), calculado con el reloj del servidor.
     *
     * @param etapa la etapa actual
     * @param llegada cuándo llegó el distributivo a ella
     * @param dias su plazo en días corridos
     * @param fechaLimite la fecha de la llegada en Ecuador más los días
     * @param diasRestantes la fecha límite menos hoy; negativo si venció
     * @param estado a tiempo, vence hoy o vencido
     */
    public record PlazoDeLaEtapa(
            TipoDeEtapa etapa,
            Instant llegada,
            int dias,
            LocalDate fechaLimite,
            int diasRestantes,
            EstadoDelPlazo estado) {}

    /**
     * Una etapa activa del flujo del distributivo, con su plazo (F12-H03).
     *
     * @param etapa cuál
     * @param nombre su nombre en la configuración
     * @param plazoDias sus días; vacío en PUBLICADO
     * @param actual si es la etapa en la que está el distributivo
     */
    public record EtapaDelDistributivo(
            TipoDeEtapa etapa, String nombre, OptionalInt plazoDias, boolean actual) {}

    /** Un flujo sin una reforma en curso. */
    public FlujoDelDistributivo(
            String periodo,
            TipoDeEtapa etapa,
            String nombreDeEtapa,
            int version,
            List<Parcial> parciales,
            List<AccionDelProceso> acciones,
            List<Transicion> transiciones,
            Optional<Congelacion> congelacion,
            Optional<RechazoEnFirma> rechazoEnFirma,
            Optional<Resolucion> resolucion,
            Optional<Publicacion> publicacion) {
        this(
                periodo,
                etapa,
                nombreDeEtapa,
                version,
                parciales,
                acciones,
                transiciones,
                congelacion,
                rechazoEnFirma,
                resolucion,
                publicacion,
                Optional.empty());
    }

    /** Un flujo sin publicar. */
    public FlujoDelDistributivo(
            String periodo,
            TipoDeEtapa etapa,
            String nombreDeEtapa,
            int version,
            List<Parcial> parciales,
            List<AccionDelProceso> acciones,
            List<Transicion> transiciones,
            Optional<Congelacion> congelacion,
            Optional<RechazoEnFirma> rechazoEnFirma,
            Optional<Resolucion> resolucion) {
        this(
                periodo,
                etapa,
                nombreDeEtapa,
                version,
                parciales,
                acciones,
                transiciones,
                congelacion,
                rechazoEnFirma,
                resolucion,
                Optional.empty());
    }

    /** Un flujo antes de la congelación. */
    public FlujoDelDistributivo(
            String periodo,
            TipoDeEtapa etapa,
            String nombreDeEtapa,
            int version,
            List<Parcial> parciales,
            List<AccionDelProceso> acciones,
            List<Transicion> transiciones) {
        this(
                periodo,
                etapa,
                nombreDeEtapa,
                version,
                parciales,
                acciones,
                transiciones,
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    /**
     * La reforma en curso (F18-H02, D-113): desde que se inicia hasta que se publica la versión
     * nueva. Mientras tanto, la publicada sigue siendo la vigente.
     *
     * @param versionPublicada la versión publicada que se reforma
     * @param version la versión nueva, de la reforma
     * @param motivo por qué
     * @param iniciadaPor quién la inició
     * @param iniciadaEn cuándo
     */
    public record ReformaEnCurso(
            int versionPublicada,
            int version,
            String motivo,
            String iniciadaPor,
            Instant iniciadaEn) {}

    /**
     * La publicación del distributivo (F18-H01, D-111): la versión publicada, la congelada que
     * llegó a APROBADO.
     *
     * @param version la versión publicada
     * @param publicadaPor quién publicó
     * @param publicadaEn cuándo
     */
    public record Publicacion(int version, String publicadaPor, Instant publicadaEn) {}

    /**
     * La resolución del OCS que aprobó el distributivo (F15-H01, esquema {@code ResolucionDelOcs}).
     * La vista la trae siempre; el controlador la quita a quien no tiene el permiso de leerla
     * (D-16, D-107).
     *
     * @param numero el número de la resolución
     * @param fecha su fecha
     * @param registradaPor quién la registró
     * @param registradaEn cuándo
     * @param sha256 la huella del PDF
     * @param nombre el nombre del archivo, sin ruta
     * @param tamano sus bytes
     */
    public record Resolucion(
            String numero,
            java.time.LocalDate fecha,
            String registradaPor,
            Instant registradaEn,
            String sha256,
            String nombre,
            int tamano) {}

    /**
     * La congelación de la versión: el paso hacia CONGELADO_EN_FIRMA (F13-H01, esquema {@code
     * CongelacionDeLaVersion}).
     *
     * @param version la versión congelada
     * @param hash su hash, la huella que ve la pantalla
     * @param quien quién la congeló
     * @param momento cuándo
     */
    public record Congelacion(int version, String hash, String quien, Instant momento) {}

    /**
     * El rechazo en firma de la versión vigente (F14-H04, esquema {@code RechazoEnFirmaDelFlujo}):
     * desde el rechazo hasta la congelación siguiente, con la versión nueva que creó (F12-H04).
     *
     * @param orden el paso que se rechazó
     * @param rol su rol
     * @param por quién rechazó
     * @param en cuándo
     * @param observacion qué hay que corregir
     * @param versionAnulada la versión rechazada, que quedó anulada (F12-H04)
     * @param versionNueva la versión creada por el rechazo, si ya existe
     */
    public record RechazoEnFirma(
            int orden,
            String rol,
            String por,
            Instant en,
            String observacion,
            int versionAnulada,
            java.util.OptionalInt versionNueva) {}

    /**
     * El envío de un parcial.
     *
     * @param carrera su carrera
     * @param enviado si su transición de envío está registrada
     * @param pendienteDeConfirmar si Generación lo marcó y la transición no se registró (research
     *     §2)
     * @param enviadoPor quién lo envió
     * @param enviadoEn cuándo
     * @param devolucion la última devolución, mientras el parcial está devuelto (F12-H05)
     * @param ultimoEnvio el último envío, si tiene alguno (F09-H01, D-126)
     */
    public record Parcial(
            String carrera,
            boolean enviado,
            boolean pendienteDeConfirmar,
            Optional<String> enviadoPor,
            Optional<Instant> enviadoEn,
            Optional<Devolucion> devolucion,
            Optional<UltimoEnvio> ultimoEnvio) {}

    /**
     * El último envío de un parcial (F09-H01, D-126).
     *
     * @param id el id de su transición, que es el del PDF del parcial en Firma
     * @param conPdf falso en los envíos registrados antes de F09-H01, que no tienen PDF
     */
    public record UltimoEnvio(java.util.UUID id, boolean conPdf) {}

    /**
     * La última devolución de un parcial (F12-H05, FR-015), o la devolución desde la revisión
     * vigente (F11-H02, D-129).
     *
     * @param por quién lo devolvió
     * @param en cuándo
     * @param observacion qué tiene que corregir la carrera
     */
    public record Devolucion(String por, Instant en, String observacion) {}
}
