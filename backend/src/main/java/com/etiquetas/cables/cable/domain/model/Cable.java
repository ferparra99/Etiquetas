package com.etiquetas.cables.cable.domain.model;

/**
 * Cable del inventario tal como se consulta: cada extremo se resume en un lugar (equipo, ubicación o texto
 * impreso), un detalle (puerto) y el tipo de equipo, que sirve para elegir su ilustración.
 */
public record Cable(
        Long id,
        String code,
        String cableType,
        String medium,
        String originLocation,
        String originDetail,
        String originType,
        String destinationLocation,
        String destinationDetail,
        String destinationType) {

    public Cable {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("El código del cable es obligatorio");
        }
        if (originLocation == null || originLocation.isBlank()
                || destinationLocation == null || destinationLocation.isBlank()) {
            throw new IllegalArgumentException("Origen y destino son obligatorios");
        }
    }
}
