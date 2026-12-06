package ec.mdd.generacion.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * La carga de cada docente para el tablero (D-134): la clase en la carrera de cada asignatura, las
 * actividades no lectivas en su carrera base, y su límite con lo que le falta o le sobra, igual que
 * en sus totales (RF-27, D-75).
 */
class CargaDocenteDelPeriodoTest {

    private static final Instant MOMENTO = Instant.parse("2026-12-06T15:00:00Z");
    private static final ReglasDelPeriodo REGLAS =
            new ReglasDelPeriodo(new BigDecimal("40"), new BigDecimal("16"), Severidad.BLANDA);
    private static final List<AsignaturaParalelo> OFERTA =
            List.of(
                    paralelo("POO", "TDS", "6", false),
                    paralelo("BD", "TDS", "4", false),
                    paralelo("CON", "CON", "4.5", false),
                    paralelo("RED", "RED", "4", true));

    @Test
    void dadaUnaVersion_cuandoSeCalcula_entoncesLaClaseVaASuCarreraYLoNoLectivoALaBase() {
        VersionDistributivo version =
                version(
                        List.of(
                                propuesta("POO", "TDS", "D1"),
                                propuesta("BD", "TDS", "D1"),
                                propuesta("CON", "CON", "D1"),
                                // Un paralelo retirado no cuenta.
                                propuesta("RED", "RED", "D1")),
                        List.of(
                                deCarrera("CON", "D1", Componente.OTRAS_DOCENCIA, "10"),
                                deUnidad("UI", "D1", Componente.INVESTIGACION, "5")));

        CargaDocenteDelPeriodo carga =
                CargaDocenteDelPeriodo.de(
                        version, List.of(activo("D1", "PEREZ ANA", 40, "TDS")), OFERTA, REGLAS);

        assertThat(carga.numero()).isEqualTo(2);
        CargaDeDocente ana = carga.docentes().getFirst();
        assertThat(ana.nombre()).isEqualTo("PEREZ ANA");
        assertThat(ana.clase())
                .containsExactly(
                        new HorasEnCarrera("CON", new BigDecimal("4.5")),
                        new HorasEnCarrera("TDS", new BigDecimal("10")));
        // Las de la carrera CON y las de la unidad, todas a su carrera base.
        assertThat(ana.noLectivas()).isEqualByComparingTo("15");
        assertThat(ana.asignadas()).isEqualByComparingTo("29.5");
        assertThat(ana.contrato())
                .contains(
                        new CargaDeDocente.Contrato(
                                Dedicacion.TC, 40, new BigDecimal("40"), "TDS"));
        assertThat(ana.faltan()).contains(new BigDecimal("10.5"));
        assertThat(ana.sobran()).contains(BigDecimal.ZERO);
    }

    @Test
    void dadoCadaDocente_cuandoSeCalcula_entoncesSusCifrasSonLasDeSusTotales() {
        VersionDistributivo version =
                version(
                        List.of(propuesta("POO", "TDS", "D1"), propuesta("CON", "CON", "D2")),
                        List.of(
                                deCarrera("TDS", "D1", Componente.GESTION, "40"),
                                deCarrera("CON", "D2", Componente.VINCULACION, "2")));
        List<DocenteActivo> activos =
                List.of(
                        activo("D1", "PEREZ ANA", 40, "TDS"),
                        activo("D2", "LOPEZ LUIS", 20, "CON"));

        CargaDocenteDelPeriodo carga = CargaDocenteDelPeriodo.de(version, activos, OFERTA, REGLAS);

        for (DocenteActivo docente : activos) {
            CargaHoraria totales =
                    CargaHoraria.calcular(
                            docente.identificacion(),
                            version.propuestas(),
                            version.actividades(),
                            OFERTA);
            BigDecimal limite = REGLAS.limite(docente.horasContratadas());
            CargaDeDocente suya =
                    carga.docentes().stream()
                            .filter(una -> una.nombre().equals(docente.nombre()))
                            .findFirst()
                            .orElseThrow();
            assertThat(suya.asignadas()).isEqualByComparingTo(totales.asignadas());
            assertThat(suya.faltan().orElseThrow())
                    .isEqualByComparingTo(totales.disponibles(limite));
            assertThat(suya.sobran().orElseThrow()).isEqualByComparingTo(totales.exceso(limite));
        }
        // Por nombre; a D1 le sobran 6 h y a D2 le faltan 13,5 h.
        assertThat(carga.docentes())
                .extracting(CargaDeDocente::nombre)
                .containsExactly("LOPEZ LUIS", "PEREZ ANA");
        assertThat(carga.docentes().get(1).sobran()).contains(new BigDecimal("6"));
    }

