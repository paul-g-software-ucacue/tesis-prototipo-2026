package ec.mdd.firma.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ec.mdd.firma.dominio.ArchivoNoDisponible;
import ec.mdd.firma.dominio.ContenidoDelDocumento.Horas;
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
import ec.mdd.firma.puertos.entrada.QuienPideElPdf;
import ec.mdd.firma.puertos.entrada.SolicitudDePdfDelParcial;
import ec.mdd.firma.puertos.salida.AlmacenDeDocumentos;
import ec.mdd.firma.puertos.salida.ContenidoDelParcialParaPdf;
import ec.mdd.firma.puertos.salida.GeneradorDePdf;
import ec.mdd.firma.puertos.salida.RegistroDeCambios;
import ec.mdd.firma.puertos.salida.RegistroDeCambios.CambioDeFirma;
import ec.mdd.firma.puertos.salida.RepositorioPdfsDelParcial;
import ec.mdd.firma.puertos.salida.Transaccion;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * El PDF del parcial de cada envío (F09-H01, research §2 a §8, data-model.md): Aprobación avisa el
 * envío, Firma genera en tres pasos, guarda por el hash y registra una vez. Generación, el PDF y el
 * almacén con dobles; las generaciones en memoria.
 */
class PdfDelParcialServicioTest {

    private static final String PERIODO = "2026-I";
    private static final Instant ENVIADO = Instant.parse("2026-12-04T15:32:10Z");
    private static final Instant AHORA = Instant.parse("2026-12-04T15:32:15Z");
    private static final String HASH = "e".repeat(64);
    private static final String OTRO_HASH = "f".repeat(64);
    private static final byte[] PDF = "%PDF-1.7 parcial".getBytes(StandardCharsets.US_ASCII);
    private static final QuienPideElPdf COORDINADOR_TDS =
            new QuienPideElPdf("coordinacion.demo", Optional.of("TDS"), true, Optional.of("TDS"));
    private static final QuienPideElPdf COORDINADOR_ISW =
            new QuienPideElPdf("otra.demo", Optional.of("ISW"), true, Optional.of("ISW"));
    private static final QuienPideElPdf RESPONSABLE =
            new QuienPideElPdf("consolidacion.demo", Optional.empty(), false, Optional.empty());

