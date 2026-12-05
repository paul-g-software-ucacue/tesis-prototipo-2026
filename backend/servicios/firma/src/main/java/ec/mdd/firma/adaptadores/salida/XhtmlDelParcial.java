package ec.mdd.firma.adaptadores.salida;

import static ec.mdd.firma.adaptadores.salida.GeneradorPdfa.celdasDeHoras;
import static ec.mdd.firma.adaptadores.salida.GeneradorPdfa.encabezadoDeHoras;
import static ec.mdd.firma.adaptadores.salida.GeneradorPdfa.escapar;
import static ec.mdd.firma.adaptadores.salida.GeneradorPdfa.numero;

import ec.mdd.firma.dominio.ContenidoDelPdfDelParcial;
import ec.mdd.firma.dominio.EnvioDelParcial;
import ec.mdd.firma.dominio.ParcialLeido;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * El XHTML del PDF del parcial (F09-H01, D-126), con cada texto escapado y el mismo estilo que el
 * documento firmable:
 *
 * <ul>
 *   <li>el encabezado con el periodo, la carrera, la versión, quién envió y cuándo (FR-003);
 *   <li>el aviso de que es el parcial aprobado en el sistema y sin firma (FR-005, D-19);
 *   <li>el resumen de la carrera y el detalle por docente, con las justificaciones (FR-002);
 *   <li>el pie de cada página con la versión, el hash del parcial y la página (FR-004).
 * </ul>
 */
final class XhtmlDelParcial {

    /** El aviso de que el PDF no es un documento firmable. */
    static final String AVISO =
            "Parcial de la carrera, aprobado en el sistema. No lleva firma (D-19).";

    /** El zona horaria en la que se muestra el momento del envío. */
    static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    private static final DateTimeFormatter MOMENTO =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, HH:mm", Locale.forLanguageTag("es"))
                    .withZone(ZONA);

    private static final Map<String, String> JUSTIFICACIONES =
            Map.of(
                    "AFINIDAD", "Afinidad",
                    "DISPONIBILIDAD", "Disponibilidad (tronco común)",
                    "EXCEPCION", "Excepción");

    // El contador de páginas del pie: OpenHTMLtoPDF lo resuelve en el elemento repetido.
    private static final String ESTILO_DEL_PIE =
            """
            .numeracion::after { content: "Página " counter(page) " de " counter(pages); }
            .aviso { border: 0.5pt solid #555; padding: 2mm; margin: 2mm 0 4mm 0; }
            """;

    private XhtmlDelParcial() {}

    /** El XHTML del PDF de un envío. */
    static String de(ContenidoDelPdfDelParcial contenido) {
        EnvioDelParcial envio = contenido.envio();
        ParcialLeido parcial = contenido.parcial();
        String carrera = parcial.nombreCarrera() + " (" + envio.carrera() + ")";
        StringBuilder html = new StringBuilder(64 * 1024);
        html.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
                .append("<html xmlns=\"http://www.w3.org/1999/xhtml\" lang=\"es\"><head>")
                .append("<meta charset=\"UTF-8\"/>")
                .append("<title>Parcial de ")
                .append(escapar(carrera))
                .append(" del periodo ")
                .append(escapar(envio.periodo()))
                .append("</title><style>")
                .append(GeneradorPdfa.ESTILO)
                .append(ESTILO_DEL_PIE)
                .append("</style></head><body>");
        html.append("<div id=\"pie\">")
                .append(escapar(envio.periodo()))
                .append(" · ")
                .append(escapar(envio.carrera()))
                .append(" · Versión ")
                .append(envio.version())
                .append(" · Hash del parcial ")
                .append(escapar(envio.hashParcial()))
                .append(" · <span class=\"numeracion\"></span></div>");
        html.append("<h1>Parcial de ")
                .append(escapar(carrera))
                .append("</h1><p>Periodo ")
                .append(escapar(envio.periodo()))
                .append(" · versión ")
                .append(envio.version())
                .append(" del distributivo.</p><p>Enviado por ")
                .append(escapar(envio.enviadoPor()))
                .append(" el ")
                .append(escapar(MOMENTO.format(envio.enviadoEn())))
                .append(".</p><p class=\"aviso\">")
                .append(escapar(AVISO))
                .append("</p>");
        resumen(html, parcial);
        docentes(html, parcial);
        html.append("</body></html>");
        return html.toString();
    }

