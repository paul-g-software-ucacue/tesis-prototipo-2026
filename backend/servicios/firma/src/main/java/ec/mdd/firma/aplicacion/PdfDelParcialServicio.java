package ec.mdd.firma.aplicacion;

import ec.mdd.firma.dominio.ArchivoNoDisponible;
import ec.mdd.firma.dominio.ContenidoDelPdfDelParcial;
import ec.mdd.firma.dominio.EnvioDelParcial;
import ec.mdd.firma.dominio.EnvioSinPdf;
import ec.mdd.firma.dominio.EstadoDeGeneracion;
import ec.mdd.firma.dominio.GeneracionDelPdfDelParcial;
import ec.mdd.firma.dominio.GeneracionFallida;
import ec.mdd.firma.dominio.ParcialCambiado;
import ec.mdd.firma.dominio.ParcialLeido;
import ec.mdd.firma.dominio.PdfDeOtraCarrera;
import ec.mdd.firma.dominio.PdfDelParcial;
import ec.mdd.firma.dominio.PdfGenerado;
import ec.mdd.firma.puertos.entrada.ArchivoDelPdfDelParcial;
import ec.mdd.firma.puertos.entrada.EstadoDelPdfDelParcial;
import ec.mdd.firma.puertos.entrada.PdfsDeLosParciales;
import ec.mdd.firma.puertos.entrada.PrepararPdfDelParcial;
import ec.mdd.firma.puertos.entrada.QuienPideElPdf;
import ec.mdd.firma.puertos.entrada.SolicitudDePdfDelParcial;
import ec.mdd.firma.puertos.salida.AlmacenDeDocumentos;
import ec.mdd.firma.puertos.salida.ContenidoDelParcialParaPdf;
import ec.mdd.firma.puertos.salida.GeneradorDePdf;
import ec.mdd.firma.puertos.salida.RegistroDeCambios;
import ec.mdd.firma.puertos.salida.RegistroDeCambios.CambioDeFirma;
import ec.mdd.firma.puertos.salida.RepositorioPdfsDelParcial;
import ec.mdd.firma.puertos.salida.RepositorioPdfsDelParcial.Fila;
import ec.mdd.firma.puertos.salida.Transaccion;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El PDF del parcial de cada envío (F09-H01, D-126): lo pide Aprobación al registrar el envío, y
 * desde la pantalla se consulta, se descarga y se reintenta.
 *
 * <p>Generar es en tres pasos, como el documento firmable, para no tener una transacción abierta
 * mientras se llama a Generación, que a su vez llama a Datos (D-83):
 *
 * <ol>
 *   <li>con la generación creada si no existía y bloqueada, se marca EN_CURSO, o no se hace nada si
 *       ya está GENERADA;
 *   <li>fuera de una transacción: el contenido del parcial, comprobado contra la versión y el hash
 *       del envío, el PDF y el archivo, nombrado por su SHA-256;
 *   <li>con la generación bloqueada otra vez, el PDF, la entrada de la bitácora y GENERADA. Si otra
 *       generación del mismo envío llegó antes, esta no registra nada.
 * </ol>
 *
 * <p>Un fallo se registra con su motivo (FALLIDA) y no se relanza al preparar: el envío ya está
 * hecho y el flujo sigue (FR-011).
 */
public final class PdfDelParcialServicio implements PrepararPdfDelParcial, PdfsDeLosParciales {

    private static final Logger LOG = LoggerFactory.getLogger(PdfDelParcialServicio.class);

    private static final DateTimeFormatter MOMENTO_DEL_NOMBRE =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private final RepositorioPdfsDelParcial pdfs;
    private final ContenidoDelParcialParaPdf contenido;
    private final GeneradorDePdf generador;
    private final AlmacenDeDocumentos almacen;
    private final RegistroDeCambios registro;
    private final Transaccion transaccion;
    private final Clock reloj;

    /**
     * @param pdfs las generaciones y los PDF
     * @param contenido el contenido del parcial, de Generación
     * @param generador el PDF/A
     * @param almacen los archivos, fuera de la base
     * @param registro la bitácora
     * @param transaccion la transacción de Firma
     * @param reloj el momento
     */
    public PdfDelParcialServicio(
            RepositorioPdfsDelParcial pdfs,
            ContenidoDelParcialParaPdf contenido,
            GeneradorDePdf generador,
            AlmacenDeDocumentos almacen,
            RegistroDeCambios registro,
            Transaccion transaccion,
            Clock reloj) {
        this.pdfs = pdfs;
        this.contenido = contenido;
        this.generador = generador;
        this.almacen = almacen;
        this.registro = registro;
        this.transaccion = transaccion;
        this.reloj = reloj;
    }

