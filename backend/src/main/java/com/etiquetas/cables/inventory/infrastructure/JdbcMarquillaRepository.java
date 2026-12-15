package com.etiquetas.cables.inventory.infrastructure;

import com.etiquetas.cables.inventory.domain.model.Extremo;
import com.etiquetas.cables.inventory.domain.model.ExtremoDraft;
import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.inventory.domain.model.MarquillaDraft;
import com.etiquetas.cables.inventory.domain.model.MarquillaResumen;
import com.etiquetas.cables.inventory.domain.port.MarquillaRepository;
import com.etiquetas.cables.shared.base.PageResult;
import com.etiquetas.cables.shared.exception.ConflictException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Persistencia de marquillas y extremos sobre el esquema V1. Las escrituras son una transacción por marquilla. */
@Repository
public class JdbcMarquillaRepository implements MarquillaRepository {

    private static final String SEARCH_FILTER = """
            WHERE m.proyecto_id = :proyectoId
              AND (:texto = '' OR m.codigo ILIKE :patron ESCAPE '\\' OR m.texto_completo ILIKE :patron ESCAPE '\\')
            """;

    static final String COUNT = "SELECT count(*) FROM marquilla m\n" + SEARCH_FILTER;

    static final String SEARCH = """
            SELECT m.id, m.codigo, m.texto_completo, tc.nombre AS tipo_cable, m.activo,
                   NULLIF(concat_ws(' · ', COALESCE(q1.codigo, e1.texto_original),
                                    CASE WHEN p1.codigo IS NOT NULL THEN 'Puerto ' || p1.codigo END), '') AS origen,
                   NULLIF(concat_ws(' · ', COALESCE(q2.codigo, e2.texto_original),
                                    CASE WHEN p2.codigo IS NOT NULL THEN 'Puerto ' || p2.codigo END), '') AS destino
            FROM marquilla m
            LEFT JOIN catalogo_item tc ON tc.proyecto_id = m.proyecto_id AND tc.id = m.tipo_cable_id
            LEFT JOIN extremo e1 ON e1.marquilla_id = m.id AND e1.orden = 1
            LEFT JOIN puerto p1 ON p1.proyecto_id = e1.proyecto_id AND p1.id = e1.puerto_id
            LEFT JOIN equipo q1 ON q1.proyecto_id = e1.proyecto_id AND q1.id = COALESCE(p1.equipo_id, e1.equipo_id)
            LEFT JOIN extremo e2 ON e2.marquilla_id = m.id AND e2.orden = 2
            LEFT JOIN puerto p2 ON p2.proyecto_id = e2.proyecto_id AND p2.id = e2.puerto_id
            LEFT JOIN equipo q2 ON q2.proyecto_id = e2.proyecto_id AND q2.id = COALESCE(p2.equipo_id, e2.equipo_id)
            """ + SEARCH_FILTER + """
            ORDER BY m.codigo
            LIMIT :limite OFFSET :desde
            """;

    static final String FIND_BY_ID = """
            SELECT m.id, m.codigo, m.texto_completo, m.formato_id, f.nombre AS formato_nombre,
                   m.tipo_cable_id, tc.nombre AS tipo_cable_nombre, m.medio, m.longitud_m, m.activo
            FROM marquilla m
            LEFT JOIN formato_marquilla f ON f.proyecto_id = m.proyecto_id AND f.id = m.formato_id
            LEFT JOIN catalogo_item tc ON tc.proyecto_id = m.proyecto_id AND tc.id = m.tipo_cable_id
            WHERE m.proyecto_id = :proyectoId AND m.id = :id
            """;

    static final String FIND_EXTREMOS = """
            SELECT e.orden, e.texto_original, e.estado_resolucion, e.detalle,
                   COALESCE(p.equipo_id, e.equipo_id) AS equipo_id, q.codigo AS equipo_codigo,
                   e.puerto_id, p.codigo AS puerto_codigo, p.alias AS puerto_alias, p.direccion
            FROM extremo e
            LEFT JOIN puerto p ON p.proyecto_id = e.proyecto_id AND p.id = e.puerto_id
            LEFT JOIN equipo q ON q.proyecto_id = e.proyecto_id AND q.id = COALESCE(p.equipo_id, e.equipo_id)
            WHERE e.proyecto_id = :proyectoId AND e.marquilla_id = :id
            ORDER BY e.orden
            """;

