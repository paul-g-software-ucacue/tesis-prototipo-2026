package ec.mdd.validacionocs.puertos.salida;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Avisa cada envío de un parcial, en la transacción que lo registra (F09-H01, D-126). Después de
 * confirmar, Aprobación le pide a Firma el PDF del parcial.
 */
@FunctionalInterface
public interface AvisoDeParcialEnviado {

    /**
     * Guarda el aviso en la transacción en curso: si la transacción no confirma, no sale.
     *
     * @param aviso el envío
     */
    void avisar(ParcialEnviado aviso);

    /**
     * Un parcial enviado, con la transición registrada.
     *
     * @param envio el id de la transición ENVIO_PARCIAL
     * @param periodo el código del periodo
     * @param carrera la carrera
     * @param version la versión del distributivo
     * @param hash el hash del parcial de la transición
     * @param quien quién lo envió
     * @param momento cuándo
     */
    record ParcialEnviado(
            UUID envio,
            String periodo,
            String carrera,
            int version,
            String hash,
            String quien,
            Instant momento) {

        /** Exige los datos. */
        public ParcialEnviado {
            Objects.requireNonNull(envio, "envio");
            Objects.requireNonNull(periodo, "periodo");
            Objects.requireNonNull(carrera, "carrera");
            Objects.requireNonNull(hash, "hash");
            Objects.requireNonNull(quien, "quien");
            Objects.requireNonNull(momento, "momento");
        }
    }
}