    private final PdfsEnMemoria pdfs = new PdfsEnMemoria();
    private final ContenidoDelParcialParaPdf contenido = mock(ContenidoDelParcialParaPdf.class);
    private final GeneradorDePdf generador = mock(GeneradorDePdf.class);
    private final AlmacenDeDocumentos almacen = mock(AlmacenDeDocumentos.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final List<String> eventos = new ArrayList<>();
    private boolean dentro;
    private final Transaccion transaccion =
            new Transaccion() {
                @Override
                public <T> T ejecutar(Supplier<T> trabajo) {
                    eventos.add("transaccion");
                    dentro = true;
                    try {
                        return trabajo.get();
                    } finally {
                        dentro = false;
                    }
                }
            };
    private final PdfDelParcialServicio servicio =
            new PdfDelParcialServicio(
                    pdfs,
                    contenido,
                    generador,
                    almacen,
                    registro,
                    transaccion,
                    Clock.fixed(AHORA, ZoneOffset.UTC));

    @BeforeEach
    void conTodo() {
        when(contenido.contenido(PERIODO, "TDS"))
                .thenAnswer(
                        uso -> {
                            eventos.add(dentro ? "contenido dentro" : "contenido");
                            return parcial(1, HASH);
                        });
        when(generador.generarParcial(any())).thenReturn(new PdfGenerado(PDF, 2));
        when(almacen.guardar(any(), anyString()))
                .thenAnswer(uso -> "documentos/" + uso.getArgument(1) + ".pdf");
    }

    // --- US1: generar al enviar ---

    @Test
    void dadoUnEnvio_cuandoSePrepara_entoncesGeneraEnTresPasosYRegistraUnaVez() {
        UUID envio = UUID.randomUUID();

        servicio.preparar(solicitud(envio, HASH));

        // research §2 y data-model: la generación EN_CURSO se confirma; el contenido, fuera.
        assertThat(eventos).containsExactly("transaccion", "contenido", "transaccion");
        String sha = sha256(PDF);
        verify(almacen).guardar(PDF, sha);
        RepositorioPdfsDelParcial.Fila fila = pdfs.de(envio).orElseThrow();
        assertThat(fila.generacion().estado()).isEqualTo(EstadoDeGeneracion.GENERADA);
        PdfDelParcial pdf = fila.pdf().orElseThrow();
        assertThat(pdf.sha256()).isEqualTo(sha);
        assertThat(pdf.archivo()).isEqualTo("documentos/" + sha + ".pdf");
        assertThat(pdf.tamano()).isEqualTo(PDF.length);
        assertThat(pdf.paginas()).isEqualTo(2);
        assertThat(pdfs.registrados).isEqualTo(1);
    }

    @Test
    void dadoUnEnvio_cuandoSeGenera_entoncesLaBitacoraTieneElPeriodoLaCarreraElHashYLaHuella() {
        UUID envio = UUID.randomUUID();

        servicio.preparar(solicitud(envio, HASH));

        ArgumentCaptor<CambioDeFirma> cambio = ArgumentCaptor.forClass(CambioDeFirma.class);
        verify(registro).registrar(cambio.capture());
        assertThat(cambio.getValue().accion()).isEqualTo("PDF_DEL_PARCIAL_GENERADO");
        assertThat(cambio.getValue().usuario()).isEqualTo("coordinacion.demo");
        Map<String, Object> esperado = new LinkedHashMap<>();
        esperado.put("periodo", PERIODO);
        esperado.put("carrera", "TDS");
        esperado.put("envio", envio.toString());
        esperado.put("version", 1);
        esperado.put("hashParcial", HASH);
        esperado.put("sha256", sha256(PDF));
        assertThat(cambio.getValue().detalle()).isEqualTo(esperado);
    }

    @Test
    void dadoUnEnvioYaGenerado_cuandoSeVuelveAPreparar_entoncesNoHaceNada() {
        UUID envio = UUID.randomUUID();
        servicio.preparar(solicitud(envio, HASH));
        eventos.clear();

        servicio.preparar(solicitud(envio, HASH));

        assertThat(eventos).containsExactly("transaccion");
        assertThat(pdfs.registrados).isEqualTo(1);
        verify(registro).registrar(any());
    }

    @Test
    void dadaUnaGeneracionQueQuedoEnCursoPorUnaCaida_cuandoElAvisoSeRepite_entoncesLaRetoma() {
        UUID envio = UUID.randomUUID();
        pdfs.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(envio(envio, HASH), ENVIADO));

        servicio.preparar(solicitud(envio, HASH));

        assertThat(pdfs.de(envio).orElseThrow().generacion().estado())
                .isEqualTo(EstadoDeGeneracion.GENERADA);
        assertThat(pdfs.registrados).isEqualTo(1);
    }

    @Test
    void dadasDosGeneracionesDelMismoEnvio_cuandoLaSegundaLlegaAlPaso3_entoncesNoRegistraNada() {
        UUID envio = UUID.randomUUID();
        // La otra generación termina mientras esta está fuera de la transacción.
        when(almacen.guardar(any(), anyString()))
                .thenAnswer(
                        uso -> {
                            pdfs.completarPorOtra(envio, sha256(PDF));
                            return "documentos/" + uso.getArgument(1) + ".pdf";
                        });

        servicio.preparar(solicitud(envio, HASH));

        assertThat(pdfs.registrados).isEqualTo(1);
        verify(registro, never()).registrar(any());
    }

