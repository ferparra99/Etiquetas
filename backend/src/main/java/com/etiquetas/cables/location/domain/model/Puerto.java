package com.etiquetas.cables.location.domain.model;

/** Conector de un equipo. `alias` es la notación jackfield tal como se imprime en la marquilla. */
public record Puerto(long id, String codigo, String direccion, String alias) {
}
