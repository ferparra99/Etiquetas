package com.etiquetas.cables.label.domain.port;

import com.etiquetas.cables.label.domain.model.ParsedLabel;
import java.util.Optional;

/** Strategy: interpreta el texto de una marquilla. Hoy por expresiones regulares; mañana puede ser otra técnica. */
public interface LabelParser {

    /** Texto ya normalizado (mayúsculas, espacios simples). Vacío si ningún formato coincide. */
    Optional<ParsedLabel> parse(String normalizedText);
}
