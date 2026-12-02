package ec.mdd.reporting.adaptadores.entrada;

import ec.mdd.reporting.adaptadores.entrada.api.Acuse;
import ec.mdd.reporting.adaptadores.entrada.api.AcuseDeUnDocente;
import ec.mdd.reporting.adaptadores.entrada.api.AcuseDelDocente;
import ec.mdd.reporting.adaptadores.entrada.api.Componente;
import ec.mdd.reporting.adaptadores.entrada.api.DatosDelDocente;
import ec.mdd.reporting.adaptadores.entrada.api.Dedicacion;
import ec.mdd.reporting.adaptadores.entrada.api.DocenteDeLaVersion;
import ec.mdd.reporting.adaptadores.entrada.api.DocentesDelPeriodo;
import ec.mdd.reporting.adaptadores.entrada.api.EstadoDelAcuse;
import ec.mdd.reporting.adaptadores.entrada.api.FilaDeActividad;
import ec.mdd.reporting.adaptadores.entrada.api.FilaDeAsignatura;
import ec.mdd.reporting.adaptadores.entrada.api.FilaDelDocente;
import ec.mdd.reporting.adaptadores.entrada.api.HorasPorComponente;
import ec.mdd.reporting.adaptadores.entrada.api.Publicacion;
import ec.mdd.reporting.adaptadores.entrada.api.ReporteGeneral;
import ec.mdd.reporting.adaptadores.entrada.api.ReporteIndividual;
import ec.mdd.reporting.adaptadores.entrada.api.SeguimientoDeAcuses;
import ec.mdd.reporting.adaptadores.entrada.api.SeguimientoDeAcusesResumen;
import ec.mdd.reporting.puertos.entrada.ConsultarReportes;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.ZoneOffset;

/**
 * Pasa los tipos del dominio de Reporting a los del contrato (principio IV). Los nombres coinciden
 * con los del dominio, así que estos se escriben con su paquete.
 */
final class RespuestasDeReporting {

    private RespuestasDeReporting() {}

    static Publicacion publicacion(ec.mdd.reporting.dominio.Publicacion publicacion) {
        return new Publicacion(
                publicacion.periodo(),
                publicacion.version(),
                publicacion.hash(),
                publicacion.publicadaEn().atOffset(ZoneOffset.UTC),
                publicacion.publicadaPor(),
                publicacion.enReforma());
    }

    static DocentesDelPeriodo docentes(ConsultarReportes.DocentesDelPeriodo docentes) {
        return new DocentesDelPeriodo(
                publicacion(docentes.publicacion()),
                docentes.docentes().stream()
                        .map(una -> new DocenteDeLaVersion(una.identificacion(), una.nombre()))
                        .toList());
    }

    static ReporteIndividual reporte(ec.mdd.reporting.dominio.ReporteIndividual reporte) {
        DatosDelDocente docente =
                new DatosDelDocente(reporte.docente().identificacion(), reporte.docente().nombre());
        reporte.docente()
                .dedicacion()
                .ifPresent(una -> docente.dedicacion(Dedicacion.fromValue(una.name())));
        reporte.docente().horasContratadas().ifPresent(docente::horasContratadas);
        return new ReporteIndividual(
                publicacion(reporte.publicacion()),
                docente,
                reporte.asignaturas().stream()
                        .map(
                                una ->
                                        new FilaDeAsignatura(
                                                una.carrera(),
                                                una.codigo(),
                                                una.nombre(),
                                                una.paralelo(),
                                                horas(una.horas())))
                        .toList(),
                reporte.actividades().stream()
                        .map(
                                una ->
                                        new FilaDeActividad(
                                                        Componente.fromValue(
                                                                una.componente().name()),
                                                        una.codigo(),
                                                        una.nombre(),
                                                        horas(una.horas()))
                                                .unidad(una.unidad().orElse(null)))
                        .toList(),
                horasPorComponente(reporte.horas()),
                reporte.generadoPor(),
                reporte.generadoEn().atOffset(ZoneOffset.UTC));
    }

    static ReporteGeneral reporteGeneral(ec.mdd.reporting.dominio.ReporteGeneral reporte) {
        return new ReporteGeneral(
                publicacion(reporte.publicacion()),
                reporte.docentes().stream().map(RespuestasDeReporting::fila).toList(),
                horasPorComponente(reporte.totales()),
                reporte.generadoPor(),
                reporte.generadoEn().atOffset(ZoneOffset.UTC));
    }

    private static FilaDelDocente fila(ec.mdd.reporting.dominio.FilaDelDocente fila) {
        FilaDelDocente respuesta =
                new FilaDelDocente(
                        fila.identificacion(), fila.nombre(), horasPorComponente(fila.horas()));
        fila.dedicacion().ifPresent(una -> respuesta.dedicacion(Dedicacion.fromValue(una.name())));
        return respuesta;
    }

    private static HorasPorComponente horasPorComponente(
            ec.mdd.reporting.dominio.HorasPorComponente horas) {
        return new HorasPorComponente(
                horas(horas.clase()),
                horas(horas.otrasDocencia()),
                horas(horas.investigacion()),
                horas(horas.vinculacion()),
                horas(horas.gestion()),
                horas(horas.total()));
    }

    // Con dos decimales, como el PDF y el CSV. El dominio ya exige que no tengan más.
    private static BigDecimal horas(BigDecimal horas) {
        return horas.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Un acuse registrado (F21-H02, D-123). Sin el hash de la versión, que queda en la base. */
    static Acuse acuse(ec.mdd.reporting.dominio.Acuse acuse) {
        return new Acuse(
                acuse.periodo(),
                acuse.version(),
                acuse.identificacion(),
                acuse.registradoEn().atOffset(ZoneOffset.UTC),
                acuse.usuario());
    }

    /** El estado del acuse del docente de la sesión (F21-H02, D-123). */
    static EstadoDelAcuse estado(ec.mdd.reporting.dominio.EstadoDelAcuse estado) {
        return new EstadoDelAcuse(estado.publicacion().version())
                .acuse(estado.acuse().map(RespuestasDeReporting::delDocente).orElse(null))
                .anterior(estado.anterior().map(RespuestasDeReporting::delDocente).orElse(null));
    }

    /** El seguimiento de los acuses (F21-H02, D-123), con su resumen. */
    static SeguimientoDeAcuses seguimiento(
            ec.mdd.reporting.dominio.SeguimientoDeAcuses seguimiento) {
        return new SeguimientoDeAcuses(
                publicacion(seguimiento.publicacion()),
                new SeguimientoDeAcusesResumen(
                        seguimiento.acusados(), seguimiento.pendientes(), seguimiento.total()),
                seguimiento.docentes().stream()
                        .map(
                                fila ->
                                        new AcuseDeUnDocente(fila.identificacion(), fila.nombre())
                                                .acuse(
                                                        fila.acuse()
                                                                .map(
                                                                        RespuestasDeReporting
                                                                                ::delDocente)
                                                                .orElse(null))
                                                .anterior(
                                                        fila.anterior()
                                                                .map(
                                                                        RespuestasDeReporting
                                                                                ::delDocente)
                                                                .orElse(null)))
                        .toList());
    }

    private static AcuseDelDocente delDocente(ec.mdd.reporting.dominio.Acuse acuse) {
        return new AcuseDelDocente(acuse.version(), acuse.registradoEn().atOffset(ZoneOffset.UTC));
    }
}
