package ec.mdd.generacion.dominio;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Un ajuste del Vicerrector en la revisión (F11-H01, D-127): qué cambió, en qué, quién, cuándo y
 * por qué. No cambia después de guardado (principio VII).
 *
 * @param id su identificador
 * @param tipo qué cambió
 * @param carrera la carrera de la propuesta o del parcial; nula en una unidad o una justificación
 * @param unidad la unidad de la planificación (D-125); nula en una carrera o una justificación
 * @param docente el docente afectado; nulo si no es de un docente
 * @param objeto qué se ajustó: asignatura y paralelo, actividad y proyecto, o tipo y objeto de la
 *     inconsistencia
 * @param anterior lo que había; vacío si no había
 * @param nuevo lo que quedó; vacío si se quitó
 * @param motivo por qué
 * @param por quién
 * @param en cuándo
 */
public record Ajuste(
        UUID id,
        TipoDeAjuste tipo,
        String carrera,
        String unidad,
        String docente,
        Map<String, String> objeto,
        Map<String, String> anterior,
        Map<String, String> nuevo,
        MotivoDelAjuste motivo,
        String por,
        Instant en) {

    /**
     * Exige los datos y el dueño según el tipo, y copia los mapas.
     *
     * @throws IllegalArgumentException si el dueño no corresponde al tipo o falta el objeto
     */
    public Ajuste {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(tipo, "tipo");
        Objects.requireNonNull(motivo, "motivo");
        Objects.requireNonNull(por, "por");
        Objects.requireNonNull(en, "en");
        objeto = Map.copyOf(objeto);
        anterior = Map.copyOf(anterior);
        nuevo = Map.copyOf(nuevo);
        if (objeto.isEmpty()) {
            throw new IllegalArgumentException("Un ajuste dice qué se ajustó");
        }
        boolean conCarrera = carrera != null;
        boolean conUnidad = unidad != null;
        boolean conSuDueno;
        if (tipo.dePropuesta()) {
            conSuDueno = conCarrera && !conUnidad;
        } else if (tipo.deActividad()) {
            conSuDueno = conCarrera != conUnidad;
        } else {
            conSuDueno = !conCarrera && !conUnidad;
        }
        if (!conSuDueno) {
            throw new IllegalArgumentException("El dueño del ajuste no corresponde a " + tipo);
        }
    }

    /** La carrera, si el ajuste es de una. */
    public Optional<String> laCarrera() {
        return Optional.ofNullable(carrera);
    }

    /** La unidad, si el ajuste es de una. */
    public Optional<String> laUnidad() {
        return Optional.ofNullable(unidad);
    }
}
