package ec.mdd.validacionocs.adaptadores.entrada;

import ec.mdd.plataforma.errores.nucleo.CatalogoDeErrores;
import ec.mdd.plataforma.errores.nucleo.DefinicionDeCodigo;
import ec.mdd.plataforma.errores.nucleo.DetalleRespuesta;
import ec.mdd.plataforma.errores.nucleo.EntradaCatalogo;
import ec.mdd.validacionocs.dominio.ArchivoDemasiadoGrande;
import ec.mdd.validacionocs.dominio.ArchivoIlegible;
import ec.mdd.validacionocs.dominio.CarreraRepetida;
import ec.mdd.validacionocs.dominio.ConsolidadoDesactualizado;
import ec.mdd.validacionocs.dominio.DevolucionDesactivada;
import ec.mdd.validacionocs.dominio.DevolucionFueraDeLaRevision;
import ec.mdd.validacionocs.dominio.EtapaConOperacionPropia;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteAprobacion;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteDevolucion;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteEnvio;
import ec.mdd.validacionocs.dominio.EtapaNoAdmitePublicacion;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteReforma;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteResolucion;
import ec.mdd.validacionocs.dominio.EtapaNoAdmiteRevision;
import ec.mdd.validacionocs.dominio.InconsistenciasAbiertas;
import ec.mdd.validacionocs.dominio.MotivoDeReformaInvalido;
import ec.mdd.validacionocs.dominio.NumeroDeResolucionInvalido;
import ec.mdd.validacionocs.dominio.ObservacionInvalida;
import ec.mdd.validacionocs.dominio.ParcialNoEncontrado;
import ec.mdd.validacionocs.dominio.ParcialNoEnviado;
import ec.mdd.validacionocs.dominio.ParcialYaEnviado;
import ec.mdd.validacionocs.dominio.ParcialesPendientes;
import ec.mdd.validacionocs.dominio.RequiereResolucion;
import ec.mdd.validacionocs.dominio.RequiereVersionNueva;
import ec.mdd.validacionocs.dominio.ResolucionDemasiadoGrande;
import ec.mdd.validacionocs.dominio.ResolucionFueraDeRango;
import ec.mdd.validacionocs.dominio.ResolucionNoEsPdf;
import ec.mdd.validacionocs.dominio.RevisionSinDevolucion;
import ec.mdd.validacionocs.dominio.SinConsolidar;
import ec.mdd.validacionocs.dominio.SinInforme;
import ec.mdd.validacionocs.puertos.entrada.ConfiguracionInvalida;
import ec.mdd.validacionocs.puertos.entrada.PeriodoCerrado;
import ec.mdd.validacionocs.puertos.entrada.PeriodoNoEncontrado;
import ec.mdd.validacionocs.puertos.entrada.PeriodoSinPlanificacion;
import ec.mdd.validacionocs.puertos.entrada.ResolucionIlegible;
import ec.mdd.validacionocs.puertos.entrada.ResolucionNoEncontrada;
import ec.mdd.validacionocs.puertos.entrada.SinDistributivo;
import java.util.List;
import org.springframework.stereotype.Component;

/** Los errores de validacionocs (principio XIII). */
@Component
class ErroresValidacionocs implements CatalogoDeErrores {

