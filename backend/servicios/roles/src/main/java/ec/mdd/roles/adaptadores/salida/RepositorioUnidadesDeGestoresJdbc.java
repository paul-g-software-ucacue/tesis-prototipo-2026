package ec.mdd.roles.adaptadores.salida;

import ec.mdd.roles.puertos.salida.RepositorioUnidadesDeGestores;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.simple.JdbcClient;

/** La unidad de cada gestor en el esquema {@code roles}. */
public final class RepositorioUnidadesDeGestoresJdbc implements RepositorioUnidadesDeGestores {

    private static final String TODAS =
            "SELECT nombre_usuario, unidad FROM roles.unidad_de_gestor"
                    + " ORDER BY nombre_usuario";

    private static final String DE_UN_USUARIO =
            "SELECT unidad FROM roles.unidad_de_gestor WHERE nombre_usuario = :usuario";

    private static final String GUARDAR =
            "INSERT INTO roles.unidad_de_gestor"
                    + " (nombre_usuario, unidad, indicada_en, indicada_por)"
                    + " VALUES (:usuario, :unidad, :momento, :quien)"
                    + " ON CONFLICT (nombre_usuario) DO UPDATE SET unidad = EXCLUDED.unidad,"
                    + " indicada_en = EXCLUDED.indicada_en, indicada_por = EXCLUDED.indicada_por";

    private static final String QUITAR =
            "DELETE FROM roles.unidad_de_gestor WHERE nombre_usuario = :usuario";

    private final JdbcClient jdbc;

    /** Recibe el {@link JdbcClient} del proceso. */
    public RepositorioUnidadesDeGestoresJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<String, String> todas() {
        Map<String, String> unidades = new LinkedHashMap<>();
        RowCallbackHandler fila =
                resultado ->
                        unidades.put(
                                resultado.getString("nombre_usuario"),
                                resultado.getString("unidad"));
        jdbc.sql(TODAS).query(fila);
        return unidades;
    }

    @Override
    public Optional<String> de(String usuario) {
        return jdbc.sql(DE_UN_USUARIO).param("usuario", usuario).query(String.class).optional();
    }

    @Override
    public void guardar(String usuario, String unidad, String quien, Instant momento) {
        jdbc.sql(GUARDAR)
                .param("usuario", usuario)
                .param("unidad", unidad)
                .param("quien", quien)
                .param("momento", Timestamp.from(momento))
                .update();
    }

    @Override
    public boolean quitar(String usuario) {
        return jdbc.sql(QUITAR).param("usuario", usuario).update() > 0;
    }
}
