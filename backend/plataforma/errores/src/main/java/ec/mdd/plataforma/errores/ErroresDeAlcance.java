package ec.mdd.plataforma.errores;

import ec.mdd.plataforma.errores.nucleo.CarreraSinIndicar;
import ec.mdd.plataforma.errores.nucleo.CatalogoDeErrores;
import ec.mdd.plataforma.errores.nucleo.CodigosComunes;
import ec.mdd.plataforma.errores.nucleo.EntradaCatalogo;
import ec.mdd.plataforma.errores.nucleo.UnidadSinIndicar;
import java.util.List;

/** El coordinador sin carrera y el gestor sin unidad, con su código común (D-64, D-124). */
public final class ErroresDeAlcance implements CatalogoDeErrores {

    @Override
    public List<EntradaCatalogo> entradas() {
        return List.of(
                new EntradaCatalogo(CarreraSinIndicar.class, CodigosComunes.CARRERA_SIN_INDICAR),
                new EntradaCatalogo(UnidadSinIndicar.class, CodigosComunes.UNIDAD_SIN_INDICAR));
    }
}