    @Test
    void dadosDosEnviosConElMismoContenido_cuandoSePreparan_entoncesHayDosPdf() {
        UUID primero = UUID.randomUUID();
        UUID segundo = UUID.randomUUID();

        servicio.preparar(solicitud(primero, HASH));
        servicio.preparar(solicitud(segundo, HASH));

        assertThat(pdfs.de(primero).orElseThrow().pdf()).isPresent();
        assertThat(pdfs.de(segundo).orElseThrow().pdf()).isPresent();
        assertThat(pdfs.registrados).isEqualTo(2);
    }

    // --- US5: la falla ---

    @Test
    void dadoUnFalloDelContenido_cuandoSePrepara_entoncesQuedaFallidaSinRelanzar() {
        UUID envio = UUID.randomUUID();
        when(contenido.contenido(PERIODO, "TDS"))
                .thenThrow(new IllegalStateException("Datos no respondió: detalle interno"));

        servicio.preparar(solicitud(envio, HASH));

        GeneracionDelPdfDelParcial generacion = pdfs.de(envio).orElseThrow().generacion();
        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.FALLIDA);
        // Sin detalles internos (principio IX).
        assertThat(generacion.motivo().orElseThrow()).doesNotContain("detalle interno");
        verifyNoInteractions(registro);
    }

    @Test
    void dadoUnFalloDelDisco_cuandoSePrepara_entoncesQuedaFallida() {
        UUID envio = UUID.randomUUID();
        when(almacen.guardar(any(), anyString()))
                .thenThrow(new UncheckedIOException(new java.io.IOException("disco lleno")));

        servicio.preparar(solicitud(envio, HASH));

        assertThat(pdfs.de(envio).orElseThrow().generacion().estado())
                .isEqualTo(EstadoDeGeneracion.FALLIDA);
        assertThat(pdfs.registrados).isZero();
    }

    @Test
    void dadoUnParcialQueYaNoEsElDelEnvio_cuandoSePrepara_entoncesQuedaFallidaConSuMotivo() {
        UUID envio = UUID.randomUUID();

        servicio.preparar(solicitud(envio, OTRO_HASH));

        GeneracionDelPdfDelParcial generacion = pdfs.de(envio).orElseThrow().generacion();
        assertThat(generacion.estado()).isEqualTo(EstadoDeGeneracion.FALLIDA);
        assertThat(generacion.motivo()).contains(ParcialCambiado.MOTIVO);
        verify(generador, never()).generarParcial(any());
    }

    @Test
    void dadoUnPdfFallido_cuandoElCoordinadorLoGenera_entoncesQuedaGeneradoASuNombre() {
        UUID envio = fallido();

        EstadoDelPdfDelParcial estado = servicio.generar(PERIODO, envio, COORDINADOR_TDS);

        assertThat(estado.estado()).isEqualTo(EstadoDelPdfDelParcial.Estado.GENERADA);
        assertThat(estado.pdf()).isPresent();
        assertThat(pdfs.de(envio).orElseThrow().generacion().pedidaPor())
                .isEqualTo("coordinacion.demo");
        ArgumentCaptor<CambioDeFirma> cambio = ArgumentCaptor.forClass(CambioDeFirma.class);
        verify(registro).registrar(cambio.capture());
        assertThat(cambio.getValue().usuario()).isEqualTo("coordinacion.demo");
    }

    @Test
    void dadoUnPdfFallido_cuandoVuelveAFallar_entoncesGeneracionFallidaConSuMotivo() {
        UUID envio = fallido();
        when(contenido.contenido(PERIODO, "TDS"))
                .thenThrow(new IllegalStateException("Datos sigue sin responder"));

        assertThatThrownBy(() -> servicio.generar(PERIODO, envio, COORDINADOR_TDS))
                .isInstanceOfSatisfying(
                        GeneracionFallida.class, error -> assertThat(error.motivo()).isNotBlank());
        assertThat(pdfs.de(envio).orElseThrow().generacion().estado())
                .isEqualTo(EstadoDeGeneracion.FALLIDA);
    }

    @Test
    void dadoUnPdfFallidoDeUnParcialQueCambio_cuandoSeGenera_entoncesParcialCambiado() {
        UUID envio = UUID.randomUUID();
        servicio.preparar(solicitud(envio, OTRO_HASH));

        assertThatThrownBy(() -> servicio.generar(PERIODO, envio, COORDINADOR_TDS))
                .isInstanceOf(ParcialCambiado.class);
    }

    @Test
    void dadoUnPdfGeneradoOEnCurso_cuandoSePideGenerar_entoncesDevuelveElEstadoSinCambios() {
        UUID generado = UUID.randomUUID();
        servicio.preparar(solicitud(generado, HASH));
        UUID enCurso = UUID.randomUUID();
        pdfs.crearSiNoExiste(GeneracionDelPdfDelParcial.nueva(envio(enCurso, HASH), ENVIADO));
        eventos.clear();

        assertThat(servicio.generar(PERIODO, generado, COORDINADOR_TDS).estado())
                .isEqualTo(EstadoDelPdfDelParcial.Estado.GENERADA);
        assertThat(servicio.generar(PERIODO, enCurso, COORDINADOR_TDS).estado())
                .isEqualTo(EstadoDelPdfDelParcial.Estado.EN_CURSO);
        assertThat(eventos).doesNotContain("contenido");
        assertThat(pdfs.registrados).isEqualTo(1);
    }

    @Test
    void dadoElPdfDeOtraCarrera_cuandoOtroCoordinadorLoGenera_entoncesPdfDeOtraCarrera() {
        UUID envio = fallido();

        assertThatThrownBy(() -> servicio.generar(PERIODO, envio, COORDINADOR_ISW))
                .isInstanceOf(PdfDeOtraCarrera.class);
        assertThatThrownBy(() -> servicio.generar(PERIODO, envio, RESPONSABLE))
                .isInstanceOf(PdfDeOtraCarrera.class);
    }

    @Test
    void dadoUnEnvioSinGeneracionODeOtroPeriodo_cuandoSePideGenerar_entoncesEnvioSinPdf() {
        UUID envio = fallido();

        assertThatThrownBy(() -> servicio.generar(PERIODO, UUID.randomUUID(), COORDINADOR_TDS))
                .isInstanceOf(EnvioSinPdf.class);
        assertThatThrownBy(() -> servicio.generar("2025-II", envio, COORDINADOR_TDS))
                .isInstanceOf(EnvioSinPdf.class);
    }

    // --- US1 y US5: la consulta ---

    @Test
    void dadosEnviosDeDosCarreras_cuandoConsultaElCoordinador_entoncesSoloLosDeSuCarrera() {
        servicio.preparar(solicitud(UUID.randomUUID(), HASH));
        pdfs.crearSiNoExiste(
                GeneracionDelPdfDelParcial.nueva(
                        new EnvioDelParcial(
                                UUID.randomUUID(), PERIODO, "ISW", 1, HASH, "otra", ENVIADO),
                        ENVIADO));

        assertThat(servicio.consultar(PERIODO, COORDINADOR_TDS))
                .extracting(EstadoDelPdfDelParcial::carrera)
                .containsExactly("TDS");
        assertThat(servicio.consultar(PERIODO, RESPONSABLE))
                .extracting(EstadoDelPdfDelParcial::carrera)
                .containsExactly("ISW", "TDS");
        verify(registro).registrar(any());
    }

    @Test
    void dadoUnPdfGenerado_cuandoSeConsulta_entoncesTraeSuHuellaYNingunaAccion() {
        UUID envio = UUID.randomUUID();
        servicio.preparar(solicitud(envio, HASH));

        EstadoDelPdfDelParcial estado = servicio.consultar(PERIODO, COORDINADOR_TDS).getFirst();

        assertThat(estado.envio()).isEqualTo(envio);
        assertThat(estado.version()).isEqualTo(1);
        assertThat(estado.hashParcial()).isEqualTo(HASH);
        assertThat(estado.enviadoPor()).isEqualTo("coordinacion.demo");
        assertThat(estado.enviadoEn()).isEqualTo(ENVIADO);
        assertThat(estado.pdf())
                .contains(new EstadoDelPdfDelParcial.Pdf(sha256(PDF), PDF.length, 2));
        assertThat(estado.motivo()).isEmpty();
        assertThat(estado.acciones()).isEmpty();
    }

    @Test
    void dadoUnPdfFallido_cuandoSeConsulta_entoncesGenerarSoloParaQuienApruebaSuCarrera() {
        fallido();

        assertThat(servicio.consultar(PERIODO, COORDINADOR_TDS).getFirst().acciones())
                .containsExactly(EstadoDelPdfDelParcial.GENERAR);
        assertThat(servicio.consultar(PERIODO, RESPONSABLE).getFirst().acciones()).isEmpty();
        assertThat(servicio.consultar(PERIODO, RESPONSABLE).getFirst().motivo()).isPresent();
    }

    // --- US3: la descarga ---

    @Test
    void dadoUnPdfGenerado_cuandoSeDescarga_entoncesElArchivoConSuNombreYSuHuella() {
        UUID envio = UUID.randomUUID();
        servicio.preparar(solicitud(envio, HASH));
        String sha = sha256(PDF);
        when(almacen.leer("documentos/" + sha + ".pdf")).thenReturn(PDF);

        ArchivoDelPdfDelParcial archivo = servicio.archivo(PERIODO, envio, RESPONSABLE);

        assertThat(archivo.nombre()).isEqualTo("parcial-2026-I-TDS-v1-20261204T153210Z.pdf");
        assertThat(archivo.sha256()).isEqualTo(sha);
        assertThat(archivo.contenido()).isEqualTo(PDF);
        // Consultar y descargar no dejan entrada (FR-018): solo la de la generación.
        verify(registro).registrar(any());
    }

    @Test
    void dadoElPdfDeOtraCarrera_cuandoOtroCoordinadorLoDescarga_entoncesPdfDeOtraCarrera() {
        UUID envio = UUID.randomUUID();
        servicio.preparar(solicitud(envio, HASH));

        assertThatThrownBy(() -> servicio.archivo(PERIODO, envio, COORDINADOR_ISW))
                .isInstanceOf(PdfDeOtraCarrera.class);
    }

    @Test
    void dadoUnEnvioDeOtroPeriodoOSinPdf_cuandoSeDescarga_entoncesEnvioSinPdf() {
        UUID generado = UUID.randomUUID();
        servicio.preparar(solicitud(generado, HASH));
        UUID sinPdf = fallido();

        assertThatThrownBy(() -> servicio.archivo("2025-II", generado, RESPONSABLE))
                .isInstanceOf(EnvioSinPdf.class);
        assertThatThrownBy(() -> servicio.archivo(PERIODO, sinPdf, RESPONSABLE))
                .isInstanceOf(EnvioSinPdf.class);
        assertThatThrownBy(() -> servicio.archivo(PERIODO, UUID.randomUUID(), RESPONSABLE))
                .isInstanceOf(EnvioSinPdf.class);
    }

    @Test
    void dadoUnArchivoQueFaltaOQueCambio_cuandoSeDescarga_entoncesArchivoNoDisponible() {
        UUID envio = UUID.randomUUID();
        servicio.preparar(solicitud(envio, HASH));
        String nombre = "documentos/" + sha256(PDF) + ".pdf";

        when(almacen.leer(nombre)).thenReturn("otro".getBytes(StandardCharsets.US_ASCII));
        assertThatThrownBy(() -> servicio.archivo(PERIODO, envio, RESPONSABLE))
                .isInstanceOf(ArchivoNoDisponible.class);

        when(almacen.leer(nombre))
                .thenThrow(new UncheckedIOException(new java.io.IOException("no existe")));
        assertThatThrownBy(() -> servicio.archivo(PERIODO, envio, RESPONSABLE))
                .isInstanceOf(ArchivoNoDisponible.class);
    }

    // Un envío cuyo PDF falló porque Datos no respondió; después, todo responde.
    private UUID fallido() {
        UUID envio = UUID.randomUUID();
        when(contenido.contenido(PERIODO, "TDS"))
                .thenThrow(new IllegalStateException("Datos no respondió"))
                .thenAnswer(uso -> parcial(1, HASH));
        servicio.preparar(solicitud(envio, HASH));
        return envio;
    }

    private static SolicitudDePdfDelParcial solicitud(UUID envio, String hash) {
        return new SolicitudDePdfDelParcial(
                envio, PERIODO, "TDS", 1, hash, "coordinacion.demo", ENVIADO);
    }

    private static EnvioDelParcial envio(UUID envio, String hash) {
        return new EnvioDelParcial(envio, PERIODO, "TDS", 1, hash, "coordinacion.demo", ENVIADO);
    }

    private static ParcialLeido parcial(int version, String hash) {
        Horas horas =
                new Horas(
                        new BigDecimal("8"),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO);
        return new ParcialLeido(version, hash, "DESARROLLO DE SOFTWARE", 2, horas, List.of());
    }

    private static String sha256(byte[] contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (java.security.NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    /** Las generaciones y los PDF en memoria, con la misma regla de un PDF por envío. */
    private static final class PdfsEnMemoria implements RepositorioPdfsDelParcial {

        private final Map<UUID, GeneracionDelPdfDelParcial> generaciones = new LinkedHashMap<>();
        private final Map<UUID, PdfDelParcial> registradosPorEnvio = new LinkedHashMap<>();
        private int registrados;

        @Override
        public void crearSiNoExiste(GeneracionDelPdfDelParcial nueva) {
            generaciones.putIfAbsent(nueva.envio().envio(), copia(nueva));
        }

        @Override
        public Optional<GeneracionDelPdfDelParcial> bloquear(UUID envio) {
            return Optional.ofNullable(generaciones.get(envio)).map(PdfsEnMemoria::copia);
        }

        @Override
        public void guardar(GeneracionDelPdfDelParcial generacion) {
            generaciones.put(generacion.envio().envio(), copia(generacion));
        }

        @Override
        public void registrar(PdfDelParcial pdf) {
            if (registradosPorEnvio.putIfAbsent(pdf.envio(), pdf) != null) {
                throw new IllegalStateException("Ya tiene PDF");
            }
            registrados++;
        }

        @Override
        public List<Fila> delPeriodo(String periodo, Optional<String> carrera) {
            return generaciones.values().stream()
                    .filter(una -> una.envio().periodo().equals(periodo))
                    .filter(una -> carrera.map(una.envio().carrera()::equals).orElse(true))
                    .sorted(
                            Comparator.comparing(
                                            (GeneracionDelPdfDelParcial una) ->
                                                    una.envio().carrera())
                                    .thenComparing(
                                            una -> una.envio().enviadoEn(),
                                            Comparator.reverseOrder()))
                    .map(una -> new Fila(copia(una), pdfDe(una.envio().envio())))
                    .toList();
        }

        @Override
        public Optional<Fila> de(UUID envio) {
            return Optional.ofNullable(generaciones.get(envio))
                    .map(una -> new Fila(copia(una), pdfDe(envio)));
        }

        void completarPorOtra(UUID envio, String sha) {
            GeneracionDelPdfDelParcial generacion = generaciones.get(envio);
            registrar(
                    new PdfDelParcial(
                            envio, sha, "documentos/" + sha + ".pdf", PDF.length, 2, AHORA));
            generacion.completar(AHORA);
        }

        private Optional<PdfDelParcial> pdfDe(UUID envio) {
            return Optional.ofNullable(registradosPorEnvio.get(envio));
        }

        private static GeneracionDelPdfDelParcial copia(GeneracionDelPdfDelParcial una) {
            return GeneracionDelPdfDelParcial.de(
                    una.envio(), una.estado(), una.motivo(), una.pedidaPor(), una.actualizadaEn());
        }
    }
}
