package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.dominio.EstadoDelPaso;
import ec.mdd.dashboard.dominio.FirmasDeVersion;
import ec.mdd.dashboard.dominio.PasoDeFirma;
import ec.mdd.dashboard.puertos.salida.FirmasDeVersiones;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Las firmas de una versión, por la ruta interna de Firma (D-120, D-132): {@code
 * /interno/firma/periodos/{periodo}/versiones/{numero}/firmas}. Un 404 es una versión sin
 * documento.
 */
public final class FirmasDesdeFirma implements FirmasDeVersiones {

    private final ConsultasEntreProcesos consultas;
    private final URI distributivo;

    /**
     * Crea el adaptador.
     *
     * @param consultas el cliente entre procesos, con su plazo
     * @param distributivo la dirección del proceso {@code distributivo}
     */
    public FirmasDesdeFirma(ConsultasEntreProcesos consultas, URI distributivo) {
        this.consultas = consultas;
        this.distributivo = distributivo;
    }

    @Override
    public Optional<FirmasDeVersion> firmas(String periodo, int version) {
        URI ruta =
                UriComponentsBuilder.fromUri(distributivo)
                        .pathSegment(
                                "interno",
                                "firma",
                                "periodos",
                                periodo,
                                "versiones",
                                String.valueOf(version),
                                "firmas")
                        .build()
                        .encode()
                        .toUri();
        return Lectura.de(
                "Firma",
                () -> consultas.obtener(ruta, Firmas.class).map(FirmasDesdeFirma::traducir));
    }

    // Firma informa el paso en turno como PENDIENTE: en una cadena vigente (ni anulada ni
    // rechazada), el primer pendiente es el que está en turno, porque se firma en orden (RF-38).
    private static FirmasDeVersion traducir(Firmas firmas) {
        boolean anulada = Objects.requireNonNull(firmas.anulada(), "anulada");
        boolean rechazada = Objects.requireNonNull(firmas.rechazada(), "rechazada");
        boolean conTurno = !anulada && !rechazada;
        List<PasoDeFirma> pasos = new ArrayList<>();
        for (Paso paso : Objects.requireNonNull(firmas.pasos(), "pasos")) {
            EstadoDelPaso estado = EstadoDelPaso.valueOf(paso.estado());
            if (estado == EstadoDelPaso.EN_TURNO) {
                throw new IllegalArgumentException("Firma no informa EN_TURNO");
            }
            if (conTurno && estado == EstadoDelPaso.PENDIENTE) {
                estado = EstadoDelPaso.EN_TURNO;
                conTurno = false;
            }
            pasos.add(
                    new PasoDeFirma(
                            Objects.requireNonNull(paso.orden(), "orden"),
                            Objects.requireNonNull(paso.rotulo(), "rotulo"),
                            Optional.ofNullable(paso.firmante()),
                            estado,
                            Optional.ofNullable(paso.firmadoEn())));
        }
        return new FirmasDeVersion(
                Objects.requireNonNull(firmas.version(), "version"), anulada, rechazada, pasos);
    }

    record Firmas(
            String periodo,
            Integer version,
            String hashContenido,
            List<Paso> pasos,
            Boolean anulada,
            Boolean rechazada) {}

    record Paso(Integer orden, String estado, String rotulo, String firmante, Instant firmadoEn) {}
}