    @Override
    public List<EntradaCatalogo> entradas() {
        return List.of(
                EntradaCatalogo.conDetalles(
                        ConfiguracionInvalida.class,
                        new DefinicionDeCodigo(
                                "VALIDACIONOCS_CONFIGURACION_INVALIDA",
                                400,
                                "Configuración con problemas",
                                "Corrige lo que se indica y vuelve a cargar el archivo."),
                        error ->
                                error.problemas().stream()
                                        .map(uno -> new DetalleRespuesta("archivo", uno))
                                        .toList()),
                EntradaCatalogo.conDetalles(
                        ArchivoIlegible.class,
                        new DefinicionDeCodigo(
                                "VALIDACIONOCS_ARCHIVO_ILEGIBLE",
                                400,
                                "Archivo no válido",
                                "No se pudo leer el archivo. Parte de la plantilla y vuelve a"
                                        + " cargarlo."),
                        error ->
                                error.linea().stream()
                                        .mapToObj(
                                                linea ->
                                                        new DetalleRespuesta(
                                                                "archivo",
                                                                "Revisa la línea " + linea + "."))
                                        .toList()),
                EntradaCatalogo.de(
                        ArchivoDemasiadoGrande.class,
                        "VALIDACIONOCS_ARCHIVO_DEMASIADO_GRANDE",
                        413,
                        "Archivo demasiado grande",
                        "El archivo pasa de 1 MB. Parte de la plantilla y vuelve a cargarlo."),
                EntradaCatalogo.de(
                        PeriodoSinPlanificacion.class,
                        "VALIDACIONOCS_PERIODO_SIN_PLANIFICACION",
                        409,
                        "Periodo en curso",
                        "La configuración solo cambia mientras el periodo está en Planificación."),
                EntradaCatalogo.de(
                        PeriodoNoEncontrado.class,
                        "VALIDACIONOCS_PERIODO_NO_ENCONTRADO",
                        404,
                        "Periodo no encontrado",
                        "El periodo no está en los ciclos académicos. Elige otro."),
                // El flujo del distributivo (F12-H02).
                EntradaCatalogo.de(
                        SinDistributivo.class,
                        "VALIDACIONOCS_SIN_DISTRIBUTIVO",
                        404,
                        "Sin distributivo",
                        "El periodo todavía no tiene distributivo. Créalo en «Preparación del"
                                + " periodo»."),
                EntradaCatalogo.de(
                        EtapaNoAdmiteEnvio.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_ENVIO",
                        409,
                        "Etapa sin envíos",
                        "El distributivo ya pasó de la propuesta de carrera: los parciales ya no"
                                + " se envían."),
                EntradaCatalogo.de(
                        ParcialYaEnviado.class,
                        "VALIDACIONOCS_PARCIAL_YA_ENVIADO",
                        409,
                        "Parcial ya enviado",
                        "Este parcial ya se envió."),
                EntradaCatalogo.de(
                        EtapaConOperacionPropia.class,
                        "VALIDACIONOCS_ETAPA_CON_OPERACION_PROPIA",
                        409,
                        "Etapa con su propia acción",
                        "Esta etapa no se avanza así: tiene su propia acción."),
                EntradaCatalogo.de(
                        ParcialNoEncontrado.class,
                        "VALIDACIONOCS_PARCIAL_NO_ENCONTRADO",
                        404,
                        "Parcial no encontrado",
                        "Esa carrera no tiene parcial en el distributivo del periodo."),
                EntradaCatalogo.de(
                        PeriodoCerrado.class,
                        "VALIDACIONOCS_PERIODO_CERRADO",
                        409,
                        "Periodo cerrado",
                        "El periodo está cerrado: el distributivo ya no cambia de etapa."),
                // Aprobar el contenido (F13-H01, D-100).
                EntradaCatalogo.de(
                        EtapaNoAdmiteAprobacion.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_APROBACION",
                        409,
                        "Etapa sin aprobación",
                        "El distributivo no está en revisión del Vicerrectorado: no se puede"
                                + " aprobar su contenido."),
                // La resolución del OCS (F15-H01, D-107).
                EntradaCatalogo.de(
                        RequiereResolucion.class,
                        "VALIDACIONOCS_REQUIERE_RESOLUCION",
                        409,
                        "Falta la resolución",
                        "Para aprobar el distributivo registra la resolución del OCS: número, fecha y"
                                + " PDF."),
                EntradaCatalogo.de(
                        EtapaNoAdmiteResolucion.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_RESOLUCION",
                        409,
                        "Etapa sin resolución",
                        "La resolución del OCS solo se registra con el distributivo en la etapa del"
                                + " OCS."),
                EntradaCatalogo.de(
                        NumeroDeResolucionInvalido.class,
                        "VALIDACIONOCS_NUMERO_DE_RESOLUCION_INVALIDO",
                        400,
                        "Número no válido",
                        "Escribe el número de la resolución, de hasta 60 caracteres."),
                EntradaCatalogo.de(
                        ResolucionFueraDeRango.class,
                        "VALIDACIONOCS_FECHA_DE_RESOLUCION_FUERA_DE_RANGO",
                        400,
                        "Fecha fuera de rango",
                        "La fecha de la resolución va desde el día en que el distributivo llegó al OCS"
                                + " hasta hoy."),
                EntradaCatalogo.de(
                        ResolucionNoEsPdf.class,
                        "VALIDACIONOCS_RESOLUCION_NO_ES_PDF",
                        400,
                        "El archivo no es un PDF",
                        "Adjunta la resolución en PDF."),
                EntradaCatalogo.de(
                        ResolucionDemasiadoGrande.class,
                        "VALIDACIONOCS_RESOLUCION_DEMASIADO_GRANDE",
                        413,
                        "Resolución demasiado grande",
                        "La resolución pasa de 10 MB. Reduce su tamaño y vuelve a adjuntarla."),
                EntradaCatalogo.de(
                        ResolucionNoEncontrada.class,
                        "VALIDACIONOCS_RESOLUCION_NO_ENCONTRADA",
                        404,
                        "Sin resolución",
                        "Este periodo todavía no tiene resolución del OCS."),
                EntradaCatalogo.de(
                        ResolucionIlegible.class,
                        "VALIDACIONOCS_RESOLUCION_ILEGIBLE",
                        500,
                        "Resolución no disponible",
                        "No se pudo leer el PDF guardado de la resolución. Avisa al administrador."),
                // Publicar fuera de APROBADO (F18-H01, D-111).
                EntradaCatalogo.de(
                        EtapaNoAdmitePublicacion.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_PUBLICACION",
                        409,
                        "Etapa sin publicación",
                        "El distributivo solo se publica cuando está aprobado."),
                // Iniciar una reforma fuera de PUBLICADO, o con un motivo inválido (F18-H02,
                // D-113).
                EntradaCatalogo.de(
                        EtapaNoAdmiteReforma.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_REFORMA",
                        409,
                        "Etapa sin reforma",
                        "Solo se reforma un distributivo publicado."),
                // Devolver desde la revisión fuera de EN_REVISION_VRA o sin que la configuración lo
                // admita (F11-H02, D-129).
                EntradaCatalogo.de(
                        DevolucionFueraDeLaRevision.class,
                        "VALIDACIONOCS_DEVOLUCION_FUERA_DE_LA_REVISION",
                        409,
                        "Fuera de la revisión",
                        "El distributivo no está en revisión del Vicerrectorado: no se puede devolver"
                                + " desde ahí. Recarga el estado del flujo."),
                EntradaCatalogo.de(
                        RevisionSinDevolucion.class,
                        "VALIDACIONOCS_REVISION_SIN_DEVOLUCION",
                        409,
                        "Devolución desactivada",
                        "La configuración del flujo de este distributivo no admite devolver desde la"
                                + " revisión a la consolidación."),
                EntradaCatalogo.de(
                        MotivoDeReformaInvalido.class,
                        "VALIDACIONOCS_MOTIVO_DE_REFORMA_INVALIDO",
                        400,
                        "Motivo no válido",
                        "El motivo de la reforma tiene de 10 a 500 caracteres."),
                // Volver a congelar después de un rechazo en firma (F14-H04, D-105).
                EntradaCatalogo.de(
                        RequiereVersionNueva.class,
                        "VALIDACIONOCS_REQUIERE_VERSION_NUEVA",
                        409,
                        "Hace falta una versión nueva",
                        "El documento se rechazó en firma. Para aprobarlo otra vez hace falta una"
                                + " versión nueva del distributivo."),
                // El envío a revisión (F10-H03, D-97), en el orden en que se comprueban.
                EntradaCatalogo.de(
                        EtapaNoAdmiteRevision.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_REVISION",
                        409,
                        "Etapa sin envío a revisión",
                        "Solo se envía a revisión desde la consolidación."),
                EntradaCatalogo.de(
                        ParcialesPendientes.class,
                        "VALIDACIONOCS_PARCIALES_PENDIENTES",
                        409,
                        "Parciales sin enviar",
                        "Hay parciales sin enviar: su carrera tiene que enviarlos antes de la"
                                + " revisión."),
                EntradaCatalogo.de(
                        SinConsolidar.class,
                        "VALIDACIONOCS_SIN_CONSOLIDAR",
                        409,
                        "Sin consolidar",
                        "Consolida el periodo antes de enviarlo a revisión."),
                EntradaCatalogo.de(
                        ConsolidadoDesactualizado.class,
                        "VALIDACIONOCS_CONSOLIDADO_DESACTUALIZADO",
                        409,
                        "Consolidado desactualizado",
                        "Algo cambió después de consolidar. Consolida otra vez antes de enviarlo"
                                + " a revisión."),
                EntradaCatalogo.de(
                        SinInforme.class,
                        "VALIDACIONOCS_SIN_INFORME",
                        409,
                        "Sin informe sustentado",
                        "Adjunta el informe sustentado antes de enviarlo a revisión."),
                EntradaCatalogo.conDetalles(
                        InconsistenciasAbiertas.class,
                        new DefinicionDeCodigo(
                                "VALIDACIONOCS_INCONSISTENCIAS_ABIERTAS",
                                409,
                                "Inconsistencias abiertas",
                                "Quedan inconsistencias abiertas. Corrige las duras y justifica las"
                                        + " blandas en el panel de inconsistencias."),
                        error ->
                                List.of(
                                        new DetalleRespuesta(
                                                "inconsistencias", cuantasQuedan(error)))),
                // La devolución (F12-H05, D-98), en el orden en que se comprueban.
                EntradaCatalogo.de(
                        EtapaNoAdmiteDevolucion.class,
                        "VALIDACIONOCS_ETAPA_NO_ADMITE_DEVOLUCION",
                        409,
                        "Etapa sin devolución",
                        "Solo se devuelven parciales desde la consolidación."),
                EntradaCatalogo.de(
                        DevolucionDesactivada.class,
                        "VALIDACIONOCS_DEVOLUCION_DESACTIVADA",
                        409,
                        "Devolución desactivada",
                        "La configuración del flujo de este distributivo no admite devolver desde la"
                                + " consolidación."),
                EntradaCatalogo.conDetalles(
                        CarreraRepetida.class,
                        new DefinicionDeCodigo(
                                "VALIDACIONOCS_CARRERA_REPETIDA",
                                400,
                                "Carrera repetida",
                                "Una carrera está más de una vez en la devolución. Déjala una sola"
                                        + " vez."),
                        error ->
                                List.of(
                                        new DetalleRespuesta(
                                                "carrera",
                                                error.carrera() + " está más de una vez."))),
                EntradaCatalogo.conDetalles(
                        ObservacionInvalida.class,
                        new DefinicionDeCodigo(
                                "VALIDACIONOCS_OBSERVACION_INVALIDA",
                                400,
                                "Observación no válida",
                                "La observación de una devolución tiene de 10 a 500"
                                        + " caracteres."),
                        // F11-H02: la devolución desde la revisión no nombra carrera.
                        error ->
                                List.of(
                                        error.carrera()
                                                .map(
                                                        carrera ->
                                                                new DetalleRespuesta(
                                                                        "carrera",
                                                                        "Revisa la observación de "
                                                                                + carrera
                                                                                + ": de 10 a 500"
                                                                                + " caracteres."))
                                                .orElseGet(
                                                        () ->
                                                                new DetalleRespuesta(
                                                                        "observacion",
                                                                        "Escribe qué hay que"
                                                                                + " corregir, de 10"
                                                                                + " a 500"
                                                                                + " caracteres.")))),
                EntradaCatalogo.conDetalles(
                        ParcialNoEnviado.class,
                        new DefinicionDeCodigo(
                                "VALIDACIONOCS_PARCIAL_NO_ENVIADO",
                                409,
                                "Parcial sin enviar",
                                "Solo se devuelve un parcial enviado. Quita esa carrera de la"
                                        + " devolución."),
                        error ->
                                List.of(
                                        new DetalleRespuesta(
                                                "carrera",
                                                "El parcial de "
                                                        + error.carrera()
                                                        + " no está enviado."))));
    }

    // «Quedan 3: 2 duras y 1 blanda sin justificar.», con el singular cuando es una.
    private static String cuantasQuedan(InconsistenciasAbiertas error) {
        return (error.total() == 1 ? "Queda " : "Quedan ")
                + error.total()
                + ": "
                + error.duras()
                + (error.duras() == 1 ? " dura y " : " duras y ")
                + error.blandas()
                + (error.blandas() == 1 ? " blanda" : " blandas")
                + " sin justificar.";
    }
}
