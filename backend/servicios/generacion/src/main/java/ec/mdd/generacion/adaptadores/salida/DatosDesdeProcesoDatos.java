package ec.mdd.generacion.adaptadores.salida;

import ec.mdd.generacion.dominio.ActividadDelCatalogo;
import ec.mdd.generacion.dominio.AsignaturaOfertada;
import ec.mdd.generacion.dominio.AsignaturaParalelo;
import ec.mdd.generacion.dominio.CargoVigente;
import ec.mdd.generacion.dominio.Dedicacion;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.ElementoDeFormacion;
import ec.mdd.generacion.dominio.FormacionDelDocente;
import ec.mdd.generacion.dominio.MetaDeProporcion;
import ec.mdd.generacion.dominio.PeriodoListo;
import ec.mdd.generacion.dominio.PesosAfinidad;
import ec.mdd.generacion.dominio.PesosDelPeriodo;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.ReglasDelPanel;
import ec.mdd.generacion.dominio.ReglasDelPeriodo;
import ec.mdd.generacion.dominio.TipoDeIdentificacion;
import ec.mdd.generacion.dominio.TituloDeTercerNivel;
import ec.mdd.generacion.puertos.salida.DatosParaActividades;
import ec.mdd.generacion.puertos.salida.DatosParaAfinidad;
import ec.mdd.generacion.puertos.salida.DatosParaElDocumento;
import ec.mdd.generacion.puertos.salida.DatosParaElPanel;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.math.BigDecimal;
import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Pide a Académico, Normativa y Docentes, en el proceso {@code datos}, lo que hace falta para la
 * afinidad y la sugerencia, por sus rutas internas (ADR-023). Sus respuestas se leen con tipos
 * propios de este adaptador: Generación no comparte tipos con sus dueños (principio V).
 */
