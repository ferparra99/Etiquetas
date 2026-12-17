package com.etiquetas.cables.location.infrastructure;

import com.etiquetas.cables.location.domain.model.Equipo;
import com.etiquetas.cables.location.domain.model.Puerto;
import com.etiquetas.cables.location.domain.model.Ubicacion;
import com.etiquetas.cables.location.domain.port.PlantRepository;
import com.etiquetas.cables.shared.exception.ConflictException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPlantRepository implements PlantRepository {

    private static final String SELECT_LOCATIONS = """
            SELECT u.id, u.codigo, u.nombre, u.alias, u.tipo_id, ti.nombre AS tipo_nombre
            FROM ubicacion u
            JOIN catalogo_item ti ON ti.proyecto_id = u.proyecto_id AND ti.id = u.tipo_id
            WHERE u.proyecto_id = :proyectoId
            """;
    static final String FIND_LOCATIONS = SELECT_LOCATIONS + " ORDER BY u.codigo";
    static final String FIND_LOCATION_BY_CODE =
            SELECT_LOCATIONS + " AND u.padre_id IS NULL AND upper(u.codigo) = :codigo";
    static final String INSERT_LOCATION = """
            INSERT INTO ubicacion (proyecto_id, tipo_id, codigo, nombre, alias)
            VALUES (:proyectoId, :tipoId, :codigo, :nombre, :alias)
            RETURNING id
            """;

    private static final String SELECT_EQUIPOS = """
            SELECT q.id, q.codigo, q.tipo_id, ti.nombre AS tipo_nombre, q.ubicacion_id, u.codigo AS ubicacion_codigo
            FROM equipo q
            JOIN catalogo_item ti ON ti.proyecto_id = q.proyecto_id AND ti.id = q.tipo_id
            LEFT JOIN ubicacion u ON u.proyecto_id = q.proyecto_id AND u.id = q.ubicacion_id
            WHERE q.proyecto_id = :proyectoId
            """;
    static final String SEARCH_EQUIPOS = SELECT_EQUIPOS + """
              AND (:texto = '' OR q.codigo ILIKE :patron ESCAPE '\\' OR u.codigo ILIKE :patron ESCAPE '\\')
            ORDER BY q.codigo
            LIMIT :limite
            """;
    static final String FIND_EQUIPO = SELECT_EQUIPOS + " AND q.id = :equipoId";
    static final String INSERT_EQUIPO = """
            INSERT INTO equipo (proyecto_id, tipo_id, ubicacion_id, codigo)
            VALUES (:proyectoId, :tipoId, :ubicacionId, :codigo)
            RETURNING id
            """;

    static final String FIND_PUERTOS = """
            SELECT id, codigo, direccion, alias
            FROM puerto
            WHERE proyecto_id = :proyectoId AND equipo_id = :equipoId
            ORDER BY length(codigo), codigo
            """;

    private static final RowMapper<Ubicacion> LOCATION_MAPPER = (rs, n) -> new Ubicacion(
            rs.getLong("id"), rs.getString("codigo"), rs.getString("nombre"), rs.getString("alias"),
            rs.getLong("tipo_id"), rs.getString("tipo_nombre"));
    private static final RowMapper<Equipo> EQUIPO_MAPPER = JdbcPlantRepository::mapEquipo;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcPlantRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Ubicacion> findLocations(long projectId) {
        return jdbc.query(FIND_LOCATIONS, Map.of("proyectoId", projectId), LOCATION_MAPPER);
    }

    @Override
    public Optional<Ubicacion> findLocationByCode(long projectId, String codigo) {
        return jdbc.query(FIND_LOCATION_BY_CODE, Map.of("proyectoId", projectId, "codigo", codigo.toUpperCase()),
                LOCATION_MAPPER).stream().findFirst();
    }

    @Override
    public Ubicacion createLocation(long projectId, long tipoId, String codigo, String nombre, String alias) {
        var params = new MapSqlParameterSource()
                .addValue("proyectoId", projectId).addValue("tipoId", tipoId).addValue("codigo", codigo)
                .addValue("nombre", nombre).addValue("alias", alias);
        try {
            Long id = jdbc.queryForObject(INSERT_LOCATION, params, Long.class);
            return findLocations(projectId).stream().filter(u -> u.id() == id).findFirst().orElseThrow();
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Ya existe una ubicación con el código " + codigo);
        }
    }

    @Override
    public List<Equipo> searchEquipos(long projectId, String text, int limit) {
        String escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        var params = new MapSqlParameterSource()
                .addValue("proyectoId", projectId).addValue("texto", text)
                .addValue("patron", "%" + escaped + "%").addValue("limite", limit);
        return jdbc.query(SEARCH_EQUIPOS, params, EQUIPO_MAPPER);
    }

    @Override
    public Optional<Equipo> findEquipo(long projectId, long equipoId) {
        return jdbc.query(FIND_EQUIPO, Map.of("proyectoId", projectId, "equipoId", equipoId), EQUIPO_MAPPER)
                .stream().findFirst();
    }

    @Override
    public Equipo createEquipo(long projectId, long tipoId, Long ubicacionId, String codigo) {
        var params = new MapSqlParameterSource()
                .addValue("proyectoId", projectId).addValue("tipoId", tipoId)
                .addValue("ubicacionId", ubicacionId).addValue("codigo", codigo);
        try {
            Long id = jdbc.queryForObject(INSERT_EQUIPO, params, Long.class);
            return findEquipo(projectId, id).orElseThrow();
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Ya existe el equipo " + codigo + " en esa ubicación. Búscalo y selecciónalo.");
        }
    }

    @Override
    public List<Puerto> findPuertos(long projectId, long equipoId) {
        return jdbc.query(FIND_PUERTOS, Map.of("proyectoId", projectId, "equipoId", equipoId),
                (rs, n) -> new Puerto(rs.getLong("id"), rs.getString("codigo"), rs.getString("direccion"),
                        rs.getString("alias")));
    }

    private static Equipo mapEquipo(ResultSet rs, int rowNum) throws SQLException {
        return new Equipo(rs.getLong("id"), rs.getString("codigo"), rs.getLong("tipo_id"), rs.getString("tipo_nombre"),
                (Long) rs.getObject("ubicacion_id"), rs.getString("ubicacion_codigo"));
    }
}
