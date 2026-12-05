package ec.mdd.firma.puertos.salida;

import ec.mdd.firma.dominio.ParcialLeido;

/**
 * El contenido actual del parcial de una carrera, de Generación (F09-H01, D-126). Puede llamar a
 * Datos (D-83): no se usa dentro de una transacción.
 */
@FunctionalInterface
public interface ContenidoDelParcialParaPdf {

    /** El parcial de la carrera en la versión vigente. */
    ParcialLeido contenido(String periodo, String carrera);
}
