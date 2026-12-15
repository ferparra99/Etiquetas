package com.etiquetas.cables.shared.constants;

import java.util.List;

/** Claves de las clases de catálogo definidas en la tabla `catalogo_tipo`. */
public final class CatalogKeys {

    public static final String TIPO_CABLE = "TIPO_CABLE";
    public static final String TIPO_UBICACION = "TIPO_UBICACION";
    public static final String TIPO_EQUIPO = "TIPO_EQUIPO";
    public static final List<String> ALL = List.of(TIPO_CABLE, TIPO_UBICACION, TIPO_EQUIPO);

    private CatalogKeys() {
    }
}
