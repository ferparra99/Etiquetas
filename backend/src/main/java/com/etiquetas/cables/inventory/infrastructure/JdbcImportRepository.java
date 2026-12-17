package com.etiquetas.cables.inventory.infrastructure;

import com.etiquetas.cables.inventory.domain.model.ImportIssue;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import com.etiquetas.cables.inventory.domain.port.ImportRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcImportRepository implements ImportRepository {

    static final String START = """
            INSERT INTO importacion (proyecto_id, archivo_nombre) VALUES (:proyectoId, :archivo) RETURNING id
            """;
    static final String ADD_ISSUE = """
            INSERT INTO importacion_error (importacion_id, fila, columna, dato_crudo, mensaje)
            VALUES (:importacionId, :fila, :columna, :dato, :mensaje)
            """;
    static final String FINISH = """
            UPDATE importacion
            SET estado = :estado, total_filas = :total, filas_ok = :ok, filas_error = :errores, finalizado = now()
            WHERE id = :id
            """;
    private static final String SELECT = """
            SELECT id, archivo_nombre, estado, total_filas, filas_ok, filas_error, creado, finalizado
            FROM importacion WHERE proyecto_id = :proyectoId
            """;
    static final String FIND = SELECT + " AND id = :id";
    static final String LATEST = SELECT + " ORDER BY creado DESC, id DESC LIMIT :limite";
    static final String ISSUES = """
            SELECT fila, columna, dato_crudo, mensaje FROM importacion_error
            WHERE importacion_id = :id ORDER BY fila, id LIMIT :limite
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcImportRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long start(long projectId, String fileName) {
        Long id = jdbc.queryForObject(START, Map.of("proyectoId", projectId, "archivo", fileName), Long.class);
        return id;
    }

    @Override
    public void addIssues(long importId, List<ImportIssue> issues) {
        SqlParameterSource[] batch = issues.stream().map(issue -> new MapSqlParameterSource()
                .addValue("importacionId", importId).addValue("fila", issue.fila())
                .addValue("columna", issue.columna()).addValue("dato", issue.datoCrudo())
                .addValue("mensaje", truncate(issue.mensaje(), 300))).toArray(SqlParameterSource[]::new);
        if (batch.length > 0) {
            jdbc.batchUpdate(ADD_ISSUE, batch);
        }
    }

    @Override
    public void finish(long importId, String estado, int total, int ok, int errors) {
        jdbc.update(FINISH, Map.of("id", importId, "estado", estado, "total", total, "ok", ok, "errores", errors));
    }

    @Override
    public Optional<ImportSummary> find(long projectId, long importId) {
        return jdbc.query(FIND, Map.of("proyectoId", projectId, "id", importId), JdbcImportRepository::mapSummary)
                .stream().findFirst();
    }

    @Override
    public List<ImportSummary> latest(long projectId, int limit) {
        return jdbc.query(LATEST, Map.of("proyectoId", projectId, "limite", limit), JdbcImportRepository::mapSummary);
    }

    @Override
    public List<ImportIssue> issues(long importId, int limit) {
        return jdbc.query(ISSUES, Map.of("id", importId, "limite", limit), (rs, n) -> new ImportIssue(
                rs.getInt("fila"), rs.getString("columna"), rs.getString("dato_crudo"), rs.getString("mensaje")));
    }

    private static ImportSummary mapSummary(ResultSet rs, int rowNum) throws SQLException {
        Timestamp finished = rs.getTimestamp("finalizado");
        return new ImportSummary(rs.getLong("id"), rs.getString("archivo_nombre"), rs.getString("estado"),
                rs.getInt("total_filas"), rs.getInt("filas_ok"), rs.getInt("filas_error"),
                rs.getTimestamp("creado").toInstant(), finished == null ? null : finished.toInstant());
    }

    private static String truncate(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }
}
