package com.etiquetas.cables.inventory.domain.model;

/** Una punta de la marquilla, tal como se muestra y edita. Orden: 1 = origen, 2 = destino, 3 = tercer extremo (audio). */
public record Extremo(
        int orden,
        String textoOriginal,
        String estadoResolucion,
        String detalle,
        Long equipoId,
        String equipoCodigo,
        Long puertoId,
        String puertoCodigo,
        String puertoAlias,
        String direccion) {
}
