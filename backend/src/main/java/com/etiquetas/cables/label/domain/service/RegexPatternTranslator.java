package com.etiquetas.cables.label.domain.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Traduce un patrón con sintaxis Python (`(?P<nombre>…)`, `(?P=nombre)`) al de Java (`(?<nombre>…)`, `\k<nombre>`).
 * Java solo admite letras y dígitos en los nombres de grupo, así que se limpian y se recuerda el nombre original.
 */
public final class RegexPatternTranslator {

    private RegexPatternTranslator() {
    }

    public record Translated(Pattern pattern, Map<String, String> javaToOriginalName) {

        public Translated {
            javaToOriginalName = Map.copyOf(javaToOriginalName);
        }
    }

    /** @throws java.util.regex.PatternSyntaxException si el patrón no es una expresión válida. */
    public static Translated translate(String pythonRegex) {
        Map<String, String> originalToJava = new LinkedHashMap<>();
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < pythonRegex.length()) {
            char c = pythonRegex.charAt(i);
            if (c == '\\' && i + 1 < pythonRegex.length()) {
                out.append(c).append(pythonRegex.charAt(i + 1));
                i += 2;
            } else if (pythonRegex.startsWith("(?P<", i)) {
                int end = pythonRegex.indexOf('>', i);
                String original = pythonRegex.substring(i + 4, end);
                out.append("(?<").append(javaName(original, originalToJava)).append('>');
                i = end + 1;
            } else if (pythonRegex.startsWith("(?P=", i)) {
                int end = pythonRegex.indexOf(')', i);
                String original = pythonRegex.substring(i + 4, end);
                out.append("\\k<").append(javaName(original, originalToJava)).append('>');
                i = end + 1;
            } else {
                out.append(c);
                i++;
            }
        }
        Map<String, String> javaToOriginal = new LinkedHashMap<>();
        originalToJava.forEach((original, java) -> javaToOriginal.put(java, original));
        return new Translated(Pattern.compile(out.toString(), Pattern.CASE_INSENSITIVE), javaToOriginal);
    }

    private static String javaName(String original, Map<String, String> known) {
        return known.computeIfAbsent(original, name -> {
            String base = name.replaceAll("[^A-Za-z0-9]", "");
            if (base.isEmpty() || !Character.isLetter(base.charAt(0))) {
                base = "g" + base;
            }
            String candidate = base;
            int n = 2;
            while (known.containsValue(candidate)) {
                candidate = base + n++;
            }
            return candidate;
        });
    }
}
