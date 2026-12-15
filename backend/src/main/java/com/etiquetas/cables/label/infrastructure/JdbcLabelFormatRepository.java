package com.etiquetas.cables.label.infrastructure;

import com.etiquetas.cables.label.domain.model.LabelFormat;
import com.etiquetas.cables.label.domain.port.LabelFormatRepository;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcLabelFormatRepository implements LabelFormatRepository {

    static final String FIND_ACTIVE = """
            SELECT id, nombre, patron_regex, tipo_cable_id
            FROM formato_marquilla
            WHERE proyecto_id = :proyectoId AND activo
            ORDER BY nombre, version DESC, id
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcLabelFormatRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<LabelFormat> findActive(long projectId) {
        return jdbc.query(FIND_ACTIVE, Map.of("proyectoId", projectId), (rs, rowNum) -> new LabelFormat(
                rs.getLong("id"), rs.getString("nombre"), rs.getString("patron_regex"),
                (Long) rs.getObject("tipo_cable_id")));
    }
}
