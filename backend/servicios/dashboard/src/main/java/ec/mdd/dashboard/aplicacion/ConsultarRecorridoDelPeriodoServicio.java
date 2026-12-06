package ec.mdd.dashboard.aplicacion;

import ec.mdd.dashboard.dominio.CarreraDelRecorrido;
import ec.mdd.dashboard.dominio.Evento;
import ec.mdd.dashboard.dominio.FirmasDeVersion;
import ec.mdd.dashboard.dominio.Recorrido;
import ec.mdd.dashboard.dominio.RecorridoDelPeriodo;
import ec.mdd.dashboard.dominio.SeccionDelRecorrido;
import ec.mdd.dashboard.puertos.entrada.ConsultarRecorridoDelPeriodo;
import ec.mdd.dashboard.puertos.salida.CarrerasConSede;
import ec.mdd.dashboard.puertos.salida.FirmasDeVersiones;
import ec.mdd.dashboard.puertos.salida.FuenteNoDisponible;
import ec.mdd.dashboard.puertos.salida.NombresDeUsuarios;
import ec.mdd.dashboard.puertos.salida.RecorridoDelFlujo;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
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
 * Arma el recorrido del periodo en dos tandas en paralelo, como el estado del periodo (D-130,
 * D-132):
 *
 * <ol>
 *   <li>el recorrido de Aprobación y las carreras de Académico;
 *   <li>si hay distributivo, las firmas de cada versión que llegó a firma y los nombres de quienes
 *       actuaron.
 * </ol>
 *
 * <p>Si el recorrido o las firmas fallan, su sección queda sin cargar. Si fallan los nombres o las
 * carreras, se muestran la cuenta y el código. No deja entrada en la bitácora.
 */
public final class ConsultarRecorridoDelPeriodoServicio implements ConsultarRecorridoDelPeriodo {

    private static final Logger LOG =
            LoggerFactory.getLogger(ConsultarRecorridoDelPeriodoServicio.class);

    /** Cómo se muestra lo que hizo el sistema. */
    static final String NOMBRE_DEL_SISTEMA = "Sistema";

    private final RecorridoDelFlujo flujo;
    private final CarrerasConSede carreras;
    private final FirmasDeVersiones firmas;
    private final NombresDeUsuarios nombres;
    private final Clock reloj;

    /**
     * Crea el caso de uso.
     *
     * @param flujo el recorrido, de Aprobación
     * @param carreras las carreras, de Académico
     * @param firmas las firmas por versión, de Firma
     * @param nombres los nombres, de Usuarios
     * @param reloj la hora de la consulta
     */
    public ConsultarRecorridoDelPeriodoServicio(
            RecorridoDelFlujo flujo,
            CarrerasConSede carreras,
            FirmasDeVersiones firmas,
            NombresDeUsuarios nombres,
            Clock reloj) {
        this.flujo = flujo;
        this.carreras = carreras;
        this.firmas = firmas;
        this.nombres = nombres;
        this.reloj = reloj;
    }

    @Override
    public RecorridoDelPeriodo recorrido(String periodo) {
        Instant consultadoEn = reloj.instant();
        try (ExecutorService hilos = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Optional<Recorrido>> pedidoDelRecorrido =
                    hilos.submit(() -> flujo.recorrido(periodo));
            Future<List<CarreraDelRecorrido>> pedidoDeCarreras = hilos.submit(carreras::carreras);
            Optional<Optional<Recorrido>> leido = esperar(pedidoDelRecorrido, "recorrido");
            if (leido.isPresent() && leido.get().isEmpty()) {
                pedidoDeCarreras.cancel(true);
                return RecorridoDelPeriodo.sinDistributivo(periodo, consultadoEn);
            }
            if (leido.isEmpty()) {
                return new RecorridoDelPeriodo(
                        periodo,
                        consultadoEn,
                        true,
                        esperar(pedidoDeCarreras, "carreras").orElse(List.of()),
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        Set.of(SeccionDelRecorrido.RECORRIDO));
            }
            Recorrido recorrido = leido.get().get();
            List<String> cuentas = recorrido.cuentas();
            Optional<Future<Map<String, String>>> pedidoDeNombres =
                    cuentas.isEmpty()
                            ? Optional.empty()
                            : Optional.of(hilos.submit(() -> nombres.nombres(cuentas)));
            List<Future<Optional<FirmasDeVersion>>> pedidosDeFirmas = new ArrayList<>();
            for (int version : recorrido.versionesEnFirma()) {
                pedidosDeFirmas.add(hilos.submit(() -> firmas.firmas(periodo, version)));
            }

            Set<SeccionDelRecorrido> sinCargar = EnumSet.noneOf(SeccionDelRecorrido.class);
            List<CarreraDelRecorrido> leidas =
                    esperar(pedidoDeCarreras, "carreras")
                            .orElseGet(() -> soloCodigos(recorrido.eventos()));
            Map<String, String> nombresLeidos =
                    pedidoDeNombres.flatMap(pedido -> esperar(pedido, "nombres")).orElse(Map.of());
            List<FirmasDeVersion> leidasDeFirma = new ArrayList<>();
            for (Future<Optional<FirmasDeVersion>> pedido : pedidosDeFirmas) {
                Optional<Optional<FirmasDeVersion>> una = esperar(pedido, "firmas");
                if (una.isEmpty()) {
                    sinCargar.add(SeccionDelRecorrido.FIRMAS);
                } else {
                    una.get().ifPresent(leidasDeFirma::add);
                }
            }
            return new RecorridoDelPeriodo(
                    periodo,
                    consultadoEn,
                    true,
                    leidas,
                    recorrido.etapas(),
                    recorrido.tramos(),
                    recorrido.eventos().stream()
                            .map(evento -> conNombre(evento, nombresLeidos))
                            .toList(),
                    sinCargar.isEmpty() ? leidasDeFirma : List.of(),
                    sinCargar);
        }
    }

    private static Evento conNombre(Evento evento, Map<String, String> nombres) {
        if (evento.delSistema()) {
            return evento.conNombre(NOMBRE_DEL_SISTEMA);
        }
        return evento.conNombre(nombres.getOrDefault(evento.quien(), evento.quien()));
    }

    // Sin Académico, las carreras que aparecen en los eventos, con el código como nombre.
    private static List<CarreraDelRecorrido> soloCodigos(List<Evento> eventos) {
        return eventos.stream()
                .flatMap(evento -> evento.carrera().stream())
                .distinct()
                .sorted()
                .map(CarreraDelRecorrido::soloCodigo)
                .toList();
    }

    // Vacío si la fuente no está disponible. Cualquier otra excepción es un error del MDD y se
    // propaga.
    private static <T> Optional<T> esperar(Future<T> pedido, String seccion) {
        try {
            return Optional.of(pedido.get());
        } catch (ExecutionException falla) {
            if (falla.getCause() instanceof FuenteNoDisponible noDisponible) {
                LOG.warn(
                        "Recorrido del periodo: {} sin cargar: {}",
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
            throw new IllegalStateException(
                    "Se interrumpió el recorrido del periodo", interrumpido);
        }
    }
}
