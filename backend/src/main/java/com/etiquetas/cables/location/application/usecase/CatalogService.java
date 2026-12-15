package com.etiquetas.cables.location.application.usecase;

import com.etiquetas.cables.location.domain.model.CatalogoItem;
import com.etiquetas.cables.location.domain.port.CatalogRepository;
import com.etiquetas.cables.project.domain.port.ProjectContext;
import com.etiquetas.cables.shared.constants.CatalogKeys;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import com.etiquetas.cables.shared.logging.LogFeature;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CatalogService implements CatalogUseCase {

    private final CatalogRepository catalogs;
    private final ProjectContext project;

    public CatalogService(CatalogRepository catalogs, ProjectContext project) {
        this.catalogs = catalogs;
        this.project = project;
    }

    @Override
    @LogFeature("catalog.items")
    public List<CatalogoItem> items(String clave) {
        String key = clave == null ? "" : clave.trim().toUpperCase();
        if (!CatalogKeys.ALL.contains(key)) {
            throw new InvalidInputException("Catálogo desconocido: " + clave + ". Disponibles: " + CatalogKeys.ALL);
        }
        return catalogs.findItems(project.activeProjectId(), key);
    }
}
