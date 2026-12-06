package ec.mdd.generacion.aplicacion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ec.mdd.generacion.dominio.ActividadNoLectiva;
import ec.mdd.generacion.dominio.AsignaturaOfertada;
import ec.mdd.generacion.dominio.AsignaturaParalelo;
import ec.mdd.generacion.dominio.Componente;
import ec.mdd.generacion.dominio.Dedicacion;
import ec.mdd.generacion.dominio.DocenteActivo;
import ec.mdd.generacion.dominio.ElementoDeFormacion;
import ec.mdd.generacion.dominio.EstadoDeVersion;
import ec.mdd.generacion.dominio.EstadoDelParcial;
import ec.mdd.generacion.dominio.FormacionDelDocente;
import ec.mdd.generacion.dominio.Inconsistencia;
import ec.mdd.generacion.dominio.Justificacion;
import ec.mdd.generacion.dominio.JustificacionObligatoria;
import ec.mdd.generacion.dominio.MotivoDelAjuste;
import ec.mdd.generacion.dominio.ParcialCarrera;
import ec.mdd.generacion.dominio.ParcialNoEditable;
import ec.mdd.generacion.dominio.PesosAfinidad;
import ec.mdd.generacion.dominio.PesosDelPeriodo;
import ec.mdd.generacion.dominio.Propuesta;
import ec.mdd.generacion.dominio.ProyectoDelDocente;
import ec.mdd.generacion.dominio.ProyectosYCargosDelDocente;
import ec.mdd.generacion.dominio.ReglaDeAsignacion;
import ec.mdd.generacion.dominio.ReglasDelPeriodo;
import ec.mdd.generacion.dominio.Severidad;
import ec.mdd.generacion.dominio.TipoDeIdentificacion;
import ec.mdd.generacion.dominio.TipoDeJustificacion;
import ec.mdd.generacion.dominio.TituloDeTercerNivel;
import ec.mdd.generacion.dominio.VersionCongelada;
import ec.mdd.generacion.dominio.VersionDistributivo;
import ec.mdd.generacion.puertos.entrada.AfinidadInsuficiente;
import ec.mdd.generacion.puertos.entrada.DocenteNoActivo;
import ec.mdd.generacion.puertos.entrada.HorasExcedidas;
import ec.mdd.generacion.puertos.entrada.MotivoDeVersion;
import ec.mdd.generacion.puertos.entrada.OtraCarrera;
import ec.mdd.generacion.puertos.entrada.ParaleloNoEncontrado;
import ec.mdd.generacion.puertos.entrada.ParaleloRetirado;
import ec.mdd.generacion.puertos.entrada.PeriodoCerrado;
import ec.mdd.generacion.puertos.entrada.PeriodoSinAbrir;
import ec.mdd.generacion.puertos.entrada.PropuestaNoEncontrada;
import ec.mdd.generacion.puertos.entrada.PropuestaVista;
import ec.mdd.generacion.puertos.entrada.ResultadoDePropuesta;
import ec.mdd.generacion.puertos.entrada.SinDistributivo;
import ec.mdd.generacion.puertos.entrada.SolicitudDePropuesta;
import ec.mdd.generacion.puertos.entrada.TopeDeClase;
import ec.mdd.generacion.puertos.requeridos.EtapaDelConsolidado;
import ec.mdd.generacion.puertos.requeridos.RevisionParaAjustar;
import ec.mdd.generacion.puertos.salida.CambioDeDistributivo;
import ec.mdd.generacion.puertos.salida.DatosParaActividades;
import ec.mdd.generacion.puertos.salida.DatosParaAfinidad;
import ec.mdd.generacion.puertos.salida.DatosParaSugerencia;
import ec.mdd.generacion.puertos.salida.RegistroDeCambios;
import ec.mdd.generacion.puertos.salida.RepositorioDistributivos;
import ec.mdd.generacion.puertos.salida.Transaccion;
import ec.mdd.plataforma.eventos.ProcesoConError;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Proponer y quitar docentes (RF-24, RN-19, D-19), con los puertos simulados con Mockito. */
class ProponerDocenteServicioTest {

    private static final String PERIODO = "2026-I";
    private static final String ASIGNATURA = "POO-204";
    private static final String QUIEN = "coordinacion.demo";
    private static final Instant AHORA = Instant.parse("2026-10-31T15:00:00Z");
    private static final UUID VERSION = UUID.randomUUID();
    private static final Optional<String> TODAS = Optional.empty();
    private static final String TEXTO = "Dictó esta materia durante tres años";

    private static final AsignaturaOfertada OFERTADA =
            new AsignaturaOfertada(ASIGNATURA, "Programación", "06", "061");

    private static final AsignaturaParalelo PARALELO = paralelo(false, false);

    // Puntaje 12: tercer nivel y cuarto nivel en el campo específico.
    private static final DocenteActivo AFIN = docente("0109990010", 40, "061");
    // Puntaje 0: nada coincide.
    private static final DocenteActivo AJENO = docente("0109990020", 40, "091");

    private static final PesosDelPeriodo PESOS =
            new PesosDelPeriodo(
                    2,
                    new PesosAfinidad(
                            new BigDecimal("7"),
                            new BigDecimal("4"),
                            new BigDecimal("5"),
                            new BigDecimal("3"),
                            new BigDecimal("2.5"),
                            new BigDecimal("1.5"),
                            new BigDecimal("4")),
                    new BigDecimal("3.5"));

