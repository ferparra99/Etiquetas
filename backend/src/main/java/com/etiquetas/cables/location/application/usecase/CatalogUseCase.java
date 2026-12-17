package com.etiquetas.cables.location.application.usecase;

import com.etiquetas.cables.location.domain.model.CatalogoItem;
import java.util.List;

public interface CatalogUseCase {

    List<CatalogoItem> items(String clave);
}
