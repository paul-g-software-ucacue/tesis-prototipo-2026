package ec.mdd.usuarios.adaptadores.entrada;

import ec.mdd.usuarios.adaptadores.entrada.api.NombreDeUsuario;
import ec.mdd.usuarios.adaptadores.entrada.api.NombresApi;
import ec.mdd.usuarios.puertos.entrada.ConsultarNombres;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Los nombres de varias cuentas, solo entre procesos (D-132). */
@RestController
class NombresControlador implements NombresApi {

    private final ConsultarNombres consultar;

    NombresControlador(ConsultarNombres consultar) {
        this.consultar = consultar;
    }

    @Override
    public ResponseEntity<List<NombreDeUsuario>> consultarNombresDeUsuarios(List<String> usuario) {
        return ResponseEntity.ok(
                consultar.de(usuario).stream()
                        .map(uno -> new NombreDeUsuario(uno.usuario(), uno.nombre()))
                        .toList());
    }
}
