package ec.mdd.firma.puertos.entrada;

import java.util.Objects;
import java.util.Optional;

/**
 * Quién pide el PDF del parcial y qué carreras alcanza (F09-H01, D-64), según su token.
 *
 * @param usuario el nombre de usuario
 * @param carreraQueLee la carrera a la que se limita al leer; vacía si lee todas
 * @param apruebaLaOferta si tiene «Oferta: aprobación»
 * @param carreraQueAprueba la carrera a la que se limita al aprobar; vacía si aprueba todas o no
 *     aprueba
 */
public record QuienPideElPdf(
        String usuario,
        Optional<String> carreraQueLee,
        boolean apruebaLaOferta,
        Optional<String> carreraQueAprueba) {

    /** Exige los datos. */
    public QuienPideElPdf {
        Objects.requireNonNull(usuario, "usuario");
        Objects.requireNonNull(carreraQueLee, "carreraQueLee");
        Objects.requireNonNull(carreraQueAprueba, "carreraQueAprueba");
    }

    /** Si lee el PDF de esa carrera. */
    public boolean lee(String carrera) {
        return carreraQueLee.map(carrera::equals).orElse(true);
    }

    /** Si puede pedir «Generar el PDF» de esa carrera. */
    public boolean genera(String carrera) {
        return apruebaLaOferta && carreraQueAprueba.map(carrera::equals).orElse(true);
    }
}
