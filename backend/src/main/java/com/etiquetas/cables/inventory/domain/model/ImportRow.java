package com.etiquetas.cables.inventory.domain.model;

import java.util.Map;
import java.util.Optional;

/** Una fila de datos del Excel. `rowNumber` es el número de fila en la hoja (la 1 es el encabezado). */
public record ImportRow(int rowNumber, Map<ImportColumn, String> values) {

    public ImportRow {
        values = Map.copyOf(values);
    }

    public Optional<String> value(ImportColumn column) {
        return Optional.ofNullable(values.get(column)).filter(v -> !v.isBlank());
    }
}
