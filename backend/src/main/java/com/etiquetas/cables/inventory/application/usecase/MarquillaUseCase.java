package com.etiquetas.cables.inventory.application.usecase;

import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.inventory.domain.model.MarquillaResumen;
import com.etiquetas.cables.label.domain.port.LabelParser;
import com.etiquetas.cables.shared.base.PageResult;

public interface MarquillaUseCase {

    PageResult<MarquillaResumen> search(String text, int page, int size);

    Marquilla get(long id);

    Marquilla create(MarquillaRequest request);

    Marquilla update(long id, MarquillaRequest request);

    /**
     * Crea la marquilla o completa la que ya tiene ese código (importación). Usa el parser recibido para no
     * cargar los formatos en cada fila.
     */
    UpsertResult upsert(MarquillaRequest request, LabelParser parser);

    LabelParser parserForActiveProject();

    record UpsertResult(long id, boolean created, boolean formatMatched) {
    }
}