    private final DatosParaSugerencia datos = mock(DatosParaSugerencia.class);
    private final DatosParaAfinidad afinidad = mock(DatosParaAfinidad.class);
    private final DatosParaActividades actividades = mock(DatosParaActividades.class);
    private final RepositorioDistributivos distributivos = mock(RepositorioDistributivos.class);
    private final RegistroDeCambios registro = mock(RegistroDeCambios.class);
    private final Transaccion transaccion =
            new Transaccion() {
                @Override
                public <T> T ejecutar(Supplier<T> trabajo) {
                    return trabajo.get();
                }
            };
    private final ProponerDocenteServicio servicio =
            new ProponerDocenteServicio(
                    datos,
                    afinidad,
                    actividades,
                    distributivos,
                    registro,
                    transaccion,
                    Clock.fixed(AHORA, ZoneOffset.UTC));

    @Test
    void dadoUnDocenteAfin_cuandoSePropone_entoncesGuardaConQuienYCuando() {
        conTodo(version());

        PropuestaVista vista = servicio.proponer(solicitud(AFIN, null)).propuesta().orElseThrow();

        Propuesta guardada = guardada();
        assertThat(vista.propuesta()).isEqualTo(guardada);
        assertThat(guardada.docente()).isEqualTo(AFIN.identificacion());
        assertThat(guardada.nombreDocente()).isEqualTo(AFIN.nombre());
        assertThat(guardada.carrera()).isEqualTo("TDS");
        assertThat(guardada.propuestaEn()).isEqualTo(AHORA);
        assertThat(guardada.propuestaPor()).isEqualTo(QUIEN);
        assertThat(vista.retirada()).isFalse();
        assertThat(vista.horasSuficientes()).isTrue();
    }

