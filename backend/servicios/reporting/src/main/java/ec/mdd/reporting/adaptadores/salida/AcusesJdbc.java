package ec.mdd.reporting.adaptadores.salida;

import ec.mdd.reporting.dominio.Acuse;
import ec.mdd.reporting.puertos.salida.Acuses;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Los acuses en {@code reporting.acuse} (V4, F21-H02, D-123). El insert no falla si ya hay un acuse
 * del docente en esa versión ({@code on conflict do nothing}): con dos pedidos a la vez, el segundo
 * espera al primero y no inserta, y entonces se lee el que quedó.
 */
public final class AcusesJdbc implements Acuses {

    private static final String COLUMNAS =
            "id, periodo, version, hash_version, identificacion, usuario, registrado_en";

    private static final String GUARDAR =
            "INSERT INTO reporting.acuse ("
                    + COLUMNAS
                    + ") VALUES (:id, :periodo, :version, :hash, :identificacion, :usuario,"
                    + " :momento) ON CONFLICT (periodo, version, identificacion) DO NOTHING";

    private static final String EXISTENTE =
            "SELECT "
                    + COLUMNAS
                    + " FROM reporting.acuse WHERE periodo = :periodo AND version = :version"
                    + " AND identificacion = :identificacion";

    private static final String DEL_PERIODO =
            "SELECT "
                    + COLUMNAS
                    + " FROM reporting.acuse WHERE periodo = :periodo"
                    + " ORDER BY identificacion, version DESC";

    private static final String DEL_DOCENTE =
            "SELECT "
                    + COLUMNAS
                    + " FROM reporting.acuse WHERE periodo = :periodo"
                    + " AND identificacion = :identificacion ORDER BY version DESC";

    private final JdbcClient jdbc;

    /** Repositorio sobre el {@link JdbcClient} del proceso. */
    public AcusesJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Acuse> guardarSiNoExiste(Acuse acuse) {
        int insertadas =
                jdbc.sql(GUARDAR)
                        .param("id", acuse.id())
                        .param("periodo", acuse.periodo())
                        .param("version", acuse.version())
                        .param("hash", acuse.hashVersion())
                        .param("identificacion", acuse.identificacion())
                        .param("usuario", acuse.usuario())
                        .param("momento", Timestamp.from(acuse.registradoEn()))
                        .update();
        if (insertadas == 1) {
            return Optional.empty();
        }
        return jdbc.sql(EXISTENTE)
                .param("periodo", acuse.periodo())
                .param("version", acuse.version())
                .param("identificacion", acuse.identificacion())
                .query(AcusesJdbc::fila)
                .optional();
    }

    @Override
    public List<Acuse> delPeriodo(String periodo) {
        return jdbc.sql(DEL_PERIODO).param("periodo", periodo).query(AcusesJdbc::fila).list();
    }

    @Override
    public List<Acuse> delDocente(String periodo, String identificacion) {
        return jdbc.sql(DEL_DOCENTE)
                .param("periodo", periodo)
                .param("identificacion", identificacion)
                .query(AcusesJdbc::fila)
                .list();
    }

    private static Acuse fila(ResultSet fila, int numero) throws SQLException {
        return new Acuse(
                fila.getObject("id", UUID.class),
                fila.getString("periodo"),
                fila.getInt("version"),
                fila.getString("hash_version"),
                fila.getString("identificacion"),
                fila.getString("usuario"),
                fila.getTimestamp("registrado_en").toInstant());
    }
}