    @Override
    public void preparar(SolicitudDePdfDelParcial solicitud) {
        EnvioDelParcial envio =
                new EnvioDelParcial(
                        solicitud.envio(),
                        solicitud.periodo(),
                        solicitud.carrera(),
                        solicitud.version(),
                        solicitud.hashParcial(),
                        solicitud.enviadoPor(),
                        solicitud.enviadoEn());
        Optional<GeneracionDelPdfDelParcial> empezada =
                transaccion.ejecutar(
                        () -> {
                            pdfs.crearSiNoExiste(
                                    GeneracionDelPdfDelParcial.nueva(envio, reloj.instant()));
                            GeneracionDelPdfDelParcial generacion =
                                    pdfs.bloquear(envio.envio()).orElseThrow();
                            if (!generacion.iniciar(envio.enviadoPor(), reloj.instant())) {
                                return Optional.empty();
                            }
                            pdfs.guardar(generacion);
                            return Optional.of(generacion);
                        });
        empezada.ifPresent(generacion -> generar(generacion, envio.enviadoPor()));
    }

    @Override
    public List<EstadoDelPdfDelParcial> consultar(String periodo, QuienPideElPdf quien) {
        return pdfs.delPeriodo(periodo, quien.carreraQueLee()).stream()
                .map(fila -> estado(fila, quien))
                .toList();
    }

    @Override
    public ArchivoDelPdfDelParcial archivo(String periodo, UUID envio, QuienPideElPdf quien) {
        Fila fila = delPeriodo(periodo, envio);
        EnvioDelParcial delEnvio = fila.generacion().envio();
        if (!quien.lee(delEnvio.carrera())) {
            throw new PdfDeOtraCarrera();
        }
        PdfDelParcial pdf = fila.pdf().orElseThrow(EnvioSinPdf::new);
        byte[] bytes;
        try {
            bytes = almacen.leer(pdf.archivo());
        } catch (UncheckedIOException | IllegalArgumentException error) {
            LOG.error("No se pudo leer el PDF del parcial {}", pdf.archivo(), error);
            throw new ArchivoNoDisponible("No se pudo leer " + pdf.archivo());
        }
        if (!sha256(bytes).equals(pdf.sha256())) {
            LOG.error("El PDF del parcial {} no tiene su SHA-256 registrado", pdf.archivo());
            throw new ArchivoNoDisponible(pdf.archivo() + " no coincide con su SHA-256");
        }
        return new ArchivoDelPdfDelParcial(
                "parcial-"
                        + delEnvio.periodo()
                        + "-"
                        + delEnvio.carrera()
                        + "-v"
                        + delEnvio.version()
                        + "-"
                        + MOMENTO_DEL_NOMBRE.format(delEnvio.enviadoEn())
                        + ".pdf",
                pdf.sha256(),
                bytes);
    }

    // FR-013: solo con FALLIDA, en la misma petición, y con la versión y el hash del envío.
    @Override
    public EstadoDelPdfDelParcial generar(String periodo, UUID envio, QuienPideElPdf quien) {
        Fila fila = delPeriodo(periodo, envio);
        if (!quien.genera(fila.generacion().envio().carrera())) {
            throw new PdfDeOtraCarrera();
        }
        Optional<GeneracionDelPdfDelParcial> empezada =
                transaccion.ejecutar(
                        () -> {
                            GeneracionDelPdfDelParcial bloqueada =
                                    pdfs.bloquear(envio).orElseThrow(EnvioSinPdf::new);
                            if (!bloqueada.puedeReintentar()) {
                                return Optional.empty();
                            }
                            bloqueada.iniciar(quien.usuario(), reloj.instant());
                            pdfs.guardar(bloqueada);
                            return Optional.of(bloqueada);
                        });
        empezada.flatMap(generacion -> generar(generacion, quien.usuario()))
                .ifPresent(
                        fallo -> {
                            throw fallo;
                        });
        return estado(pdfs.de(envio).orElseThrow(EnvioSinPdf::new), quien);
    }

    // Una generación del periodo; un envío de otro periodo es como uno que no existe.
    private Fila delPeriodo(String periodo, UUID envio) {
        return pdfs.de(envio)
                .filter(fila -> fila.generacion().envio().periodo().equals(periodo))
                .orElseThrow(EnvioSinPdf::new);
    }