    @Test
    void dadaUnaPropuestaNueva_cuandoSeGuarda_entoncesElRegistroNoLlevaElTexto() {
        conTodo(version());

        servicio.proponer(solicitud(AJENO, TEXTO));

        CambioDeDistributivo cambio = cambio();
        assertThat(cambio.accion()).isEqualTo(CambioDeDistributivo.Accion.PROPUESTA_GUARDADA);
        assertThat(cambio.usuario()).isEqualTo(QUIEN);
        assertThat(cambio.momento()).isEqualTo(AHORA);
        assertThat(cambio.detalle())
                .containsEntry("periodo", PERIODO)
                .containsEntry("asignatura", ASIGNATURA)
                .containsEntry("paralelo", "A")
                .containsEntry("docente", AJENO.identificacion())
                .containsEntry("justificacion", "EXCEPCION")
                .doesNotContainKey("docenteAnterior");
        assertThat(cambio.detalle().toString()).doesNotContain(TEXTO);
        assertThat(cambio.anterior()).isEmpty();
        assertThat(cambio.nuevo())
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of("docente", AJENO.identificacion(), "justificacion", "EXCEPCION"));
        assertThat(cambio.nuevo().toString()).doesNotContain(TEXTO);
    }

    @Test
    void dadaUnaPropuestaAnterior_cuandoSeReemplaza_entoncesRegistraAlDocenteAnterior() {
        conTodo(version(propuestaDe(AJENO.identificacion())));

        servicio.proponer(solicitud(AFIN, null));

        assertThat(guardada().docente()).isEqualTo(AFIN.identificacion());
        CambioDeDistributivo cambio = cambio();
        assertThat(cambio.detalle()).containsEntry("docenteAnterior", AJENO.identificacion());
        assertThat(cambio.anterior()).containsEntry("docente", AJENO.identificacion());
        assertThat(cambio.nuevo()).containsEntry("docente", AFIN.identificacion());
    }

    @Test
    void
            dadaLaMismaPropuesta_cuandoSeGuardaOtraVez_entoncesNoGuardaNiRegistraYDevuelveLaQueHabia() {
        // D-94: el mismo docente con la misma justificación no es un cambio; quién y cuándo no
        // cuentan.
        Propuesta habia =
                new Propuesta(
                        ASIGNATURA,
                        "A",
                        "TDS",
                        AFIN.identificacion(),
                        AFIN.nombre(),
                        new Justificacion(TipoDeJustificacion.AFINIDAD, null),
                        AHORA.minusSeconds(3600),
                        "otra.coordinacion");
        conTodo(version(habia));

        PropuestaVista vista = servicio.proponer(solicitud(AFIN, null)).propuesta().orElseThrow();

        verify(distributivos, never()).guardarPropuesta(any(), any());
        verify(registro, never()).registrar(any());
        assertThat(vista.propuesta()).isEqualTo(habia);
    }

    @Test
    void dadaUnaExcepcionConElMismoTexto_cuandoSeGuardaOtraVez_entoncesNoGuardaNiRegistra() {
        conTodo(version(excepcionDe(AJENO.identificacion(), TEXTO)));

        servicio.proponer(solicitud(AJENO, TEXTO));

        verify(distributivos, never()).guardarPropuesta(any(), any());
        verify(registro, never()).registrar(any());
    }

    @Test
    void dadaUnaExcepcionConOtroTexto_cuandoSeGuarda_entoncesRegistraQueElTextoCambioSinElTexto() {
        String anterior = "Un texto anterior, distinto del nuevo.";
        conTodo(version(excepcionDe(AJENO.identificacion(), anterior)));

        servicio.proponer(solicitud(AJENO, TEXTO));

        assertThat(guardada().justificacion().texto()).isEqualTo(TEXTO);
        CambioDeDistributivo cambio = cambio();
        assertThat(cambio.detalle()).containsEntry("textoCambiado", true);
        assertThat(cambio.anterior()).isEqualTo(cambio.nuevo());
        assertThat(cambio.toString()).doesNotContain(TEXTO).doesNotContain(anterior);
    }

    @Test
    void dadoOtroDocenteConLaMismaJustificacion_cuandoSeReemplaza_entoncesNoDiceQueElTextoCambio() {
        conTodo(version(propuestaDe(AJENO.identificacion())));

        servicio.proponer(solicitud(AFIN, null));

        assertThat(cambio().detalle()).doesNotContainKey("textoCambiado");
    }

    @Test
    void dadaUnaCarreraSinParcial_cuandoSePropone_entoncesLoCreaConLaPrimeraPropuesta() {
        conTodo(
                new VersionDistributivo(
                        VERSION, 1, EstadoDeVersion.EDITABLE, List.of(), List.of()));

        servicio.proponer(solicitud(AFIN, null));

        verify(distributivos).agregarParcial(VERSION, ParcialCarrera.nuevo("TDS"));
    }

    @Test
    void dadaUnaCarreraConParcial_cuandoSePropone_entoncesNoLoVuelveACrear() {
        conTodo(version());

        servicio.proponer(solicitud(AFIN, null));

        verify(distributivos, never()).agregarParcial(any(), any());
    }

    @Test
    void dadoUnDocenteSinHorasSuficientes_cuandoSePropone_entoncesNoGuardaYDiceLasQueQuedan() {
        DocenteActivo sinHoras = docente("0109990030", 2, "061");
        conTodo(version());
        when(datos.docentesActivos()).thenReturn(List.of(sinHoras));

        assertThatThrownBy(() -> servicio.proponer(solicitud(sinHoras, null)))
                .isInstanceOfSatisfying(
                        HorasExcedidas.class,
                        error -> assertThat(error.horasQueQuedan()).isEqualByComparingTo("2"));
        assertNoGuardoNada();
    }

    @Test
    void dadasHorasEnOtraCarrera_cuandoSePropone_entoncesCuentanYNoGuarda() {
        AsignaturaParalelo otro = enOtraCarrera("37.5");
        conTodo(version(propuestaEn(otro)));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    @Test
    void justoEnElLimite_cuandoSePropone_entoncesGuarda() {
        AsignaturaParalelo otro = enOtraCarrera("36");
        conTodo(version(propuestaEn(otro)));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));

        servicio.proponer(solicitud(AFIN, null));

        assertThat(guardada().docente()).isEqualTo(AFIN.identificacion());
    }

    @Test
    void enUnaCarreraSinParcial_cuandoSeRechaza_entoncesNoCreaElParcial() {
        DocenteActivo sinHoras = docente("0109990030", 2, "061");
        conTodo(
                new VersionDistributivo(
                        VERSION, 1, EstadoDeVersion.EDITABLE, List.of(), List.of()));
        when(datos.docentesActivos()).thenReturn(List.of(sinHoras));

        assertThatThrownBy(() -> servicio.proponer(solicitud(sinHoras, null)))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    @Test
    void sinLasReglasDelPeriodo_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(actividades.reglas(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(PeriodoSinAbrir.class);
        assertNoGuardoNada();
    }

    @Test
    void sinLosProyectosDelDocente_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(actividades.proyectosYCargos(AFIN.identificacion(), PERIODO))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(DocenteNoActivo.class);
        assertNoGuardoNada();
    }

    @Test
    void dadoUnDocenteQueAlcanzaElMinimo_cuandoSePropone_entoncesEsAfinidadYSinTexto() {
        conTodo(version());

        servicio.proponer(solicitud(AFIN, TEXTO));

        assertThat(guardada().justificacion())
                .isEqualTo(new Justificacion(TipoDeJustificacion.AFINIDAD, null));
    }

    @Test
    void dadoTroncoComunBajoElMinimo_cuandoSePropone_entoncesEsDisponibilidadYSinTexto() {
        conTodo(version());
        when(datos.paralelo(PERIODO, ASIGNATURA, "A")).thenReturn(Optional.of(deTroncoComun()));

        servicio.proponer(solicitud(AJENO, TEXTO));

        assertThat(guardada().justificacion())
                .isEqualTo(new Justificacion(TipoDeJustificacion.DISPONIBILIDAD, null));
    }

    @Test
    void dadoUnDocenteBajoElMinimoConTexto_cuandoSePropone_entoncesEsExcepcionConSuTexto() {
        conTodo(version());

        servicio.proponer(solicitud(AJENO, "  " + TEXTO + "  "));

        assertThat(guardada().justificacion())
                .isEqualTo(new Justificacion(TipoDeJustificacion.EXCEPCION, TEXTO));
    }

    @Test
    void dadoUnDocenteBajoElMinimoSinTexto_cuandoSePropone_entoncesAdvierteYNoGuarda() {
        conTodo(version());

        ResultadoDePropuesta resultado = servicio.proponer(solicitud(AJENO, null));

        assertThat(resultado.propuesta()).isEmpty();
        assertThat(resultado.advertencia().map(Inconsistencia::regla))
                .contains(ReglaDeAsignacion.RN_19);
        assertNoGuardoNada();
    }

    @Test
    void conUnTextoSoloDeEspacios_cuandoSePropone_entoncesAdvierteYNoGuarda() {
        conTodo(version());

        ResultadoDePropuesta resultado = servicio.proponer(solicitud(AJENO, "    "));

        assertThat(resultado.advertencia()).isPresent();
        assertNoGuardoNada();
    }

    @Test
    void enUnaCarreraSinParcial_cuandoAdvierte_entoncesNoCreaElParcial() {
        conTodo(
                new VersionDistributivo(
                        VERSION, 1, EstadoDeVersion.EDITABLE, List.of(), List.of()));

        assertThat(servicio.proponer(solicitud(AJENO, null)).advertencia()).isPresent();
        assertNoGuardoNada();
    }

    @Test
    void conUnTextoCorto_cuandoSePropone_entoncesPideCorregirloYNoGuarda() {
        conTodo(version());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AJENO, "corto")))
                .isInstanceOf(JustificacionObligatoria.class);
        assertNoGuardoNada();
    }

    @Test
    void conRn19Dura_cuandoSeProponeConOSinTexto_entoncesNoGuarda() {
        conTodo(version());
        conRn19Dura();

        assertThatThrownBy(() -> servicio.proponer(solicitud(AJENO, null)))
                .isInstanceOf(AfinidadInsuficiente.class);
        assertThatThrownBy(() -> servicio.proponer(solicitud(AJENO, TEXTO)))
                .isInstanceOf(AfinidadInsuficiente.class);
        assertNoGuardoNada();
    }

    /**
     * FR-004 y US1-4 de F17-H01: un rechazo no llega a la bitácora. La entrada solo se publica
     * dentro de {@code RegistroDeCambios.registrar} (RegistroDeCambiosJdbcTest), así que basta con
     * que el registro no se toque.
     */
    @Test
    void unaPropuestaRechazadaPorUnaReglaDura_cuandoSePropone_entoncesNoLlegaALaBitacora() {
        DocenteActivo sinHoras = docente("0109990030", 2, "061");
        conTodo(version());
        when(datos.docentesActivos()).thenReturn(List.of(sinHoras));
        assertThatThrownBy(() -> servicio.proponer(solicitud(sinHoras, null)))
                .isInstanceOf(HorasExcedidas.class);

        conRn19Dura();
        when(datos.docentesActivos()).thenReturn(List.of(AJENO));
        assertThatThrownBy(() -> servicio.proponer(solicitud(AJENO, TEXTO)))
                .isInstanceOf(AfinidadInsuficiente.class);

        verifyNoInteractions(registro);
    }

    @Test
    void conRn19DuraEnTroncoComun_cuandoSePropone_entoncesGuarda() {
        conTodo(version());
        conRn19Dura();
        when(datos.paralelo(PERIODO, ASIGNATURA, "A")).thenReturn(Optional.of(deTroncoComun()));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(deTroncoComun())));

        servicio.proponer(solicitud(AJENO, null));

        assertThat(guardada().justificacion().tipo()).isEqualTo(TipoDeJustificacion.DISPONIBILIDAD);
    }

    @Test
    void bajoElMinimoYSinHoras_cuandoSePropone_entoncesGanaLaRegladura() {
        DocenteActivo sinHoras = docente("0109990030", 2, "091");
        conTodo(version());
        when(datos.docentesActivos()).thenReturn(List.of(sinHoras));

        assertThatThrownBy(() -> servicio.proponer(solicitud(sinHoras, null)))
                .isInstanceOf(HorasExcedidas.class);
        assertThatThrownBy(() -> servicio.proponer(solicitud(sinHoras, TEXTO)))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    private void conRn19Dura() {
        when(actividades.reglas(PERIODO))
                .thenReturn(
                        Optional.of(
                                new ReglasDelPeriodo(
                                        new BigDecimal("40"),
                                        new BigDecimal("16"),
                                        Severidad.DURA)));
    }

    @Test
    void dadoUnParaleloQueNoExiste_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(datos.paralelo(PERIODO, ASIGNATURA, "A")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(ParaleloNoEncontrado.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoUnParaleloDeOtraCarrera_cuandoSePropone_entoncesNoPideNadaMas() {
        conTodo(version());
        SolicitudDePropuesta deOtra =
                new SolicitudDePropuesta(
                        PERIODO,
                        ASIGNATURA,
                        "A",
                        AFIN.identificacion(),
                        null,
                        Optional.of("AGRO"),
                        QUIEN);

        assertThatThrownBy(() -> servicio.proponer(deOtra)).isInstanceOf(OtraCarrera.class);

        verify(distributivos, never()).vigenteDe(any());
        assertNoGuardoNada();
    }

    @Test
    void dadoUnParaleloDeSuCarrera_cuandoSePropone_entoncesGuarda() {
        conTodo(version());

        servicio.proponer(
                new SolicitudDePropuesta(
                        PERIODO,
                        ASIGNATURA,
                        "A",
                        AFIN.identificacion(),
                        null,
                        Optional.of("TDS"),
                        QUIEN));

        assertThat(guardada().carrera()).isEqualTo("TDS");
    }

    @Test
    void dadoUnParaleloRetirado_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(datos.paralelo(PERIODO, ASIGNATURA, "A"))
                .thenReturn(Optional.of(paralelo(true, false)));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(ParaleloRetirado.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(datos.paralelo(PERIODO, ASIGNATURA, "A"))
                .thenReturn(Optional.of(paralelo(false, true)));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(PeriodoCerrado.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoQueNoHayDistributivo_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(SinDistributivo.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoUnParcialEnviado_cuandoSePropone_entoncesNoGuarda() {
        conTodo(enviado());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(ParcialNoEditable.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoUnPeriodoSinVersionDeNormativa_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(afinidad.pesos(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(PeriodoSinAbrir.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoUnDocenteQueNoEstaActivo_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(datos.docentesActivos()).thenReturn(List.of(AJENO));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(DocenteNoActivo.class);

        assertNoGuardoNada();
    }

    @Test
    void dadoUnFalloEntreProcesos_cuandoSePropone_entoncesNoGuarda() {
        conTodo(version());
        when(datos.docentesActivos()).thenThrow(new ProcesoConError("500"));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(ProcesoConError.class);

        assertNoGuardoNada();
    }

    @Test
    void dadaUnaPropuesta_cuandoSeQuita_entoncesLaBorraYLoRegistra() {
        conTodo(version(propuestaDe(AFIN.identificacion())));
        when(distributivos.quitarPropuesta(VERSION, ASIGNATURA, "A")).thenReturn(true);

        servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN);

        CambioDeDistributivo cambio = cambio();
        assertThat(cambio.accion()).isEqualTo(CambioDeDistributivo.Accion.PROPUESTA_QUITADA);
        assertThat(cambio.usuario()).isEqualTo(QUIEN);
        assertThat(cambio.detalle())
                .containsEntry("periodo", PERIODO)
                .containsEntry("asignatura", ASIGNATURA)
                .containsEntry("paralelo", "A");
        assertThat(cambio.anterior()).containsEntry("docente", AFIN.identificacion());
        assertThat(cambio.nuevo()).isEmpty();
    }

    @Test
    void dadaUnaPropuestaQueOtroYaQuito_cuandoSeQuita_entoncesPropuestaNoEncontrada() {
        conTodo(version(propuestaDe(AFIN.identificacion())));
        when(distributivos.quitarPropuesta(VERSION, ASIGNATURA, "A")).thenReturn(false);

        assertThatThrownBy(() -> servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN))
                .isInstanceOf(PropuestaNoEncontrada.class);

        verify(registro, never()).registrar(any());
    }

    @Test
    void dadoUnParaleloRetirado_cuandoSeQuita_entoncesTambienSePuede() {
        conTodo(version(propuestaDe(AFIN.identificacion())));
        when(datos.paralelo(PERIODO, ASIGNATURA, "A"))
                .thenReturn(Optional.of(paralelo(true, false)));
        when(distributivos.quitarPropuesta(VERSION, ASIGNATURA, "A")).thenReturn(true);

        servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN);

        verify(distributivos).quitarPropuesta(VERSION, ASIGNATURA, "A");
    }

    @Test
    void dadoQueNoTienePropuesta_cuandoSeQuita_entoncesPropuestaNoEncontrada() {
        conTodo(version());
        when(distributivos.quitarPropuesta(VERSION, ASIGNATURA, "A")).thenReturn(false);

        assertThatThrownBy(() -> servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN))
                .isInstanceOf(PropuestaNoEncontrada.class);

        verify(registro, never()).registrar(any());
    }

    @Test
    void dadoQueNoHayDistributivo_cuandoSeQuita_entoncesPropuestaNoEncontrada() {
        conTodo(version());
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN))
                .isInstanceOf(PropuestaNoEncontrada.class);
    }

    @Test
    void dadoUnParaleloDeOtraCarrera_cuandoSeQuita_entoncesNoBorraNada() {
        conTodo(version(propuestaDe(AFIN.identificacion())));

        assertThatThrownBy(
                        () -> servicio.quitar(PERIODO, ASIGNATURA, "A", Optional.of("AGRO"), QUIEN))
                .isInstanceOf(OtraCarrera.class);

        verify(distributivos, never()).quitarPropuesta(any(), any(), any());
    }

    @Test
    void dadoUnParcialEnviado_cuandoSeQuita_entoncesNoBorraNada() {
        conTodo(enviado());

        assertThatThrownBy(() -> servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN))
                .isInstanceOf(ParcialNoEditable.class);

        verify(distributivos, never()).quitarPropuesta(any(), any(), any());
    }

    // F13-H01, D-100: congelada.
    @Test
    void dadaUnaVersionCongelada_cuandoSePropone_entoncesVersionCongeladaSinGuardar() {
        conTodo(congelada(propuestaDe(AFIN.identificacion())));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(VersionCongelada.class);

        assertNoGuardoNada();
    }

    // F13-H01: la que llega después de congelar lo ve con la versión bloqueada (research §7).
    @Test
    void dadaUnaVersionQueSeCongelaAntesDelBloqueo_cuandoSePropone_entoncesVersionCongelada() {
        conTodo(version());
        when(distributivos.bloquearVigente(PERIODO)).thenReturn(Optional.of(congelada()));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(VersionCongelada.class);

        assertNoGuardoNada();
    }

    @Test
    void
            dadaUnaVersionQueSeCongelaAntesDelBloqueo_cuandoSeQuita_entoncesVersionCongeladaSinBorrar() {
        conTodo(version(propuestaDe(AFIN.identificacion())));
        when(distributivos.bloquearVigente(PERIODO))
                .thenReturn(Optional.of(congelada(propuestaDe(AFIN.identificacion()))));

        assertThatThrownBy(() -> servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN))
                .isInstanceOf(VersionCongelada.class);

        verify(distributivos, never()).quitarPropuesta(any(), any(), any());
        verify(registro, never()).registrar(any());
    }

    private static VersionDistributivo congelada(Propuesta... propuestas) {
        return new VersionDistributivo(
                VERSION,
                1,
                EstadoDeVersion.CONGELADA,
                List.of(new ParcialCarrera("TDS", EstadoDelParcial.ENVIADO)),
                List.of(propuestas));
    }

    @Test
    void dadoUnPeriodoCerrado_cuandoSeQuita_entoncesNoBorraNada() {
        conTodo(version(propuestaDe(AFIN.identificacion())));
        when(datos.paralelo(PERIODO, ASIGNATURA, "A"))
                .thenReturn(Optional.of(paralelo(false, true)));

        assertThatThrownBy(() -> servicio.quitar(PERIODO, ASIGNATURA, "A", TODAS, QUIEN))
                .isInstanceOf(PeriodoCerrado.class);

        verify(distributivos, never()).quitarPropuesta(any(), any(), any());
    }

    @Test
    void dadasActividadesDelDocente_cuandoSePropone_entoncesCuentanYNoGuarda() {
        conTodo(conActividades(gestion("37.5")));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    @Test
    void conUnProyectoDeInvestigacionYElTope_cuandoSePropone_entoncesNoGuarda() {
        AsignaturaParalelo otro = enOtraCarrera("14");
        conTodo(version(propuestaEn(otro)));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));
        conProyecto("INVESTIGACION");

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOfSatisfying(
                        TopeDeClase.class,
                        error -> assertThat(error.horasQueQuedan()).isEqualByComparingTo("2"));
        assertNoGuardoNada();
    }

    @Test
    void conUnProyectoDeVinculacionYElTope_cuandoSePropone_entoncesNoGuarda() {
        AsignaturaParalelo otro = enOtraCarrera("14");
        conTodo(version(propuestaEn(otro)));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));
        conProyecto("VINCULACION");

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(TopeDeClase.class);
    }

    @Test
    void conUnProyectoDePracticas_cuandoPasaDeDieciseisDeClase_entoncesGuarda() {
        AsignaturaParalelo otro = enOtraCarrera("14");
        conTodo(version(propuestaEn(otro)));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));
        conProyecto("PRACTICAS_PREPROFESIONALES");

        servicio.proponer(solicitud(AFIN, null));

        assertThat(guardada().docente()).isEqualTo(AFIN.identificacion());
    }

    @Test
    void conOtraCifraEnLaNormativa_cuandoSePropone_entoncesLaUsa() {
        conTodo(version());
        conProyecto("INVESTIGACION");
        when(actividades.reglas(PERIODO))
                .thenReturn(
                        Optional.of(
                                new ReglasDelPeriodo(
                                        new BigDecimal("40"),
                                        new BigDecimal("3"),
                                        Severidad.BLANDA)));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(TopeDeClase.class);
    }

    @Test
    void unDocenteExcedido_cuandoSeVuelveAProponerIgual_entoncesSeAceptaSinGuardarNada() {
        conTodo(
                new VersionDistributivo(
                        VERSION,
                        1,
                        EstadoDeVersion.EDITABLE,
                        List.of(ParcialCarrera.nuevo("TDS")),
                        List.of(propuestaDe(AFIN.identificacion())),
                        List.of(gestion("38"))));

        PropuestaVista vista = servicio.proponer(solicitud(AFIN, null)).propuesta().orElseThrow();

        // No se rechaza, pero tampoco cambia nada: no se guarda ni se registra (D-94).
        assertThat(vista.propuesta().docente()).isEqualTo(AFIN.identificacion());
        assertThat(vista.horasSuficientes()).isFalse();
        verify(distributivos, never()).guardarPropuesta(any(), any());
        verify(registro, never()).registrar(any());
    }

    @Test
    void unDocenteExcedido_cuandoSeLeAgregaOtraClase_entoncesNoGuarda() {
        conTodo(conActividades(gestion("30"), gestion("11")));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    @Test
    void cuandoSeGuarda_entoncesEvaluaConLaVersionReleidaDentroDeLaTransaccion() {
        conTodo(version());
        AsignaturaParalelo otro = enOtraCarrera("37.5");
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));
        when(distributivos.bloquearVigente(PERIODO))
                .thenReturn(Optional.of(version(propuestaEn(otro))));

        assertThatThrownBy(() -> servicio.proponer(solicitud(AFIN, null)))
                .isInstanceOf(HorasExcedidas.class);
        assertNoGuardoNada();
    }

    private void conProyecto(String tipo) {
        when(actividades.proyectosYCargos(AFIN.identificacion(), PERIODO))
                .thenReturn(
                        Optional.of(
                                new ProyectosYCargosDelDocente(
                                        List.of(new ProyectoDelDocente("P-1", "Un proyecto", tipo)),
                                        List.of())));
    }

    private static AsignaturaParalelo enOtraCarrera(String horas) {
        return new AsignaturaParalelo(
                new AsignaturaOfertada("BD-301", "Bases de datos", "06", "061"),
                "A",
                "AGRO",
                new BigDecimal(horas),
                false,
                false);
    }

    private static Propuesta propuestaEn(AsignaturaParalelo paralelo) {
        return new Propuesta(
                paralelo.asignatura().codigo(),
                paralelo.paralelo(),
                paralelo.carrera(),
                AFIN.identificacion(),
                AFIN.nombre(),
                new Justificacion(TipoDeJustificacion.AFINIDAD, null),
                AHORA,
                QUIEN);
    }

    private static ActividadNoLectiva gestion(String horas) {
        return new ActividadNoLectiva(
                "AGRO",
                AFIN.identificacion(),
                AFIN.nombre(),
                "143-k",
                "Eventos",
                Componente.GESTION,
                null,
                null,
                new BigDecimal(horas),
                AHORA,
                QUIEN);
    }

    private static VersionDistributivo conActividades(ActividadNoLectiva... actividades) {
        return new VersionDistributivo(
                VERSION,
                1,
                EstadoDeVersion.EDITABLE,
                List.of(ParcialCarrera.nuevo("TDS")),
                List.of(),
                List.of(actividades));
    }

    private void conTodo(VersionDistributivo version) {
        when(datos.paralelo(PERIODO, ASIGNATURA, "A")).thenReturn(Optional.of(PARALELO));
        when(datos.docentesActivos()).thenReturn(List.of(AFIN, AJENO));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO)));
        when(afinidad.pesos(PERIODO)).thenReturn(Optional.of(PESOS));
        when(distributivos.vigenteDe(PERIODO)).thenReturn(Optional.of(version));
        when(distributivos.bloquearVigente(PERIODO)).thenReturn(Optional.of(version));
        when(actividades.reglas(PERIODO))
                .thenReturn(
                        Optional.of(
                                new ReglasDelPeriodo(
                                        new BigDecimal("40"),
                                        new BigDecimal("16"),
                                        Severidad.BLANDA)));
        when(actividades.proyectosYCargos(any(), eq(PERIODO)))
                .thenReturn(Optional.of(new ProyectosYCargosDelDocente(List.of(), List.of())));
    }

    private Propuesta guardada() {
        ArgumentCaptor<Propuesta> propuesta = ArgumentCaptor.forClass(Propuesta.class);
        verify(distributivos).guardarPropuesta(eq(VERSION), propuesta.capture());
        return propuesta.getValue();
    }

    private CambioDeDistributivo cambio() {
        ArgumentCaptor<CambioDeDistributivo> cambio =
                ArgumentCaptor.forClass(CambioDeDistributivo.class);
        verify(registro).registrar(cambio.capture());
        return cambio.getValue();
    }

    private void assertNoGuardoNada() {
        verify(distributivos, never()).guardarPropuesta(any(), any());
        verify(distributivos, never()).agregarParcial(any(), any());
        verify(registro, never()).registrar(any());
    }

    private static SolicitudDePropuesta solicitud(DocenteActivo docente, String texto) {
        return new SolicitudDePropuesta(
                PERIODO, ASIGNATURA, "A", docente.identificacion(), texto, TODAS, QUIEN);
    }

    private static VersionDistributivo version(Propuesta... propuestas) {
        return new VersionDistributivo(
                VERSION,
                1,
                EstadoDeVersion.EDITABLE,
                List.of(ParcialCarrera.nuevo("TDS")),
                List.of(propuestas));
    }

    private static VersionDistributivo enviado() {
        return new VersionDistributivo(
                VERSION,
                1,
                EstadoDeVersion.EDITABLE,
                List.of(new ParcialCarrera("TDS", EstadoDelParcial.ENVIADO)),
                List.of());
    }

    private static Propuesta excepcionDe(String docente, String texto) {
        return new Propuesta(
                ASIGNATURA,
                "A",
                "TDS",
                docente,
                "ANTERIOR",
                new Justificacion(TipoDeJustificacion.EXCEPCION, texto),
                AHORA,
                QUIEN);
    }

    private static Propuesta propuestaDe(String docente) {
        return new Propuesta(
                ASIGNATURA,
                "A",
                "TDS",
                docente,
                "ANTERIOR",
                new Justificacion(TipoDeJustificacion.AFINIDAD, null),
                AHORA,
                QUIEN);
    }

    private static AsignaturaParalelo paralelo(boolean retirada, boolean periodoCerrado) {
        return new AsignaturaParalelo(
                OFERTADA, "A", "TDS", new BigDecimal("4"), false, retirada, periodoCerrado);
    }

    private static AsignaturaParalelo deTroncoComun() {
        return new AsignaturaParalelo(OFERTADA, "A", "TDS", new BigDecimal("4"), true, false);
    }

    private static DocenteActivo docente(String id, int horas, String campo) {
        return new DocenteActivo(
                TipoDeIdentificacion.CEDULA,
                id,
                "DOCENTE " + id,
                Dedicacion.TC,
                horas,
                "C1",
                new FormacionDelDocente(
                        new TituloDeTercerNivel("Título", campo.substring(0, 2), campo),
                        List.of(new ElementoDeFormacion("Maestría", campo)),
                        List.of(),
                        List.of()));
    }

    // F11-H01, D-127: en el ajuste del Vicerrector valen las mismas reglas, y se validan antes de
    // crear la versión: una regla dura o la advertencia de RN-19 no crean versión ni ajuste.

    private static final UUID NUEVA = UUID.randomUUID();
    private static final Instant CREADO = Instant.parse("2026-10-01T15:00:00Z");
    private static final Instant INICIO = Instant.parse("2026-10-30T15:00:00Z");
    private final EtapaDelConsolidado etapas = mock(EtapaDelConsolidado.class);

    private ModoDelAjuste enAjuste() {
        when(distributivos.creadoEn(PERIODO)).thenReturn(Optional.of(CREADO));
        when(distributivos.motivoDe(PERIODO, 1)).thenReturn(Optional.empty());
        when(distributivos.creadaEn(PERIODO, 1)).thenReturn(Optional.empty());
        when(distributivos.crearVersionNueva(VERSION, MotivoDeVersion.AJUSTE, QUIEN, AHORA))
                .thenReturn(NUEVA);
        when(etapas.revisionParaAjustar(PERIODO, CREADO, Set.of("VICERRECTOR")))
                .thenReturn(new RevisionParaAjustar.Permitida(INICIO));
        return new ModoDelAjuste(
                PERIODO,
                QUIEN,
                Set.of("VICERRECTOR"),
                new MotivoDelAjuste("Corrección pedida por el Consejo"),
                distributivos,
                registro,
                etapas,
                AHORA);
    }

    private ResultadoDePropuesta ajustar(DocenteActivo docente, String texto) {
        return servicio.proponer(solicitud(docente, texto), Optional.of(enAjuste()));
    }

    private void assertNoAjusto() {
        verify(distributivos, never()).crearVersionNueva(any(), any(), any(), any());
        verify(distributivos, never()).guardarAjuste(any(), any());
        assertNoGuardoNada();
    }

    @Test
    void enAjuste_dadoUnDocenteSinHoras_cuandoSePropone_entoncesNoCreaVersionNiAjuste() {
        DocenteActivo sinHoras = docente("0109990030", 2, "061");
        conTodo(enviado());
        when(datos.docentesActivos()).thenReturn(List.of(sinHoras));

        assertThatThrownBy(() -> ajustar(sinHoras, null)).isInstanceOf(HorasExcedidas.class);
        assertNoAjusto();
    }

    @Test
    void enAjuste_dadoElTopeDeClase_cuandoSePropone_entoncesNoCreaVersionNiAjuste() {
        AsignaturaParalelo otro = enOtraCarrera("14");
        conTodo(
                new VersionDistributivo(
                        VERSION,
                        1,
                        EstadoDeVersion.EDITABLE,
                        List.of(new ParcialCarrera("TDS", EstadoDelParcial.ENVIADO)),
                        List.of(propuestaEn(otro))));
        when(datos.ofertaDelPeriodo(PERIODO)).thenReturn(Optional.of(List.of(PARALELO, otro)));
        conProyecto("INVESTIGACION");

        assertThatThrownBy(() -> ajustar(AFIN, null)).isInstanceOf(TopeDeClase.class);
        assertNoAjusto();
    }

    @Test
    void enAjuste_conRn19Dura_cuandoSePropone_entoncesNoCreaVersionNiAjuste() {
        conTodo(enviado());
        conRn19Dura();

        assertThatThrownBy(() -> ajustar(AJENO, TEXTO)).isInstanceOf(AfinidadInsuficiente.class);
        assertNoAjusto();
    }

    @Test
    void enAjuste_conRn19BlandaSinTexto_cuandoSePropone_entoncesAdvierteSinVersionNiAjuste() {
        conTodo(enviado());

        ResultadoDePropuesta resultado = ajustar(AJENO, null);

        assertThat(resultado.propuesta()).isEmpty();
        assertThat(resultado.advertencia().map(Inconsistencia::regla))
                .contains(ReglaDeAsignacion.RN_19);
        assertNoAjusto();
    }

    @Test
    void enAjuste_conRn19BlandaConTexto_cuandoSePropone_entoncesGuardaEnLaNuevaConSuAjuste() {
        // El parcial ya se envió: el ajuste no exige el parcial editable.
        conTodo(enviado());

        servicio.proponer(solicitud(AJENO, TEXTO), Optional.of(enAjuste()));

        verify(distributivos).crearVersionNueva(VERSION, MotivoDeVersion.AJUSTE, QUIEN, AHORA);
        ArgumentCaptor<Propuesta> propuesta = ArgumentCaptor.forClass(Propuesta.class);
        verify(distributivos).guardarPropuesta(eq(NUEVA), propuesta.capture());
        assertThat(propuesta.getValue().justificacion())
                .isEqualTo(new Justificacion(TipoDeJustificacion.EXCEPCION, TEXTO));
        verify(distributivos).guardarAjuste(eq(NUEVA), any());
        assertThat(cambio().accion()).isEqualTo(CambioDeDistributivo.Accion.DISTRIBUTIVO_AJUSTADO);
    }
}
