package com.etiquetas.cables.inventory.domain.model;

/** Fila del listado: lo justo para reconocer la marquilla y abrirla. */
public record MarquillaResumen(
        long id, String codigo, String textoCompleto, String tipoCable, boolean activo, String origen, String destino) {
}