    @Test
    void dadoUnActivoSinAsignaciones_cuandoSeCalcula_entoncesLeFaltaTodoSuLimite() {
        CargaDocenteDelPeriodo carga =
                CargaDocenteDelPeriodo.de(
                        version(List.of(), List.of()),
                        List.of(activo("D3", "ROJAS EVA", 20, "TDS")),
                        OFERTA,
                        REGLAS);

        CargaDeDocente eva = carga.docentes().getFirst();
        assertThat(eva.clase()).isEmpty();
        assertThat(eva.asignadas()).isEqualByComparingTo("0");
        assertThat(eva.faltan()).contains(new BigDecimal("20"));
    }

    @Test
    void dadoUnDocenteQueYaNoEstaActivo_cuandoSeCalcula_entoncesCuentaSinContrato() {
        VersionDistributivo version =
                version(
                        List.of(propuesta("POO", "TDS", "D9")),
                        List.of(deCarrera("TDS", "D9", Componente.OTRAS_DOCENCIA, "4")));

        CargaDocenteDelPeriodo carga =
                CargaDocenteDelPeriodo.de(version, List.of(), OFERTA, REGLAS);

        CargaDeDocente ido = carga.docentes().getFirst();
        assertThat(ido.nombre()).isEqualTo("Docente D9");
        assertThat(ido.contrato()).isEmpty();
        assertThat(ido.faltan()).isEmpty();
        assertThat(ido.sobran()).isEmpty();
        assertThat(ido.clase()).containsExactly(new HorasEnCarrera("TDS", new BigDecimal("6")));
        assertThat(ido.noLectivas()).isEqualByComparingTo("4");
    }

    @Test
    void dadoUnTopeMenorQueElContrato_cuandoSeCalcula_entoncesElLimiteEsElTope() {
        ReglasDelPeriodo tope =
                new ReglasDelPeriodo(new BigDecimal("30"), new BigDecimal("16"), Severidad.BLANDA);

        CargaDocenteDelPeriodo carga =
                CargaDocenteDelPeriodo.de(
                        version(List.of(), List.of()),
                        List.of(activo("D1", "PEREZ ANA", 40, "TDS")),
                        OFERTA,
                        tope);

        assertThat(carga.docentes().getFirst().contrato().orElseThrow().limite())
                .isEqualByComparingTo("30");
    }

    private static VersionDistributivo version(
            List<Propuesta> propuestas, List<ActividadNoLectiva> actividades) {
        return new VersionDistributivo(
                UUID.randomUUID(), 2, EstadoDeVersion.EDITABLE, List.of(), propuestas, actividades);
    }

    private static DocenteActivo activo(
            String identificacion, String nombre, int horas, String carreraBase) {
        return new DocenteActivo(
                TipoDeIdentificacion.CEDULA,
                identificacion,
                nombre,
                horas == 40 ? Dedicacion.TC : Dedicacion.MT,
                horas,
                carreraBase,
                new FormacionDelDocente(
                        new TituloDeTercerNivel("Título", "06", "061"),
                        List.of(),
                        List.of(),
                        List.of()));
    }

    private static Propuesta propuesta(String asignatura, String carrera, String docente) {
        return new Propuesta(
                asignatura,
                "A",
                carrera,
                docente,
                "Docente " + docente,
                new Justificacion(TipoDeJustificacion.AFINIDAD, "Afín"),
                MOMENTO,
                "coordinacion.demo");
    }

    private static AsignaturaParalelo paralelo(
            String asignatura, String carrera, String horas, boolean retirada) {
        return new AsignaturaParalelo(
                new AsignaturaOfertada(asignatura, "Asignatura " + asignatura, "06", "061"),
                "A",
                carrera,
                new BigDecimal(horas),
                false,
                retirada);
    }

    private static ActividadNoLectiva deCarrera(
            String carrera, String docente, Componente componente, String horas) {
        return actividad(carrera, null, docente, componente, horas, null);
    }

    private static ActividadNoLectiva deUnidad(
            String unidad, String docente, Componente componente, String horas) {
        return actividad(null, unidad, docente, componente, horas, "PRY-1");
    }

    private static ActividadNoLectiva actividad(
            String carrera,
            String unidad,
            String docente,
            Componente componente,
            String horas,
            String proyecto) {
        return new ActividadNoLectiva(
                carrera,
                unidad,
                docente,
                "Docente " + docente,
                "A-" + componente.name(),
                "Una actividad",
                componente,
                proyecto,
                proyecto == null ? null : "Un proyecto",
                new BigDecimal(horas),
                MOMENTO,
                "coordinacion.demo");
    }
}
