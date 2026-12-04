package ec.mdd.generacion.puertos.entrada;

import ec.mdd.generacion.dominio.HorasDelProyectoExcedidas;
import ec.mdd.generacion.dominio.ProyectoNoValido;

/**
 * Caso de uso: el Gestor de investigación o de vinculación confirma, corrige o quita las horas de
 * los participantes de los proyectos de su unidad, en la planificación de la unidad (F08-H02,
 * D-125). Refleja {@code confirmarHorasDeUnidad} y {@code quitarHorasDeUnidad}.
 */
public interface ConfirmarHorasDeUnidad {

    /**
     * Confirma las horas; reemplaza las que tenga el mismo docente, actividad y proyecto.
     *
     * @return la confirmación guardada
     * @throws OtraUnidad si la unidad no es la propia
     * @throws FueraDeLaEtapaDeUnidades si el distributivo no está en BORRADOR_UNIDADES
     * @throws ProyectoNoValido si el proyecto no es de la unidad, del docente o del tipo de la
     *     actividad
     * @throws HorasDelProyectoExcedidas si pasan las horas aprobadas del participante
     * @throws HorasExcedidas si viola una regla dura
     */
    ActividadGuardada confirmar(SolicitudDeConfirmacion solicitud);

    /**
     * Quita una confirmación.
     *
     * @throws ActividadNoEncontrada si no existe
     * @throws FueraDeLaEtapaDeUnidades si el distributivo no está en BORRADOR_UNIDADES
     */
    void quitar(ConfirmacionQuitada quitada);
}
