package com.etiquetas.cables.location.domain.model;

/** Dispositivo con puertos (patch panel, toma, frame, cámara…). La ubicación es opcional. */
public record Equipo(long id, String codigo, long tipoId, String tipoNombre, Long ubicacionId, String ubicacionCodigo) {
}
