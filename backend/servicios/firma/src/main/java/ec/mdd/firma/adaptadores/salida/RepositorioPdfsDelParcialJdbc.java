package ec.mdd.firma.adaptadores.salida;

import ec.mdd.firma.dominio.EnvioDelParcial;
import ec.mdd.firma.dominio.EstadoDeGeneracion;
import ec.mdd.firma.dominio.GeneracionDelPdfDelParcial;
import ec.mdd.firma.dominio.PdfDelParcial;
import ec.mdd.firma.puertos.salida.RepositorioPdfsDelParcial;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * Las generaciones y los PDF del parcial en el esquema {@code firma} (F09-H01, V8). La generación
 * cambia de estado; el PDF solo se inserta: el rol del proceso no puede cambiarlo ni borrarlo.
 */
public final class RepositorioPdfsDelParcialJdbc implements RepositorioPdfsDelParcial {

    private static final String GENERACION =
            "SELECT g.envio, g.periodo, g.carrera, g.version, g.hash_parcial, g.enviado_por,"
                    + " g.enviado_en, g.estado, g.motivo, g.pedida_por, g.actualizada_en"
                    + " FROM firma.generacion_pdf_parcial g";

    private static final String CON_PDF =
            "SELECT g.envio, g.periodo, g.carrera, g.version, g.hash_parcial, g.enviado_por,"
                    + " g.enviado_en, g.estado, g.motivo, g.pedida_por, g.actualizada_en,"
                    + " p.sha256, p.archivo, p.tamano, p.paginas, p.generado_en"
                    + " FROM firma.generacion_pdf_parcial g"
                    + " LEFT JOIN firma.pdf_parcial p ON p.envio = g.envio";

    private final JdbcClient jdbc;

    /** Repositorio sobre el {@link JdbcClient} del proceso. */
    public RepositorioPdfsDelParcialJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void crearSiNoExiste(GeneracionDelPdfDelParcial nueva) {
        EnvioDelParcial envio = nueva.envio();
        jdbc.sql(
                        "INSERT INTO firma.generacion_pdf_parcial (envio, periodo, carrera,"
                                + " version, hash_parcial, enviado_por, enviado_en, estado,"
                                + " motivo, pedida_por, actualizada_en) VALUES (:envio,"
                                + " :periodo, :carrera, :version, :hash, :enviadoPor,"
                                + " :enviadoEn, :estado, :motivo, :pedidaPor, :actualizadaEn)"
                                + " ON CONFLICT (envio) DO NOTHING")
                .param("envio", envio.envio())
                .param("periodo", envio.periodo())
                .param("carrera", envio.carrera())
                .param("version", envio.version())
                .param("hash", envio.hashParcial())
                .param("enviadoPor", envio.enviadoPor())
                .param("enviadoEn", Timestamp.from(envio.enviadoEn()))
                .param("estado", nueva.estado().name())
                .param("motivo", nueva.motivo().orElse(null))
                .param("pedidaPor", nueva.pedidaPor())
                .param("actualizadaEn", Timestamp.from(nueva.actualizadaEn()))
                .update();
    }

    @Override
    public Optional<GeneracionDelPdfDelParcial> bloquear(UUID envio) {
        return jdbc.sql(GENERACION + " WHERE g.envio = :envio FOR UPDATE")
                .param("envio", envio)
                .query(RepositorioPdfsDelParcialJdbc::generacion)
                .optional();
    }

    @Override
    public void guardar(GeneracionDelPdfDelParcial generacion) {
        jdbc.sql(
                        "UPDATE firma.generacion_pdf_parcial SET estado = :estado,"
                                + " motivo = :motivo, pedida_por = :pedidaPor,"
                                + " actualizada_en = :actualizadaEn WHERE envio = :envio")
                .param("envio", generacion.envio().envio())
                .param("estado", generacion.estado().name())
                .param("motivo", generacion.motivo().orElse(null))
                .param("pedidaPor", generacion.pedidaPor())
                .param("actualizadaEn", Timestamp.from(generacion.actualizadaEn()))
                .update();
    }

    @Override
    public void registrar(PdfDelParcial pdf) {
        // Los datos del envío se copian de su generación, para que el registro se lea solo.
        int filas =
                jdbc.sql(
                                "INSERT INTO firma.pdf_parcial (envio, periodo, carrera, version,"
                                        + " hash_parcial, sha256, archivo, tamano, paginas,"
                                        + " generado_en) SELECT envio, periodo, carrera, version,"
                                        + " hash_parcial, :sha256, :archivo, :tamano, :paginas,"
                                        + " :generadoEn FROM firma.generacion_pdf_parcial"
                                        + " WHERE envio = :envio")
                        .param("envio", pdf.envio())
                        .param("sha256", pdf.sha256())
                        .param("archivo", pdf.archivo())
                        .param("tamano", pdf.tamano())
                        .param("paginas", pdf.paginas())
                        .param("generadoEn", Timestamp.from(pdf.generadoEn()))
                        .update();
        if (filas != 1) {
            throw new IllegalStateException("El envío " + pdf.envio() + " no tiene generación");
        }
    }

    @Override
    public List<Fila> delPeriodo(String periodo, Optional<String> carrera) {
        return jdbc.sql(
                        CON_PDF
                                + " WHERE g.periodo = :periodo"
                                + " AND (CAST(:carrera AS varchar) IS NULL OR g.carrera = :carrera)"
                                + " ORDER BY g.carrera, g.enviado_en DESC, g.envio")
                .param("periodo", periodo)
                .param("carrera", carrera.orElse(null))
                .query(RepositorioPdfsDelParcialJdbc::fila)
                .list();
    }

    @Override
    public Optional<Fila> de(UUID envio) {
        return jdbc.sql(CON_PDF + " WHERE g.envio = :envio")
                .param("envio", envio)
                .query(RepositorioPdfsDelParcialJdbc::fila)
                .optional();
    }

    private static Fila fila(ResultSet fila, int numero) throws SQLException {
        GeneracionDelPdfDelParcial generacion = generacion(fila, numero);
        String sha256 = fila.getString("sha256");
        Optional<PdfDelParcial> pdf =
                sha256 == null
                        ? Optional.empty()
                        : Optional.of(
                                new PdfDelParcial(
                                        generacion.envio().envio(),
                                        sha256,
                                        fila.getString("archivo"),
                                        fila.getInt("tamano"),
                                        fila.getInt("paginas"),
                                        fila.getTimestamp("generado_en").toInstant()));
        return new Fila(generacion, pdf);
    }

    private static GeneracionDelPdfDelParcial generacion(ResultSet fila, int numero)
            throws SQLException {
        EnvioDelParcial envio =
                new EnvioDelParcial(
                        fila.getObject("envio", UUID.class),
                        fila.getString("periodo"),
                        fila.getString("carrera"),
                        fila.getInt("version"),
                        fila.getString("hash_parcial"),
                        fila.getString("enviado_por"),
                        fila.getTimestamp("enviado_en").toInstant());
        return GeneracionDelPdfDelParcial.de(
                envio,
                EstadoDeGeneracion.valueOf(fila.getString("estado")),
                Optional.ofNullable(fila.getString("motivo")),
                fila.getString("pedida_por"),
                fila.getTimestamp("actualizada_en").toInstant());
    }
}
