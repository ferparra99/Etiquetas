package com.etiquetas.cables.location.infrastructure;

import com.etiquetas.cables.location.domain.model.CatalogoItem;
import com.etiquetas.cables.location.domain.port.CatalogRepository;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCatalogRepository implements CatalogRepository {

    static final String FIND_ITEMS = """
            SELECT i.id, i.codigo, i.nombre
            FROM catalogo_item i
            JOIN catalogo_tipo t ON t.proyecto_id = i.proyecto_id AND t.id = i.catalogo_tipo_id
            WHERE i.proyecto_id = :proyectoId AND t.clave = :clave AND i.activo
            ORDER BY i.nombre
            """;

    static final String ITEM_BELONGS = """
            SELECT count(*)
            FROM catalogo_item i
            JOIN catalogo_tipo t ON t.proyecto_id = i.proyecto_id AND t.id = i.catalogo_tipo_id
            WHERE i.proyecto_id = :proyectoId AND i.id = :itemId AND t.clave = :clave AND i.activo
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public JdbcCatalogRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<CatalogoItem> findItems(long projectId, String clave) {
        return jdbc.query(FIND_ITEMS, Map.of("proyectoId", projectId, "clave", clave),
                (rs, rowNum) -> new CatalogoItem(rs.getLong("id"), rs.getString("codigo"), rs.getString("nombre")));
    }

    @Override
    public boolean itemBelongsTo(long projectId, long itemId, String clave) {
        Integer count = jdbc.queryForObject(ITEM_BELONGS,
                Map.of("proyectoId", projectId, "itemId", itemId, "clave", clave), Integer.class);
        return count != null && count > 0;
    }
}