    private static void resumen(StringBuilder html, ParcialLeido parcial) {
        html.append("<h2>Resumen de la carrera</h2><table><thead><tr>")
                .append("<th class=\"n\">Docentes</th><th class=\"n\">Paralelos</th>");
        encabezadoDeHoras(html);
        html.append("</tr></thead><tbody><tr><td class=\"n\">")
                .append(parcial.docentes().size())
                .append("</td><td class=\"n\">")
                .append(parcial.paralelos())
                .append("</td>");
        celdasDeHoras(html, parcial.horas());
        html.append("</tr></tbody></table>");
    }

    private static void docentes(StringBuilder html, ParcialLeido parcial) {
        html.append("<h2>Detalle por docente</h2>");
        if (parcial.docentes().isEmpty()) {
            html.append("<p>El parcial no tiene asignaciones.</p>");
            return;
        }
        for (ParcialLeido.Docente docente : parcial.docentes()) {
            html.append("<div class=\"docente\"><h3>")
                    .append(escapar(docente.nombre()))
                    .append(" · ")
                    .append(escapar(docente.identificacion()))
                    .append("</h3>");
            asignaturas(html, docente);
            actividades(html, docente);
            html.append("<table><thead><tr>");
            encabezadoDeHoras(html);
            html.append("</tr></thead><tbody><tr>");
            celdasDeHoras(html, docente.horas());
            html.append("</tr></tbody></table></div>");
        }
    }

    private static void asignaturas(StringBuilder html, ParcialLeido.Docente docente) {
        if (docente.asignaturas().isEmpty()) {
            return;
        }
        html.append("<table><thead><tr><th>Asignatura</th><th>Paralelo</th>")
                .append("<th>Justificación</th><th class=\"n\">Horas</th></tr></thead><tbody>");
        for (ParcialLeido.Asignatura asignatura : docente.asignaturas()) {
            String justificacion =
                    JUSTIFICACIONES.getOrDefault(
                            asignatura.justificacion(), asignatura.justificacion());
            if (asignatura.textoJustificacion() != null) {
                justificacion += ": " + asignatura.textoJustificacion();
            }
            html.append("<tr><td>")
                    .append(escapar(asignatura.codigo()))
                    .append(" · ")
                    .append(escapar(asignatura.nombre()))
                    .append("</td><td>")
                    .append(escapar(asignatura.paralelo()))
                    .append("</td><td>")
                    .append(escapar(justificacion))
                    .append("</td><td class=\"n\">")
                    .append(numero(asignatura.horas()))
                    .append("</td></tr>");
        }
        html.append("</tbody></table>");
    }

    private static void actividades(StringBuilder html, ParcialLeido.Docente docente) {
        if (docente.actividades().isEmpty()) {
            return;
        }
        html.append("<table><thead><tr><th>Actividad</th><th>Componente</th><th>Proyecto</th>")
                .append("<th class=\"n\">Horas</th></tr></thead><tbody>");
        for (ParcialLeido.Actividad actividad : docente.actividades()) {
            String proyecto =
                    actividad.proyecto() == null
                            ? "—"
                            : actividad.proyecto()
                                    + (actividad.nombreProyecto() == null
                                            ? ""
                                            : " · " + actividad.nombreProyecto());
            html.append("<tr><td>")
                    .append(escapar(actividad.nombre()))
                    .append("</td><td>")
                    .append(
                            escapar(
                                    GeneradorPdfa.COMPONENTES.getOrDefault(
                                            actividad.componente(), actividad.componente())))
                    .append("</td><td>")
                    .append(escapar(proyecto))
                    .append("</td><td class=\"n\">")
                    .append(numero(actividad.horas()))
                    .append("</td></tr>");
        }
        html.append("</tbody></table>");
    }
}
