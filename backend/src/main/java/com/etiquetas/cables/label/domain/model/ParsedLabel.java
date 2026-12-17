package com.etiquetas.cables.label.domain.model;

import java.util.Map;
import java.util.Optional;

/** Resultado de interpretar un texto con un formato: los grupos con nombre del patrón y sus valores. */
public record ParsedLabel(LabelFormat format, Map<String, String> groups) {

    /** Grupo del patrón que, si existe, contiene el ID único del cable. */
    public static final String CODE_GROUP = "codigo";

    public ParsedLabel {
        groups = Map.copyOf(groups);
    }

    public Optional<String> group(String name) {
        return Optional.ofNullable(groups.get(name)).filter(value -> !value.isBlank());
    }

    /** El código es el grupo `codigo` si el formato lo define; si no, el texto completo. */
    public String codeOr(String fullText) {
        return group(CODE_GROUP).orElse(fullText);
    }
}
