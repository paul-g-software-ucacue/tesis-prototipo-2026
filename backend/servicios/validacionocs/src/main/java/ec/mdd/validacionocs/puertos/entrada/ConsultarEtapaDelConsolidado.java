package ec.mdd.validacionocs.puertos.entrada;

import java.time.Instant;
import java.util.Set;

/**
 * Caso de uso: si el consolidado del distributivo todavía admite cambios, según su etapa (#215,
 * D-99). Lo usa Generación a través de su puerto requerido.
 */
public interface ConsultarEtapaDelConsolidado {

    /**
     * @param periodo el código del periodo
     * @param distributivoCreadoEn cuándo se creó el distributivo vigente
     * @return verdadero sin proceso, con el de otro distributivo, o en una etapa anterior a
     *     EN_REVISION_VRA
     */
    boolean admiteCambios(String periodo, Instant distributivoCreadoEn);

    /**
     * La etapa del distributivo, para que Generación admita las horas de una unidad solo en
     * BORRADOR_UNIDADES (F08-H02, D-125). Con el mismo bloqueo compartido que {@link
     * #admiteCambios}.
     *
     * @param periodo el código del periodo
     * @param distributivoCreadoEn cuándo se creó el distributivo vigente
     * @return el nombre de la etapa; BORRADOR_CARRERA sin proceso o con el de otro distributivo
     */
    String etapa(String periodo, Instant distributivoCreadoEn);

    /**
     * Si quien tiene esos roles puede ajustar el consolidado ahora (F11-H01, D-127). Con el mismo
     * bloqueo compartido que {@link #admiteCambios}.
     *
     * @param periodo el código del periodo
     * @param distributivoCreadoEn cuándo se creó el distributivo vigente
     * @param roles los roles de quien ajusta
     * @return la etapa, si tiene el rol de EN_REVISION_VRA y el inicio de la revisión en curso
     */
    PermisoDeAjuste revisionParaAjustar(
            String periodo, Instant distributivoCreadoEn, Set<String> roles);
}
