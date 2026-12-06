package ec.mdd.dashboard.dominio;

/** Las secciones del recorrido que pueden quedar sin cargar si su dueño no responde (D-132). */
public enum SeccionDelRecorrido {
    /** Los tramos y los eventos, de Aprobación. */
    RECORRIDO,
    /** Las firmas de cada versión, de Firma. */
    FIRMAS
}
