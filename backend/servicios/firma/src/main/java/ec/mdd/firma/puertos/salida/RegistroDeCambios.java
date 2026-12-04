package ec.mdd.firma.puertos.salida;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** Los cambios de Firma para la bitácora (F17-H01, F13-H02, ADR-018). */
@FunctionalInterface
public interface RegistroDeCambios {

    /** Publica el cambio en la transacción en curso. */
    void registrar(CambioDeFirma cambio);

    /**
     * Un cambio de Firma.
     *
     * @param momento cuándo
     * @param usuario quién: {@code sistema}, quien pidió el reintento o quien subió la firma
     * @param accion qué
     * @param detalle sobre qué: el periodo, la versión y los hashes
     * @param nuevo cómo queda
     */
    record CambioDeFirma(
            Instant momento,
            String usuario,
            String accion,
            Map<String, Object> detalle,
            Map<String, Object> nuevo) {

        /** El documento firmable generado (F13-H02). */
        public static final String DOCUMENTO_FIRMABLE_GENERADO = "DOCUMENTO_FIRMABLE_GENERADO";

        /** Una subida del firmante en turno aceptada: la firma del paso (F14-H02). */
        public static final String FIRMA_ACEPTADA = "FIRMA_ACEPTADA";

        /** Una subida del firmante en turno rechazada, con sus comprobaciones (F14-H02). */
        public static final String FIRMA_RECHAZADA = "FIRMA_RECHAZADA";

        /** El firmante en turno rechazó en firma, con su observación (F14-H04, D-105). */
        public static final String RECHAZO_EN_FIRMA = "RECHAZO_EN_FIRMA";

        /** Las firmas de un documento anuladas por orden de Aprobación (F12-H04, D-106). */
        public static final String FIRMAS_ANULADAS = "FIRMAS_ANULADAS";

        /** El PDF de un envío del parcial generado (F09-H01, D-126). */
        public static final String PDF_DEL_PARCIAL_GENERADO = "PDF_DEL_PARCIAL_GENERADO";

        /** Exige todo y copia los mapas. */
        public CambioDeFirma {
            Objects.requireNonNull(momento, "momento");
            Objects.requireNonNull(usuario, "usuario");
            Objects.requireNonNull(accion, "accion");
            detalle = Map.copyOf(detalle);
            nuevo = Map.copyOf(nuevo);
        }
    }
}
