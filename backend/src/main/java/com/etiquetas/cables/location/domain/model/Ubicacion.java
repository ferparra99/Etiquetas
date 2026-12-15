package com.etiquetas.cables.location.domain.model;

/** Lugar físico (rack, mesa, oficina…). `alias` es el nombre alterno, p. ej. la letra de un rack. */
public record Ubicacion(long id, String codigo, String nombre, String alias, long tipoId, String tipoNombre) {
}
