package com.etiquetas.cables.inventory.domain.model;

import java.math.BigDecimal;
import java.util.List;

/** Un cable (o patch cord) identificado por su marquilla, con sus extremos. */
public record Marquilla(
        long id,
        String codigo,
        String textoCompleto,
        Long formatoId,
        String formatoNombre,
        Long tipoCableId,
        String tipoCableNombre,
        String medio,
        BigDecimal longitudM,
        boolean activo,
        List<Extremo> extremos) {

    public Marquilla {
        extremos = List.copyOf(extremos);
    }
}
