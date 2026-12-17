package com.etiquetas.cables.inventory.domain.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Marquilla lista para guardar (datos ya normalizados y validados).
 * `fullReplace` = true (formulario): lo enviado reemplaza todo, incluidos los extremos que falten.
 * `fullReplace` = false (importación): solo se completan datos; lo vacío no borra lo que ya existe.
 */
public record MarquillaDraft(
        String codigo,
        String textoCompleto,
        Long formatoId,
        Long tipoCableId,
        String medio,
        BigDecimal longitudM,
        boolean activo,
        List<ExtremoDraft> extremos,
        boolean fullReplace) {

    public MarquillaDraft {
        extremos = List.copyOf(extremos);
    }
}
