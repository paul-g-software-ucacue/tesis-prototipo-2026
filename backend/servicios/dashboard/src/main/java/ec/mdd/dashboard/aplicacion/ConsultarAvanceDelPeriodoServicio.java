package ec.mdd.dashboard.aplicacion;

import ec.mdd.dashboard.dominio.AvanceDelPeriodo;
import ec.mdd.dashboard.dominio.DistributivoDelPeriodo;
import ec.mdd.dashboard.dominio.InconsistenciasPorCarrera;
import ec.mdd.dashboard.dominio.SeccionDelAvance;
import ec.mdd.dashboard.puertos.entrada.ConsultarAvanceDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FlujoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.dashboard.puertos.salida.InconsistenciasDeCadaCarrera;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Arma el avance por carrera en el momento (historia 2 de D-131, D-133), sin guardar nada ni dejar
 * entrada en la bitácora. Pide en paralelo el flujo a Aprobación y las inconsistencias por carrera
 * a Generación. Sin distributivo según el flujo, no hay avance. Una fuente que falla deja su
 * sección sin cargar; si Generación dice que no hay distributivo cuando el flujo dice que sí, sus
 * cuentas tampoco se muestran, para no dibujar ceros que no son (FR-010).
 */
public final class ConsultarAvanceDelPeriodoServicio implements ConsultarAvanceDelPeriodo {

    private static final Logger LOG =
            LoggerFactory.getLogger(ConsultarAvanceDelPeriodoServicio.class);

    private final FlujoDelPeriodo flujo;
    private final InconsistenciasDeCadaCarrera inconsistencias;
    private final Clock reloj;

    /**
     * @param flujo el flujo, de Aprobación
     * @param inconsistencias las inconsistencias por carrera, de Generación
     * @param reloj el reloj de {@code consultadoEn}
     */
    public ConsultarAvanceDelPeriodoServicio(
            FlujoDelPeriodo flujo, InconsistenciasDeCadaCarrera inconsistencias, Clock reloj) {
        this.flujo = flujo;
        this.inconsistencias = inconsistencias;
        this.reloj = reloj;
    }

    @Override
    public AvanceDelPeriodo avance(String periodo) {
        Instant consultadoEn = reloj.instant();
        try (ExecutorService hilos = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Optional<DistributivoDelPeriodo>> pedidoDelFlujo =
                    hilos.submit(() -> flujo.flujo(periodo));
            Future<Optional<InconsistenciasPorCarrera>> pedidoDeInconsistencias =
                    hilos.submit(() -> inconsistencias.porCarrera(periodo));
            Optional<Optional<DistributivoDelPeriodo>> leido = esperar(pedidoDelFlujo, "flujo");
            if (leido.isPresent() && leido.get().isEmpty()) {
                pedidoDeInconsistencias.cancel(true);
                return AvanceDelPeriodo.sinDistributivo(periodo, consultadoEn);
            }
            Set<SeccionDelAvance> sinCargar = EnumSet.noneOf(SeccionDelAvance.class);
            if (leido.isEmpty()) {
                sinCargar.add(SeccionDelAvance.PARCIALES);
            }
            Optional<InconsistenciasPorCarrera> cuentas =
                    esperar(pedidoDeInconsistencias, "inconsistencias").flatMap(una -> una);
            if (cuentas.isEmpty()) {
                sinCargar.add(SeccionDelAvance.INCONSISTENCIAS);
            }
            return new AvanceDelPeriodo(
                    periodo,
                    consultadoEn,
                    true,
                    leido.flatMap(uno -> uno)
                            .map(DistributivoDelPeriodo::parciales)
                            .orElse(List.of()),
                    cuentas,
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
                        "Avance del periodo: {} sin cargar: {}",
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
            throw new IllegalStateException("Se interrumpió el avance del periodo", interrumpido);
        }
    }
}
