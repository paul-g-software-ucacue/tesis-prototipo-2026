package ec.mdd.firma.adaptadores.salida;

import ec.mdd.firma.dominio.ContenidoDelDocumento;
import ec.mdd.firma.dominio.ParcialLeido;
import ec.mdd.firma.puertos.salida.ContenidoDelParcialParaPdf;
import ec.mdd.generacion.puertos.entrada.ContenidoDeParcial;
import ec.mdd.generacion.puertos.entrada.ParcialParaElPdf;

/**
 * El contenido del parcial de una carrera por la interfaz publicada de Generación en el mismo
 * proceso (principio V, F09-H01): lo pasa a los tipos de Firma.
 */
public final class ContenidoDeParcialDesdeGeneracion implements ContenidoDelParcialParaPdf {

    private final ContenidoDeParcial generacion;

    /** Recibe la interfaz publicada de Generación. */
    public ContenidoDeParcialDesdeGeneracion(ContenidoDeParcial generacion) {
        this.generacion = generacion;
    }

    @Override
    public ParcialLeido contenido(String periodo, String carrera) {
        ParcialParaElPdf leido = generacion.contenido(periodo, carrera);
        return new ParcialLeido(
                leido.version(),
                leido.hash(),
                leido.nombreCarrera(),
                leido.paralelos(),
                horas(leido.horas()),
                leido.docentes().stream().map(ContenidoDeParcialDesdeGeneracion::docente).toList());
    }

    private static ParcialLeido.Docente docente(ParcialParaElPdf.Docente docente) {
        return new ParcialLeido.Docente(
                docente.identificacion(),
                docente.nombre(),
                docente.asignaturas().stream()
                        .map(
                                una ->
                                        new ParcialLeido.Asignatura(
                                                una.codigo(),
                                                una.nombre(),
                                                una.paralelo(),
                                                una.horas(),
                                                una.justificacion(),
                                                una.textoJustificacion()))
                        .toList(),
                docente.actividades().stream()
                        .map(
                                una ->
                                        new ParcialLeido.Actividad(
                                                una.nombre(),
                                                una.componente(),
                                                una.proyecto(),
                                                una.nombreProyecto(),
                                                una.horas()))
                        .toList(),
                horas(docente.horas()));
    }

    private static ContenidoDelDocumento.Horas horas(ParcialParaElPdf.Horas carga) {
        return new ContenidoDelDocumento.Horas(
                carga.clase(),
                carga.otrasDocencia(),
                carga.investigacion(),
                carga.vinculacion(),
                carga.gestion());
    }
}
