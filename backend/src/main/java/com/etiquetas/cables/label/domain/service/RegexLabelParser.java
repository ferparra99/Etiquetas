package com.etiquetas.cables.label.domain.service;

import com.etiquetas.cables.label.domain.model.LabelFormat;
import com.etiquetas.cables.label.domain.model.ParsedLabel;
import com.etiquetas.cables.label.domain.port.LabelParser;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.PatternSyntaxException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Prueba los formatos en orden; el primero cuyo patrón coincide con todo el texto gana. */
public class RegexLabelParser implements LabelParser {

    private static final Logger log = LoggerFactory.getLogger(RegexLabelParser.class);

    private record Compiled(LabelFormat format, RegexPatternTranslator.Translated translated) {
    }

    private final List<Compiled> compiled = new ArrayList<>();

    public RegexLabelParser(List<LabelFormat> formats) {
        for (LabelFormat format : formats) {
            try {
                compiled.add(new Compiled(format, RegexPatternTranslator.translate(format.regex())));
            } catch (PatternSyntaxException | StringIndexOutOfBoundsException ex) {
                log.warn("Formato de marquilla «{}» ignorado: su patrón no es válido ({})", format.name(), ex.getMessage());
            }
        }
    }

    @Override
    public Optional<ParsedLabel> parse(String normalizedText) {
        if (normalizedText == null || normalizedText.isBlank()) {
            return Optional.empty();
        }
        for (Compiled candidate : compiled) {
            Matcher matcher = candidate.translated().pattern().matcher(normalizedText);
            if (matcher.matches()) {
                return Optional.of(new ParsedLabel(candidate.format(), groupsOf(candidate, matcher)));
            }
        }
        return Optional.empty();
    }

    private static Map<String, String> groupsOf(Compiled candidate, Matcher matcher) {
        Map<String, String> groups = new LinkedHashMap<>();
        candidate.translated().javaToOriginalName().forEach((javaName, original) -> {
            String value = matcher.group(javaName);
            if (value != null) {
                groups.put(original, value);
            }
        });
        return groups;
    }
}