    static final String FIND_ID_BY_CODIGO =
            "SELECT id FROM marquilla WHERE proyecto_id = :proyectoId AND upper(codigo) = :codigo";

    static final String INSERT_MARQUILLA = """
            INSERT INTO marquilla (proyecto_id, formato_id, codigo, texto_completo, tipo_cable_id, medio, longitud_m, activo)
            VALUES (:proyectoId, :formatoId, :codigo, :texto, :tipoCableId, :medio, :longitud, :activo)
            RETURNING id
            """;

    static final String LOCK_CODIGO =
            "SELECT codigo FROM marquilla WHERE proyecto_id = :proyectoId AND id = :id FOR UPDATE";

    /** `:completo` = true reemplaza todo; false solo completa lo que venga con valor. */
    static final String UPDATE_MARQUILLA = """
            UPDATE marquilla
            SET formato_id     = CASE WHEN :completo THEN CAST(:formatoId AS BIGINT)
                                      ELSE COALESCE(CAST(:formatoId AS BIGINT), formato_id) END,
                codigo         = :codigo,
                texto_completo = :texto,
                tipo_cable_id  = CASE WHEN :completo THEN CAST(:tipoCableId AS BIGINT)
                                      ELSE COALESCE(CAST(:tipoCableId AS BIGINT), tipo_cable_id) END,
                medio          = CASE WHEN :completo THEN CAST(:medio AS VARCHAR)
                                      ELSE COALESCE(CAST(:medio AS VARCHAR), medio) END,
                longitud_m     = CASE WHEN :completo THEN CAST(:longitud AS NUMERIC)
                                      ELSE COALESCE(CAST(:longitud AS NUMERIC), longitud_m) END,
                activo         = :activo,
                actualizado    = now()
            WHERE proyecto_id = :proyectoId AND id = :id
            """;

    static final String INSERT_HISTORIAL = """
            INSERT INTO marquilla_historial (proyecto_id, marquilla_id, codigo_anterior, codigo_nuevo, usuario_id)
            VALUES (:proyectoId, :id, :anterior, :nuevo, :usuarioId)
            """;

    static final String FIND_PUERTO_BY_CODIGO = """
            SELECT id FROM puerto
            WHERE proyecto_id = :proyectoId AND equipo_id = :equipoId AND upper(codigo) = :codigo
            """;

    static final String FILL_PUERTO = """
            UPDATE puerto SET alias = COALESCE(alias, CAST(:alias AS VARCHAR)),
                              direccion = COALESCE(direccion, CAST(:direccion AS VARCHAR))
            WHERE proyecto_id = :proyectoId AND id = :id
            """;

    static final String INSERT_PUERTO = """
            INSERT INTO puerto (proyecto_id, equipo_id, codigo, direccion, alias)
            VALUES (:proyectoId, :equipoId, :codigo, :direccion, :alias)
            RETURNING id
            """;

    static final String FIND_PUERTO_BY_ALIAS =
            "SELECT id FROM puerto WHERE proyecto_id = :proyectoId AND alias = :alias";

    private static final String UPSERT_EXTREMO_HEAD = """
            INSERT INTO extremo (proyecto_id, marquilla_id, orden, puerto_id, equipo_id, texto_original,
                                 estado_resolucion, detalle)
            VALUES (:proyectoId, :id, :orden, :puertoId, :equipoId, :texto, :estado, :detalle)
            ON CONFLICT (marquilla_id, orden) DO UPDATE SET
            """;

    static final String UPSERT_EXTREMO_REPLACE = UPSERT_EXTREMO_HEAD + """
                puerto_id = EXCLUDED.puerto_id, equipo_id = EXCLUDED.equipo_id,
                texto_original = EXCLUDED.texto_original, estado_resolucion = EXCLUDED.estado_resolucion,
                detalle = EXCLUDED.detalle
            """;

    static final String UPSERT_EXTREMO_MERGE = UPSERT_EXTREMO_HEAD + """
                puerto_id = COALESCE(EXCLUDED.puerto_id, extremo.puerto_id),
                equipo_id = COALESCE(EXCLUDED.equipo_id, extremo.equipo_id),
                texto_original = COALESCE(EXCLUDED.texto_original, extremo.texto_original),
                detalle = COALESCE(EXCLUDED.detalle, extremo.detalle),
                estado_resolucion = CASE WHEN COALESCE(EXCLUDED.puerto_id, extremo.puerto_id,
                                                       EXCLUDED.equipo_id, extremo.equipo_id) IS NOT NULL
                                         THEN 'RESUELTO' ELSE 'PENDIENTE' END
            """;