public final class DatosDesdeProcesoDatos
        implements DatosParaAfinidad,
                DatosParaSugerencia,
                DatosParaActividades,
                DatosParaElPanel,
                DatosParaElDocumento {

    private final ConsultasEntreProcesos consultas;
    private final URI base;

    /**
     * @param consultas el cliente entre procesos
     * @param base la URL del proceso {@code datos}
     */
    public DatosDesdeProcesoDatos(ConsultasEntreProcesos consultas, URI base) {
        this.consultas = consultas;
        this.base = base;
    }

    @Override
    public Optional<List<AsignaturaOfertada>> asignaturasOfertadas(
            String periodo, Optional<String> carrera) {
        URI ofertadas =
                UriComponentsBuilder.fromUri(
                                ruta("academico", "periodos", periodo, "asignaturas-ofertadas"))
                        .queryParamIfPresent("carrera", carrera)
                        .build(true)
                        .toUri();
        return consultas.obtener(ofertadas, AsignaturaOfertada[].class).map(List::of);
    }

    @Override
    public Optional<PesosDelPeriodo> pesos(String periodo) {
        return consultas
                .obtener(ruta("normativa", "periodos", periodo, "pesos-de-afinidad"), Pesos.class)
                .map(Pesos::delPeriodo);
    }

    @Override
    public Optional<FormacionDelDocente> formacion(String identificacion) {
        return consultas
                .obtener(ruta("docentes", identificacion, "formacion"), Formacion.class)
                .map(Formacion::delDocente);
    }

    @Override
    public Optional<AsignaturaParalelo> paralelo(
            String periodo, String asignatura, String paralelo) {
        return consultas
                .obtener(
                        ruta("academico", "periodos", periodo, "oferta", asignatura, paralelo),
                        Paralelo.class)
                .map(Paralelo::deLaOferta);
    }

    @Override
    public List<DocenteActivo> docentesActivos() {
        return consultas
                .obtener(ruta("docentes", "activos"), Activo[].class)
                .map(activos -> Arrays.stream(activos).map(Activo::docente).toList())
                .orElseThrow(
                        () ->
                                new IllegalStateException(
                                        "Docentes no publica sus docentes activos"));
    }

    @Override
    public Optional<List<AsignaturaParalelo>> ofertaDelPeriodo(String periodo) {
        return consultas
                .obtener(ruta("academico", "periodos", periodo, "oferta"), Paralelo[].class)
                .map(paralelos -> Arrays.stream(paralelos).map(Paralelo::deLaOferta).toList());
    }

    @Override
    public Optional<PeriodoListo> periodoListo(String periodo) {
        return consultas.obtener(
                ruta("cargas", "periodos", periodo, "preparacion"), PeriodoListo.class);
    }

    @Override
    public Optional<List<ActividadDelCatalogo>> catalogo(String periodo) {
        return consultas
                .obtener(ruta("normativa", "periodos", periodo, "actividades"), Catalogo.class)
                .map(Catalogo::actividades);
    }

    @Override
    public Optional<ReglasDelPeriodo> reglas(String periodo) {
        return consultas.obtener(
                ruta("normativa", "periodos", periodo, "reglas-de-asignacion"),
                ReglasDelPeriodo.class);
    }

    @Override
    public Map<String, List<String>> docentesConProyecto(String periodo) {
        URI conProyecto =
                UriComponentsBuilder.fromUri(ruta("docentes", "con-proyecto"))
                        .queryParam("periodo", periodo)
                        .build(true)
                        .toUri();
        return consultas
                .obtener(conProyecto, ConProyecto[].class)
                .map(List::of)
                .orElse(List.of())
                .stream()
                .collect(Collectors.toMap(ConProyecto::docente, ConProyecto::tipos));
    }

    @Override
    public Optional<MetaDeProporcion> meta(String periodo) {
        return consultas.obtener(
                ruta("normativa", "periodos", periodo, "proporcion"), MetaDeProporcion.class);
    }

    @Override
    public Optional<ProyectosYCargosDelDocente> proyectosYCargos(String docente, String periodo) {
        URI delDocente =
                UriComponentsBuilder.fromUri(ruta("docentes", docente, "proyectos-y-cargos"))
                        .queryParam("periodo", periodo)
                        .build(true)
                        .toUri();
        return consultas.obtener(delDocente, ProyectosYCargosDelDocente.class);
    }

    @Override
    public Optional<ReglasDelPanel> reglasDelPanel(String periodo) {
        return consultas.obtener(
                ruta("normativa", "periodos", periodo, "reglas-del-panel"), ReglasDelPanel.class);
    }

    @Override
    public List<CargoVigente> cargosVigentes() {
        return consultas
                .obtener(ruta("docentes", "cargos-vigentes"), CargoVigente[].class)
                .map(List::of)
                .orElseThrow(
                        () -> new IllegalStateException("Docentes no publica los cargos vigentes"));
    }

    @Override
    public Map<String, String> nombresDeCarreras() {
        return consultas
                .obtener(ruta("academico", "carreras"), NombreDeCarrera[].class)
                .map(List::of)
                .orElseThrow(() -> new IllegalStateException("Académico no publica las carreras"))
                .stream()
                .collect(
                        java.util.stream.Collectors.toMap(
                                NombreDeCarrera::codigo, NombreDeCarrera::nombre, (a, b) -> a));
    }

    private record NombreDeCarrera(String codigo, String nombre) {}

    private URI ruta(String... segmentos) {
        return UriComponentsBuilder.fromUri(base)
                .pathSegment("interno")
                .pathSegment(segmentos)
                .build()
                .encode()
                .toUri();
    }

    private record Catalogo(String periodo, int version, List<ActividadDelCatalogo> actividades) {}

    private record Paralelo(
            String asignatura,
            String nombre,
            String carrera,
            String paralelo,
            String campoAmplio,
            String campoEspecifico,
            boolean troncoComun,
            BigDecimal horasSemanales,
            BigDecimal horasDeLaAsignatura,
            String estado,
            boolean periodoCerrado) {

        AsignaturaParalelo deLaOferta() {
            return new AsignaturaParalelo(
                    new AsignaturaOfertada(asignatura, nombre, campoAmplio, campoEspecifico),
                    paralelo,
                    carrera,
                    horasSemanales,
                    horasDeLaAsignatura,
                    troncoComun,
                    "RETIRADA".equals(estado),
                    periodoCerrado);
        }
    }

    private record Activo(
            TipoDeIdentificacion tipoIdentificacion,
            String identificacion,
            String nombre,
            Dedicacion dedicacion,
            int horasContratadas,
            String carreraBase,
            Formacion formacion) {

        DocenteActivo docente() {
            return new DocenteActivo(
                    tipoIdentificacion,
                    identificacion,
                    nombre,
                    dedicacion,
                    horasContratadas,
                    carreraBase,
                    formacion.delDocente());
        }
    }

    private record ConProyecto(String docente, List<String> tipos) {}

    private record Pesos(int version, ValoresDePesos pesos, BigDecimal minimoAfinidad) {

        PesosDelPeriodo delPeriodo() {
            return new PesosDelPeriodo(version, pesos.afinidad(), minimoAfinidad);
        }
    }

    private record ValoresDePesos(
            BigDecimal cuartoNivelCampoEspecifico,
            BigDecimal cuartoNivelCampoAmplio,
            BigDecimal tercerNivelCampoEspecifico,
            BigDecimal tercerNivelCampoAmplio,
            BigDecimal experienciaRelacionada,
            BigDecimal cursoRelacionado,
            BigDecimal topeCursos) {

        PesosAfinidad afinidad() {
            return new PesosAfinidad(
                    cuartoNivelCampoEspecifico,
                    cuartoNivelCampoAmplio,
                    tercerNivelCampoEspecifico,
                    tercerNivelCampoAmplio,
                    experienciaRelacionada,
                    cursoRelacionado,
                    topeCursos);
        }
    }

    private record Formacion(
            TituloDeTercerNivel tercerNivel,
            List<ElementoDeFormacion> cuartoNivel,
            List<ElementoDeFormacion> experiencia,
            List<ElementoDeFormacion> cursos) {

        FormacionDelDocente delDocente() {
            return new FormacionDelDocente(tercerNivel, cuartoNivel, experiencia, cursos);
        }
    }
}
