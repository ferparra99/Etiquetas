package com.etiquetas.cables.cable.infrastructure.persistence;

import com.etiquetas.cables.cable.domain.model.Cable;
import com.etiquetas.cables.cable.domain.port.CableRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Lee las marquillas con sus dos primeros extremos (1 = origen, 2 = destino) y los resume para la consulta.
 * Un extremo se describe por su equipo; si no hay, por su ubicación; si no, por el texto impreso.
 */
@Repository
public class JdbcCableRepository implements CableRepository {

    static final String UNREGISTERED = "Sin registrar";
    private static final String SEPARATOR = " · ";

    static final String SELECT_CABLES = """
            SELECT m.id, m.codigo, tc.nombre AS tipo_cable, m.medio,
                   e1.texto_original AS o_texto, e1.detalle AS o_detalle,
                   q1.codigo AS o_equipo, tq1.nombre AS o_tipo, u1.codigo AS o_ubicacion, p1.codigo AS o_puerto,
                   e2.texto_original AS d_texto, e2.detalle AS d_detalle,
                   q2.codigo AS d_equipo, tq2.nombre AS d_tipo, u2.codigo AS d_ubicacion, p2.codigo AS d_puerto
            FROM marquilla m
            LEFT JOIN catalogo_item tc ON tc.proyecto_id = m.proyecto_id AND tc.id = m.tipo_cable_id
            LEFT JOIN extremo e1 ON e1.marquilla_id = m.id AND e1.orden = 1
            LEFT JOIN puerto p1 ON p1.proyecto_id = e1.proyecto_id AND p1.id = e1.puerto_id
            LEFT JOIN equipo q1 ON q1.proyecto_id = e1.proyecto_id AND q1.id = COALESCE(p1.equipo_id, e1.equipo_id)
            LEFT JOIN catalogo_item tq1 ON tq1.proyecto_id = q1.proyecto_id AND tq1.id = q1.tipo_id
            LEFT JOIN ubicacion u1 ON u1.proyecto_id = q1.proyecto_id AND u1.id = q1.ubicacion_id
            LEFT JOIN extremo e2 ON e2.marquilla_id = m.id AND e2.orden = 2
            LEFT JOIN puerto p2 ON p2.proyecto_id = e2.proyecto_id AND p2.id = e2.puerto_id
            LEFT JOIN equipo q2 ON q2.proyecto_id = e2.proyecto_id AND q2.id = COALESCE(p2.equipo_id, e2.equipo_id)
            LEFT JOIN catalogo_item tq2 ON tq2.proyecto_id = q2.proyecto_id AND tq2.id = q2.tipo_id
            LEFT JOIN ubicacion u2 ON u2.proyecto_id = q2.proyecto_id AND u2.id = q2.ubicacion_id
            WHERE m.proyecto_id = :proyectoId AND m.activo
            """;

    /** `:codigo` ya viene normalizado (mayúsculas, espacios simples). Prefiere la coincidencia por código. */
    static final String FIND_BY_CODE = SELECT_CABLES + """
              AND (upper(m.codigo) = :codigo
                   OR upper(m.texto_completo) = :codigo
                   OR upper(split_part(m.texto_completo, ' ', 1)) = :codigo)
            ORDER BY (upper(m.codigo) = :codigo) DESC, m.id
            LIMIT 1
            """;

    static final String FIND_ALL = SELECT_CABLES + " ORDER BY m.codigo";

    private static final RowMapper<Cable> CABLE_MAPPER = JdbcCableRepository::mapCable;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcCableRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Cable> findByCode(long projectId, String code) {
        var params = new MapSqlParameterSource(Map.of("proyectoId", projectId, "codigo", code));
        return jdbc.query(FIND_BY_CODE, params, CABLE_MAPPER).stream().findFirst();
    }

    @Override
    public List<Cable> findAll(long projectId) {
        return jdbc.query(FIND_ALL, Map.of("proyectoId", projectId), CABLE_MAPPER);
    }

    private static Cable mapCable(ResultSet rs, int rowNum) throws SQLException {
        return new Cable(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("tipo_cable"),
                rs.getString("medio"),
                location(rs, "o"),
                detail(rs, "o"),
                rs.getString("o_tipo"),
                location(rs, "d"),
                detail(rs, "d"),
                rs.getString("d_tipo"));
    }

    private static String location(ResultSet rs, String prefix) throws SQLException {
        return firstPresent(rs.getString(prefix + "_equipo"), rs.getString(prefix + "_ubicacion"),
                rs.getString(prefix + "_texto")).orElse(UNREGISTERED);
    }

    /** Ubicación del equipo (si la hay), puerto y nota del extremo, separados por " · ". */
    private static String detail(ResultSet rs, String prefix) throws SQLException {
        String equipo = clean(rs.getString(prefix + "_equipo"));
        String ubicacion = equipo == null ? null : clean(rs.getString(prefix + "_ubicacion"));
        String puerto = clean(rs.getString(prefix + "_puerto"));
        String joined = Stream.of(ubicacion, puerto == null ? null : "Puerto " + puerto, clean(rs.getString(prefix + "_detalle")))
                .filter(part -> part != null)
                .reduce((a, b) -> a + SEPARATOR + b)
                .orElse(null);
        return joined;
    }

    private static Optional<String> firstPresent(String... values) {
        return Stream.of(values).map(JdbcCableRepository::clean).filter(v -> v != null).findFirst();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