    static final String DELETE_OTHER_EXTREMOS = """
            DELETE FROM extremo
            WHERE proyecto_id = :proyectoId AND marquilla_id = :id AND orden NOT IN (:ordenes)
            """;

    private static final List<ExtremoDraft> DEFAULT_EXTREMOS = List.of(
            new ExtremoDraft(1, null, null, null, null, null, null),
            new ExtremoDraft(2, null, null, null, null, null, null));

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcMarquillaRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public PageResult<MarquillaResumen> search(long projectId, String text, int page, int size) {
        String escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        var params = new MapSqlParameterSource()
                .addValue("proyectoId", projectId).addValue("texto", text).addValue("patron", "%" + escaped + "%")
                .addValue("limite", size).addValue("desde", (long) page * size);
        Long total = jdbc.queryForObject(COUNT, params, Long.class);
        List<MarquillaResumen> items = jdbc.query(SEARCH, params, (rs, n) -> new MarquillaResumen(
                rs.getLong("id"), rs.getString("codigo"), rs.getString("texto_completo"), rs.getString("tipo_cable"),
                rs.getBoolean("activo"), rs.getString("origen"), rs.getString("destino")));
        return new PageResult<>(items, total == null ? 0 : total, page, size);
    }

    @Override
    public Optional<Marquilla> findById(long projectId, long id) {
        Map<String, Object> params = Map.of("proyectoId", projectId, "id", id);
        List<Extremo> extremos = jdbc.query(FIND_EXTREMOS, params, JdbcMarquillaRepository::mapExtremo);
        return jdbc.query(FIND_BY_ID, params, (rs, n) -> mapMarquilla(rs, extremos)).stream().findFirst();
    }

    @Override
    public Optional<Long> findIdByCodigo(long projectId, String codigo) {
        return jdbc.queryForList(FIND_ID_BY_CODIGO, Map.of("proyectoId", projectId, "codigo", codigo.toUpperCase()),
                Long.class).stream().findFirst();
    }

    @Override
    @Transactional
    public long insert(long projectId, MarquillaDraft draft) {
        var params = new MapSqlParameterSource()
                .addValue("proyectoId", projectId).addValue("formatoId", draft.formatoId())
                .addValue("codigo", draft.codigo()).addValue("texto", draft.textoCompleto())
                .addValue("tipoCableId", draft.tipoCableId()).addValue("medio", draft.medio())
                .addValue("longitud", draft.longitudM()).addValue("activo", draft.activo());
        long id;
        try {
            Long created = jdbc.queryForObject(INSERT_MARQUILLA, params, Long.class);
            id = created;
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Ya existe una marquilla con el código " + draft.codigo());
        }
        saveExtremos(projectId, id, draft.extremos().isEmpty() ? DEFAULT_EXTREMOS : draft.extremos(), true);
        return id;
    }

    @Override
    @Transactional
    public void update(long projectId, long id, MarquillaDraft draft, Long userId) {
        String previous = jdbc.queryForObject(LOCK_CODIGO, Map.of("proyectoId", projectId, "id", id), String.class);
        var params = new MapSqlParameterSource()
                .addValue("proyectoId", projectId).addValue("id", id).addValue("completo", draft.fullReplace())
                .addValue("formatoId", draft.formatoId()).addValue("codigo", draft.codigo())
                .addValue("texto", draft.textoCompleto()).addValue("tipoCableId", draft.tipoCableId())
                .addValue("medio", draft.medio()).addValue("longitud", draft.longitudM())
                .addValue("activo", draft.activo());
        try {
            jdbc.update(UPDATE_MARQUILLA, params);
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Ya existe otra marquilla con el código " + draft.codigo());
        }
        if (previous != null && !previous.equals(draft.codigo())) {
            jdbc.update(INSERT_HISTORIAL, new MapSqlParameterSource().addValue("proyectoId", projectId)
                    .addValue("id", id).addValue("anterior", previous).addValue("nuevo", draft.codigo())
                    .addValue("usuarioId", userId));
        }
        saveExtremos(projectId, id, draft.extremos(), draft.fullReplace());
    }

