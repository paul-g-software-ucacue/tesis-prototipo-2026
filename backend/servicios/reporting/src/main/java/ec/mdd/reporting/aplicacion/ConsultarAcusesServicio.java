package ec.mdd.reporting.aplicacion;

import ec.mdd.reporting.dominio.ContenidoInconsistente;
import ec.mdd.reporting.dominio.DocentesDeLaVersion;
import ec.mdd.reporting.dominio.EstadoDelAcuse;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.SeguimientoDeAcuses;
import ec.mdd.reporting.puertos.entrada.ConsultarAcuses;
import ec.mdd.reporting.puertos.salida.Acuses;
import ec.mdd.reporting.puertos.salida.ContenidoDeLaVersion;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import ec.mdd.reporting.puertos.salida.PublicacionesDelDistributivo;
import java.util.Comparator;
import java.util.List;

/**
 * El estado del acuse del docente y el seguimiento de los acuses (F21-H02, D-123). Solo lee: no
 * deja entrada en la bitácora (FR-017). Los docentes del seguimiento son los del contenido
 * congelado de la versión vigente (D-117), los mismos del reporte general.
 */
public final class ConsultarAcusesServicio implements ConsultarAcuses {

    private final LecturaDelAcuse lectura;
    private final PublicacionesDelDistributivo publicaciones;
    private final ContenidoDeLaVersion contenido;
    private final Acuses acuses;

    /**
     * @param cuentas la identificación de la cuenta, de Usuarios
     * @param publicaciones las publicaciones vigentes, de Aprobación
     * @param contenido el contenido congelado, de Generación
     * @param acuses los acuses registrados
     */
    public ConsultarAcusesServicio(
            IdentificacionDeCuentas cuentas,
            PublicacionesDelDistributivo publicaciones,
            ContenidoDeLaVersion contenido,
            Acuses acuses) {
        this.lectura = new LecturaDelAcuse(cuentas, publicaciones, contenido);
        this.publicaciones = publicaciones;
        this.contenido = contenido;
        this.acuses = acuses;
    }

    @Override
    public EstadoDelAcuse mio(String periodo, String usuario) {
        LecturaDelAcuse.DelDocente docente = lectura.leer(periodo, usuario);
        return EstadoDelAcuse.de(
                docente.publicacion(), acuses.delDocente(periodo, docente.identificacion()));
    }

    /** En el mismo orden que las de «Reportes» y «Mi distributivo». */
    @Override
    public List<Publicacion> publicaciones() {
        return publicaciones.vigentes().stream()
                .sorted(
                        Comparator.comparing(Publicacion::publicadaEn)
                                .reversed()
                                .thenComparing(Publicacion::periodo))
                .toList();
    }

    @Override
    public SeguimientoDeAcuses seguimiento(String periodo) {
        Publicacion publicacion = lectura.vigente(periodo);
        DocentesDeLaVersion docentes =
                contenido
                        .docentes(periodo, publicacion.version())
                        .orElseThrow(
                                () ->
                                        new ContenidoInconsistente(
                                                "Generación no tiene la versión publicada "
                                                        + publicacion.version()
                                                        + " del periodo "
                                                        + periodo
                                                        + "."));
        return SeguimientoDeAcuses.de(publicacion, docentes, acuses.delPeriodo(periodo));
    }
}
