package com.etiquetas.cables.inventory.application.dto;

public record ExtremoRequest(
        Integer orden,
        String textoOriginal,
        String detalle,
        Long equipoId,
        String puertoCodigo,
        String puertoAlias,
        String direccion) {
}
