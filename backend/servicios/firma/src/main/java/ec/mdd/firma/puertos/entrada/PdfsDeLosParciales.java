package ec.mdd.firma.puertos.entrada;

import java.util.List;
import java.util.UUID;

/** Los PDF de los envíos del parcial: la lista, la descarga y el reintento (F09-H01, D-126). */
public interface PdfsDeLosParciales {

    /**
     * Los envíos del periodo con su PDF, por carrera y del más reciente al más viejo. Solo las
     * carreras que alcanza quien pide. No deja entrada en la bitácora.
     */
    List<EstadoDelPdfDelParcial> consultar(String periodo, QuienPideElPdf quien);

    /**
     * El PDF de un envío, con su SHA-256 comprobado. No deja entrada en la bitácora.
     *
     * @throws ec.mdd.firma.dominio.EnvioSinPdf si el envío no es del periodo o no tiene el PDF
     * @throws ec.mdd.firma.dominio.PdfDeOtraCarrera si quien pide no alcanza su carrera
     * @throws ec.mdd.firma.dominio.ArchivoNoDisponible si el archivo falta o no es el registrado
     */
    ArchivoDelPdfDelParcial archivo(String periodo, UUID envio, QuienPideElPdf quien);

    /**
     * «Generar el PDF» de un envío: genera solo con FALLIDA, en la misma petición; si no, devuelve
     * el estado.
     *
     * @throws ec.mdd.firma.dominio.EnvioSinPdf si el envío no es del periodo o no tiene generación
     * @throws ec.mdd.firma.dominio.PdfDeOtraCarrera si quien pide no aprueba su carrera
     * @throws ec.mdd.firma.dominio.GeneracionFallida si vuelve a fallar
     * @throws ec.mdd.firma.dominio.ParcialCambiado si el parcial ya no es el del envío
     */
    EstadoDelPdfDelParcial generar(String periodo, UUID envio, QuienPideElPdf quien);
}
