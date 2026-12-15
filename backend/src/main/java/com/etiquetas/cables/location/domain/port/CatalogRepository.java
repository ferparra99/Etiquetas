package com.etiquetas.cables.location.domain.port;

import com.etiquetas.cables.location.domain.model.CatalogoItem;
import java.util.List;

public interface CatalogRepository {

    /** Valores activos de una clase del catálogo (TIPO_CABLE, TIPO_UBICACION, TIPO_EQUIPO). */
    List<CatalogoItem> findItems(long projectId, String clave);

    /** ¿El valor existe, está activo y pertenece a esa clase? */
    boolean itemBelongsTo(long projectId, long itemId, String clave);
}
