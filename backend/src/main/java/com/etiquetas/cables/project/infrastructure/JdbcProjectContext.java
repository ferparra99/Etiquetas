package com.etiquetas.cables.project.infrastructure;

import com.etiquetas.cables.project.domain.exception.ProjectNotConfiguredException;
import com.etiquetas.cables.project.domain.port.ProjectContext;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/** Resuelve el proyecto activo por nombre (propiedad `etiquetas.proyecto.nombre`) y recuerda su id. */
@Component
public class JdbcProjectContext implements ProjectContext {

    private static final String FIND_ID = "SELECT id FROM proyecto WHERE nombre = :nombre AND activo";

    private final NamedParameterJdbcTemplate jdbc;
    private final String projectName;
    private volatile Long cachedId;

    public JdbcProjectContext(NamedParameterJdbcTemplate jdbc, @Value("${etiquetas.proyecto.nombre}") String projectName) {
        this.jdbc = jdbc;
        this.projectName = projectName;
    }

    @Override
    public long activeProjectId() {
        Long id = cachedId;
        if (id == null) {
            List<Long> found = jdbc.queryForList(FIND_ID, Map.of("nombre", projectName), Long.class);
            if (found.isEmpty()) {
                throw new ProjectNotConfiguredException(projectName);
            }
            id = found.get(0);
            cachedId = id;
        }
        return id;
    }
}
