package ec.mdd.dashboard.puertos.salida;

import ec.mdd.dashboard.dominio.FirmasDelPeriodo;

/** El documento firmable del periodo y su cadena, de Firma (D-130). */
public interface DocumentoDelPeriodo {

    /**
     * @param periodo el código del periodo
     * @return el documento y su cadena; SIN_GENERAR sin versión si Aprobación todavía no lo pidió
     * @throws FuenteNoDisponible si Firma no lo puede dar
     */
    FirmasDelPeriodo documento(String periodo);
}