    /**
     * Genera y registra el PDF de una generación EN_CURSO, ya confirmada.
     *
     * @return la excepción que corresponde al fallo, si falló
     */
    private Optional<RuntimeException> generar(
            GeneracionDelPdfDelParcial generacion, String quien) {
        EnvioDelParcial envio = generacion.envio();
        PdfGenerado pdf;
        String sha256;
        String archivo;
        try {
            ParcialLeido parcial = contenido.contenido(envio.periodo(), envio.carrera());
            pdf = generador.generarParcial(new ContenidoDelPdfDelParcial(envio, parcial));
            sha256 = sha256(pdf.bytes());
            archivo = almacen.guardar(pdf.bytes(), sha256);
        } catch (RuntimeException fallo) {
            String motivo = motivoDe(fallo);
            LOG.warn(
                    "No se generó el PDF del parcial de {} en {} (envío {}): {}",
                    envio.carrera(),
                    envio.periodo(),
                    envio.envio(),
                    motivo,
                    fallo);
            transaccion.ejecutar(
                    () -> {
                        pdfs.bloquear(envio.envio())
                                .filter(una -> una.estado() != EstadoDeGeneracion.GENERADA)
                                .ifPresent(
                                        una -> {
                                            una.fallar(motivo, reloj.instant());
                                            pdfs.guardar(una);
                                        });
                        return motivo;
                    });
            return Optional.of(
                    fallo instanceof ParcialCambiado cambiado
                            ? cambiado
                            : new GeneracionFallida(motivo));
        }
        transaccion.ejecutar(
                () -> {
                    GeneracionDelPdfDelParcial bloqueada =
                            pdfs.bloquear(envio.envio()).orElseThrow();
                    if (bloqueada.estado() == EstadoDeGeneracion.GENERADA) {
                        return bloqueada;
                    }
                    Instant ahora = reloj.instant();
                    byte[] bytes = pdf.bytes();
                    PdfDelParcial registrado =
                            new PdfDelParcial(
                                    envio.envio(),
                                    sha256,
                                    archivo,
                                    bytes.length,
                                    pdf.paginas(),
                                    ahora);
                    pdfs.registrar(registrado);
                    bloqueada.completar(ahora);
                    pdfs.guardar(bloqueada);
                    registro.registrar(cambio(envio, registrado, quien));
                    return bloqueada;
                });
        return Optional.empty();
    }

    private static EstadoDelPdfDelParcial estado(Fila fila, QuienPideElPdf quien) {
        GeneracionDelPdfDelParcial generacion = fila.generacion();
        EnvioDelParcial envio = generacion.envio();
        boolean puedeGenerar = generacion.puedeReintentar() && quien.genera(envio.carrera());
        return new EstadoDelPdfDelParcial(
                envio.envio(),
                envio.carrera(),
                envio.version(),
                envio.hashParcial(),
                envio.enviadoPor(),
                envio.enviadoEn(),
                EstadoDelPdfDelParcial.Estado.valueOf(generacion.estado().name()),
                generacion.motivo(),
                fila.pdf()
                        .filter(una -> generacion.estado() == EstadoDeGeneracion.GENERADA)
                        .map(
                                una ->
                                        new EstadoDelPdfDelParcial.Pdf(
                                                una.sha256(), una.tamano(), una.paginas())),
                puedeGenerar ? List.of(EstadoDelPdfDelParcial.GENERAR) : List.of());
    }

    // El motivo que ve la pantalla: el del parcial cambiado, tal cual; el de lo inesperado, sin
    // detalles internos (principio IX), que quedan en el registro del proceso.
    private static String motivoDe(RuntimeException fallo) {
        if (fallo instanceof ParcialCambiado) {
            return ParcialCambiado.MOTIVO;
        }
        return "No se pudo generar el PDF. Vuelve a intentarlo; si sigue fallando, revisa el"
                + " registro del proceso.";
    }

    private static CambioDeFirma cambio(EnvioDelParcial envio, PdfDelParcial pdf, String quien) {
        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("periodo", envio.periodo());
        detalle.put("carrera", envio.carrera());
        detalle.put("envio", envio.envio().toString());
        detalle.put("version", envio.version());
        detalle.put("hashParcial", envio.hashParcial());
        detalle.put("sha256", pdf.sha256());
        return new CambioDeFirma(
                pdf.generadoEn(),
                quien,
                CambioDeFirma.PDF_DEL_PARCIAL_GENERADO,
                detalle,
                Map.of("estado", "GENERADA"));
    }

    private static String sha256(byte[] contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException("La JVM no tiene SHA-256", error);
        }
    }
}
