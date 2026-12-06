package ec.mdd.dashboard.adaptadores.salida;

import ec.mdd.dashboard.puertos.salida.NombresDeUsuarios;
import ec.mdd.plataforma.eventos.ConsultasEntreProcesos;
import java.net.URI;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Los nombres de las cuentas, por la ruta interna de Usuarios (D-132): {@code
 * /interno/usuarios/nombres?usuario=…}, de 200 en 200.
 */
public final class NombresDesdeUsuarios implements NombresDeUsuarios {

    static final int POR_CONSULTA = 200;

    private final ConsultasEntreProcesos consultas;
    private final URI identidad;

    /**
     * Crea el adaptador.
     *
     * @param consultas el cliente entre procesos, con su plazo
     * @param identidad la dirección del proceso {@code identidad}
     */
    public NombresDesdeUsuarios(ConsultasEntreProcesos consultas, URI identidad) {
        this.consultas = consultas;
        this.identidad = identidad;
    }

    @Override
    public Map<String, String> nombres(List<String> usuarios) {
        Map<String, String> nombres = new HashMap<>();
        for (int desde = 0; desde < usuarios.size(); desde += POR_CONSULTA) {
            List<String> tanda =
                    usuarios.subList(desde, Math.min(usuarios.size(), desde + POR_CONSULTA));
            URI ruta =
                    UriComponentsBuilder.fromUri(identidad)
                            .pathSegment("interno", "usuarios", "nombres")
                            .queryParam("usuario", tanda.toArray())
                            .encode()
                            .build()
                            .toUri();
            Lectura.de(
                    "Usuarios",
                    () -> {
                        for (NombreDeUsuario uno :
                                consultas
                                        .obtener(ruta, NombreDeUsuario[].class)
                                        .orElseThrow(
                                                () ->
                                                        new IllegalStateException(
                                                                "Usuarios no publica los nombres"))) {
                            nombres.put(
                                    Objects.requireNonNull(uno.usuario(), "usuario"),
                                    Objects.requireNonNull(uno.nombre(), "nombre"));
                        }
                        return nombres;
                    });
        }
        return Map.copyOf(nombres);
    }

    record NombreDeUsuario(String usuario, String nombre) {}
}
