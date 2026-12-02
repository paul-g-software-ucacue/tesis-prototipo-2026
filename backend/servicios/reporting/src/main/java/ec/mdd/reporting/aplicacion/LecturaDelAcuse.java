package ec.mdd.reporting.aplicacion;

import ec.mdd.reporting.dominio.CuentaSinDocente;
import ec.mdd.reporting.dominio.DocenteSinDistributivo;
import ec.mdd.reporting.dominio.Publicacion;
import ec.mdd.reporting.dominio.SinPublicacion;
import ec.mdd.reporting.puertos.salida.ContenidoDeLaVersion;
import ec.mdd.reporting.puertos.salida.IdentificacionDeCuentas;
import ec.mdd.reporting.puertos.salida.PublicacionesDelDistributivo;

/**
 * Lo que el acuse y su estado leen antes de nada, con los mismos errores que «Mi distributivo»
 * (FR-007): la identificación de la cuenta, la publicación vigente del periodo y que el docente
 * tenga carga en ella. La carga se comprueba con el contenido del docente, sin verificar el hash
 * del contenido como el reporte individual: si no coincidiera, «Mi distributivo» ya muestra el
 * error y no ofrece el acuse (desviación aceptada, specs/063-acuse-recibo/tasks.md T011).
 */
final class LecturaDelAcuse {

    private final IdentificacionDeCuentas cuentas;
    private final PublicacionesDelDistributivo publicaciones;
    private final ContenidoDeLaVersion contenido;

    LecturaDelAcuse(
            IdentificacionDeCuentas cuentas,
            PublicacionesDelDistributivo publicaciones,
            ContenidoDeLaVersion contenido) {
        this.cuentas = cuentas;
        this.publicaciones = publicaciones;
        this.contenido = contenido;
    }

    /** La identificación del docente de la cuenta y la versión vigente en la que tiene carga. */
    DelDocente leer(String periodo, String usuario) {
        String identificacion =
                cuentas.de(usuario).orElseThrow(() -> new CuentaSinDocente(usuario));
        Publicacion publicacion = vigente(periodo);
        if (contenido.contenido(periodo, publicacion.version(), identificacion).isEmpty()) {
            throw new DocenteSinDistributivo(periodo, publicacion.version());
        }
        return new DelDocente(identificacion, publicacion);
    }

    /** La publicación vigente del periodo; sin ella, {@link SinPublicacion}. */
    Publicacion vigente(String periodo) {
        return publicaciones.vigentes().stream()
                .filter(una -> una.periodo().equals(periodo))
                .findFirst()
                .orElseThrow(() -> new SinPublicacion(periodo));
    }

    /**
     * @param identificacion la del docente de la cuenta
     * @param publicacion la versión vigente en la que tiene carga
     */
    record DelDocente(String identificacion, Publicacion publicacion) {}
}
