package ec.mdd.generacion.puertos.entrada;

/**
 * El contenido del parcial de una carrera en la versión vigente, para su PDF (F09-H01, D-126). Solo
 * lee, y puede llamar a Datos (D-83): no se usa dentro de una transacción.
 */
public interface ContenidoDeParcial {

    /**
     * @param periodo el código del periodo
     * @param carrera el código de la carrera
     * @return la versión, el hash del parcial, el resumen y cada docente con sus asignaciones
     * @throws DistributivoNoEncontrado si el periodo no tiene distributivo
     * @throws PeriodoNoEncontrado si Académico no tiene la oferta del periodo
     */
    ParcialParaElPdf contenido(String periodo, String carrera);
}
