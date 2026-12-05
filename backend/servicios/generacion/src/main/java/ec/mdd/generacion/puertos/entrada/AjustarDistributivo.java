package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.EntradaDelPanel;
import ec.mdd.generacion.dominio.TipoDeInconsistencia;
import java.math.BigDecimal;

/**
 * Caso de uso: el ajuste del Vicerrector en la revisión (F11-H01, D-127). Cada ajuste pasa por las
 * mismas reglas que el trabajo de las carreras, lleva un motivo y queda registrado. El primer
 * ajuste de cada revisión crea una versión nueva; los demás van a ella.
 *
 * <p>Además de las excepciones de la operación de la carrera, cada escritura lanza {@code
 * MotivoInvalido} con un motivo de otro largo, {@link FueraDeLaRevision} fuera de EN_REVISION_VRA y
 * {@link AjusteDeOtroRol} sin el rol de la etapa.
 */
public interface AjustarDistributivo {

    /** Propone o cambia el docente de una asignatura-paralelo; {@code texto} es el de RN-19. */
    Ajustado<ResultadoDePropuesta> proponer(
            SolicitudDeAjuste ajuste,
            String asignatura,
            String paralelo,
            String docente,
            String texto);

    /** Quita la propuesta de una asignatura-paralelo. */
    AjusteHecho quitarPropuesta(SolicitudDeAjuste ajuste, String asignatura, String paralelo);

    /** Asigna o cambia una actividad del parcial de una carrera. */
    Ajustado<ActividadGuardada> asignarActividad(
            SolicitudDeAjuste ajuste,
            String carrera,
            String docente,
            String actividad,
            BigDecimal horas,
            String proyecto);

    /** Quita una actividad del parcial de una carrera. */
    AjusteHecho quitarActividad(
            SolicitudDeAjuste ajuste,
            String carrera,
            String docente,
            String actividad,
            String proyecto);

    /** Confirma o cambia las horas de un participante en la planificación de una unidad. */
    Ajustado<ActividadGuardada> confirmarHorasDeUnidad(
            SolicitudDeAjuste ajuste,
            String unidad,
            String docente,
            String actividad,
            BigDecimal horas,
            String proyecto);

    /** Quita las horas de un participante en la planificación de una unidad. */
    AjusteHecho quitarHorasDeUnidad(
            SolicitudDeAjuste ajuste,
            String unidad,
            String docente,
            String actividad,
            String proyecto);

    /** Justifica una blanda abierta del panel: el motivo es también el texto. */
    Ajustado<EntradaDelPanel> justificar(
            SolicitudDeAjuste ajuste, TipoDeInconsistencia tipo, String objeto);

    /**
     * La versión vigente y sus ajustes.
     *
     * @throws SinDistributivo si el periodo no tiene distributivo
     */
    AjustesDeLaVersion ajustes(String periodo);
}
