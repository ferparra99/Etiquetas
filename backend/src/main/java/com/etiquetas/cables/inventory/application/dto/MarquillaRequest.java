package com.etiquetas.cables.inventory.application.dto;

import java.math.BigDecimal;
import java.util.List;

/** Alta o edición de una marquilla. `codigo` vacío = se deduce del formato (o es el texto completo). */
public record MarquillaRequest(
        String codigo,
        String textoCompleto,
        Long tipoCableId,
        String medio,
        BigDecimal longitudM,
        Boolean activo,
        List<ExtremoRequest> extremos) {

    public MarquillaRequest {
        extremos = extremos == null ? List.of() : List.copyOf(extremos);
    }

    public boolean isActive() {
        return activo == null || activo;
    }
}
