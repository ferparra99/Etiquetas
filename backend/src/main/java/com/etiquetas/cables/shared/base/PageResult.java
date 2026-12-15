package com.etiquetas.cables.shared.base;

import java.util.List;

/** Página de resultados de un listado. `page` empieza en 0. */
public record PageResult<T>(List<T> items, long total, int page, int size) {

    public PageResult {
        items = List.copyOf(items);
    }
}
