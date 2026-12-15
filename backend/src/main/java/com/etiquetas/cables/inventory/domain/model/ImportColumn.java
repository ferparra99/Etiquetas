package com.etiquetas.cables.inventory.domain.model;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Columnas que entiende la importación. El encabezado se reconoce sin importar mayúsculas, tildes ni símbolos. */
public enum ImportColumn {
    MARQUILLA("Marquilla", "marquilla", "textocompleto", "etiqueta"),
    TIPO_CABLE("Tipo de cable", "tipodecable", "tipocable", "tipo"),
    MEDIO("Medio", "medio"),
    LONGITUD("Longitud (m)", "longitud", "longitudm", "metros"),
    ORIGEN("Origen", "origen", "extremo1"),
    DETALLE_ORIGEN("Detalle origen", "detalleorigen"),
    DESTINO("Destino", "destino", "extremo2"),
    DETALLE_DESTINO("Detalle destino", "detalledestino");

    private final String title;
    private final List<String> aliases;

    ImportColumn(String title, String... aliases) {
        this.title = title;
        this.aliases = List.of(aliases);
    }

    /** Nombre con el que se muestra en mensajes y en la plantilla. */
    public String title() {
        return title;
    }

    public static Optional<ImportColumn> fromHeader(String header) {
        String key = simplify(header);
        if (key.isEmpty()) {
            return Optional.empty();
        }
        for (ImportColumn column : values()) {
            if (column.aliases.contains(key)) {
                return Optional.of(column);
            }
        }
        return Optional.empty();
    }

    static String simplify(String text) {
        if (text == null) {
            return "";
        }
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return decomposed.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
