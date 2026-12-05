package ec.mdd.dashboard.aplicacion;

import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.EstadoDelPeriodo;
import ec.mdd.dashboard.dominio.FirmasDelPeriodo;
import ec.mdd.dashboard.dominio.InconsistenciasAbiertas;
import ec.mdd.dashboard.dominio.Seccion;
import ec.mdd.dashboard.puertos.entrada.ConsultarEstadoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.DocumentoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FlujoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.dashboard.puertos.salida.InconsistenciasDelPeriodo;
import ec.mdd.dashboard.puertos.salida.NombresDeCarreras;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Arma el estado del periodo en el momento (F02-H03, D-17, D-130), sin guardar nada ni dejar
 * entrada en la bitácora (FR-010).
 *
 * <p>Consulta en dos tandas, cada una en paralelo: primero el flujo y los nombres de las carreras;
 * después, si el periodo tiene distributivo, Firma y Generación. Cada consulta tiene el plazo de
 * las consultas entre procesos. Una fuente que falla deja su sección sin cargar y las demás se
 * responden (FR-008); si fallan los nombres, cada carrera queda con su código.
 */
public final class ConsultarEstadoDelPeriodoServicio implements ConsultarEstadoDelPeriodo {

    private static final Logger LOG =
            LoggerFactory.getLogger(ConsultarEstadoDelPeriodoServicio.class);

    private final FlujoDelPeriodo flujo;
    private final NombresDeCarreras nombres;
    private final DocumentoDelPeriodo documento;
    private final InconsistenciasDelPeriodo inconsistencias;
    private final Clock reloj;

    /**
     * @param flujo el flujo, de Aprobación
     * @param nombres el nombre de cada carrera, de Académico
     * @param documento el documento firmable, de Firma
     * @param inconsistencias la cuenta de inconsistencias abiertas, de Generación
     * @param reloj el reloj de {@code consultadoEn}
     */
    public ConsultarEstadoDelPeriodoServicio(
            FlujoDelPeriodo flujo,
            NombresDeCarreras nombres,
            DocumentoDelPeriodo documento,
            InconsistenciasDelPeriodo inconsistencias,
            Clock reloj) {
        this.flujo = flujo;
        this.nombres = nombres;
        this.documento = documento;
        this.inconsistencias = inconsistencias;
        this.reloj = reloj;
    }

    @Override
    public EstadoDelPeriodo estado(String periodo) {
        Instant consultadoEn = reloj.instant();
        try (ExecutorService hilos = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Optional<DistributivoDelPeriodo>> pedidoDelFlujo =
                    hilos.submit(() -> flujo.flujo(periodo));
            Future<Map<String, String>> pedidoDeNombres = hilos.submit(nombres::nombres);
            Optional<Optional<DistributivoDelPeriodo>> leido = esperar(pedidoDelFlujo, "flujo");
            if (leido.isPresent() && leido.get().isEmpty()) {
                pedidoDeNombres.cancel(true);
                return EstadoDelPeriodo.sinDistributivo(periodo, consultadoEn);
            }
            Future<FirmasDelPeriodo> pedidoDeFirmas =
                    hilos.submit(() -> documento.documento(periodo));
            Future<Optional<InconsistenciasAbiertas>> pedidoDeInconsistencias =
                    hilos.submit(() -> inconsistencias.abiertas(periodo));

            Set<Seccion> sinCargar = EnumSet.noneOf(Seccion.class);
            Map<String, String> nombresLeidos =
                    esperar(pedidoDeNombres, "nombres de carreras").orElse(Map.of());
            Optional<DistributivoDelPeriodo> distributivo =
                    leido.flatMap(uno -> uno).map(uno -> uno.conNombres(nombresLeidos));
            if (leido.isEmpty()) {
                sinCargar.add(Seccion.FLUJO);
            }
            Optional<FirmasDelPeriodo> firmas = esperar(pedidoDeFirmas, "firmas");
            if (firmas.isEmpty()) {
                sinCargar.add(Seccion.FIRMAS);
            }
            Optional<Optional<InconsistenciasAbiertas>> abiertas =
                    esperar(pedidoDeInconsistencias, "inconsistencias");
            if (abiertas.isEmpty()) {
                sinCargar.add(Seccion.INCONSISTENCIAS);
            }
            return new EstadoDelPeriodo(
                    periodo,
                    consultadoEn,
                    true,
                    distributivo,
                    firmas,
                    abiertas.flatMap(una -> una),
                    sinCargar);
        }
    }

    // Vacío si la fuente no está disponible. Cualquier otra excepción es un error del MDD y se
    // propaga.
    private static <T> Optional<T> esperar(Future<T> pedido, String seccion) {
        try {
            return Optional.of(pedido.get());
        } catch (ExecutionException falla) {
            if (falla.getCause() instanceof FuenteNoDisponible noDisponible) {
                LOG.warn(
                        "Estado del periodo: {} sin cargar: {}",
                        seccion,
                        noDisponible.getMessage());
                return Optional.empty();
            }
            if (falla.getCause() instanceof RuntimeException error) {
                throw error;
            }
            throw new IllegalStateException(falla.getCause());
        } catch (InterruptedException interrumpido) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Se interrumpió el estado del periodo", interrumpido);
        }
    }
}
