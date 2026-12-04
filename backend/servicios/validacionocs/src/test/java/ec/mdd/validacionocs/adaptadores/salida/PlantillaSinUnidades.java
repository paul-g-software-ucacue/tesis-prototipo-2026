package ec.mdd.validacionocs.adaptadores.salida;

import ec.mdd.validacionocs.puertos.salida.PlantillaDelFlujo;

/**
 * La plantilla por defecto con {@code BORRADOR_UNIDADES} desactivada, como la puede cargar una
 * institución (FR-001 de F08-H02). Desde D-125 la etapa viene activa; las pruebas del flujo que
 * miran lo que pasa desde la consolidación en adelante parten de esta, y la etapa de unidades tiene
 * sus propias pruebas con la plantilla real.
 */
public final class PlantillaSinUnidades implements PlantillaDelFlujo {

    private final String texto =
            new PlantillaEnRecursos()
                    .texto()
                    .replaceFirst("(BORRADOR_UNIDADES:\\s*\\n\\s*activa:) true", "$1 false");

    @Override
    public String texto() {
        return texto;
    }
}
