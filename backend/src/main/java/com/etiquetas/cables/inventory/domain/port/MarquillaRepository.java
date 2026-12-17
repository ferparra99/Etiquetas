package com.etiquetas.cables.inventory.domain.port;

import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.inventory.domain.model.MarquillaDraft;
import com.etiquetas.cables.inventory.domain.model.MarquillaResumen;
import com.etiquetas.cables.shared.base.PageResult;
import java.util.Optional;

public interface MarquillaRepository {

    PageResult<MarquillaResumen> search(long projectId, String text, int page, int size);

    Optional<Marquilla> findById(long projectId, long id);

    Optional<Long> findIdByCodigo(long projectId, String codigo);

    /** Inserta la marquilla con sus extremos en una sola transacción. Devuelve su id. */
    long insert(long projectId, MarquillaDraft draft);

    /** Actualiza la marquilla y sus extremos; si el código cambia, deja registro en `marquilla_historial`. */
    void update(long projectId, long id, MarquillaDraft draft, Long userId);
}