    private void saveExtremos(long projectId, long id, List<ExtremoDraft> extremos, boolean fullReplace) {
        for (ExtremoDraft draft : extremos) {
            ResolvedEnd end = resolve(projectId, draft);
            String estado = end.puertoId() != null || end.equipoId() != null ? "RESUELTO" : "PENDIENTE";
            var params = new MapSqlParameterSource()
                    .addValue("proyectoId", projectId).addValue("id", id).addValue("orden", draft.orden())
                    .addValue("puertoId", end.puertoId()).addValue("equipoId", end.equipoId())
                    .addValue("texto", draft.textoOriginal()).addValue("estado", estado)
                    .addValue("detalle", draft.detalle());
            jdbc.update(fullReplace ? UPSERT_EXTREMO_REPLACE : UPSERT_EXTREMO_MERGE, params);
        }
        if (fullReplace && !extremos.isEmpty()) {
            var keep = new MapSqlParameterSource().addValue("proyectoId", projectId).addValue("id", id)
                    .addValue("ordenes", extremos.stream().map(ExtremoDraft::orden).toList());
            jdbc.update(DELETE_OTHER_EXTREMOS, keep);
        }
    }

    private record ResolvedEnd(Long puertoId, Long equipoId) {
    }

    /** Con equipo y código de puerto: busca o crea el puerto. Solo con alias: busca un puerto existente. */
    private ResolvedEnd resolve(long projectId, ExtremoDraft draft) {
        if (draft.equipoId() != null && draft.puertoCodigo() != null) {
            return new ResolvedEnd(findOrCreatePuerto(projectId, draft), draft.equipoId());
        }
        if (draft.equipoId() == null && draft.puertoAlias() != null) {
            List<Long> found = jdbc.queryForList(FIND_PUERTO_BY_ALIAS,
                    Map.of("proyectoId", projectId, "alias", draft.puertoAlias()), Long.class);
            return new ResolvedEnd(found.isEmpty() ? null : found.get(0), null);
        }
        return new ResolvedEnd(null, draft.equipoId());
    }

    private Long findOrCreatePuerto(long projectId, ExtremoDraft draft) {
        var key = new MapSqlParameterSource().addValue("proyectoId", projectId)
                .addValue("equipoId", draft.equipoId()).addValue("codigo", draft.puertoCodigo().toUpperCase());
        List<Long> existing = jdbc.queryForList(FIND_PUERTO_BY_CODIGO, key, Long.class);
        if (!existing.isEmpty()) {
            jdbc.update(FILL_PUERTO, new MapSqlParameterSource().addValue("proyectoId", projectId)
                    .addValue("id", existing.get(0)).addValue("alias", draft.puertoAlias())
                    .addValue("direccion", draft.direccion()));
            return existing.get(0);
        }
        try {
            return jdbc.queryForObject(INSERT_PUERTO, new MapSqlParameterSource()
                    .addValue("proyectoId", projectId).addValue("equipoId", draft.equipoId())
                    .addValue("codigo", draft.puertoCodigo()).addValue("direccion", draft.direccion())
                    .addValue("alias", draft.puertoAlias()), Long.class);
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("El alias «" + draft.puertoAlias() + "» ya pertenece a otro puerto");
        }
    }

    private static Marquilla mapMarquilla(ResultSet rs, List<Extremo> extremos) throws SQLException {
        return new Marquilla(
                rs.getLong("id"), rs.getString("codigo"), rs.getString("texto_completo"),
                (Long) rs.getObject("formato_id"), rs.getString("formato_nombre"),
                (Long) rs.getObject("tipo_cable_id"), rs.getString("tipo_cable_nombre"),
                rs.getString("medio"), (BigDecimal) rs.getObject("longitud_m"), rs.getBoolean("activo"), extremos);
    }

    private static Extremo mapExtremo(ResultSet rs, int rowNum) throws SQLException {
        return new Extremo(
                rs.getInt("orden"), rs.getString("texto_original"), rs.getString("estado_resolucion"),
                rs.getString("detalle"), (Long) rs.getObject("equipo_id"), rs.getString("equipo_codigo"),
                (Long) rs.getObject("puerto_id"), rs.getString("puerto_codigo"), rs.getString("puerto_alias"),
                rs.getString("direccion"));
    }
}
