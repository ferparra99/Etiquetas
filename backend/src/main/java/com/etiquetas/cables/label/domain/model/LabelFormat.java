package com.etiquetas.cables.label.domain.model;

/** Formato de marquilla configurado en la base de datos (tabla `formato_marquilla`). */
public record LabelFormat(long id, String name, String regex, Long cableTypeId) {

    public LabelFormat {
        if (regex == null || regex.isBlank()) {
            throw new IllegalArgumentException("El formato necesita una expresión regular");
        }
    }
}
