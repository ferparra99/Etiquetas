package com.etiquetas.cables.inventory.application.usecase;

import com.etiquetas.cables.inventory.application.dto.ExtremoRequest;
import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reglas de forma de una marquilla (límites de las columnas de V1). Sin acceso a la base de datos. */
public final class MarquillaValidator {

    public static final int MAX_TEXTO = 200;
    public static final int MAX_CODIGO = 80;
    public static final int MAX_MEDIO = 20;
    public static final int MAX_TEXTO_EXTREMO = 120;
    public static final int MAX_DETALLE = 80;
    public static final int MAX_PUERTO = 40;
    public static final int MIN_ORDEN = 1;
    public static final int MAX_ORDEN = 3;
    static final BigDecimal MAX_LONGITUD = new BigDecimal("9999.99");

    private MarquillaValidator() {
    }

    public static void validate(MarquillaRequest request) {
        List<String> errors = new ArrayList<>();
        text(errors, request.textoCompleto(), "El texto impreso", MAX_TEXTO, true);
        text(errors, request.codigo(), "El código", MAX_CODIGO, false);
        text(errors, request.medio(), "El medio", MAX_MEDIO, false);
        BigDecimal longitud = request.longitudM();
        if (longitud != null && (longitud.signum() < 0 || longitud.compareTo(MAX_LONGITUD) > 0)) {
            errors.add("La longitud debe estar entre 0 y 9999,99 metros");
        }
        extremos(errors, request.extremos());
        if (!errors.isEmpty()) {
            throw new InvalidInputException(String.join(". ", errors));
        }
    }

    private static void extremos(List<String> errors, List<ExtremoRequest> extremos) {
        Set<Integer> seen = new HashSet<>();
        for (ExtremoRequest e : extremos) {
            Integer orden = e.orden();
            if (orden == null || orden < MIN_ORDEN || orden > MAX_ORDEN) {
                errors.add("El orden de un extremo debe ser 1, 2 o 3");
                continue;
            }
            if (!seen.add(orden)) {
                errors.add("El extremo " + orden + " está repetido");
            }
            String name = "Extremo " + orden + ": ";
            text(errors, e.textoOriginal(), name + "el texto impreso", MAX_TEXTO_EXTREMO, false);
            text(errors, e.detalle(), name + "el detalle", MAX_DETALLE, false);
            text(errors, e.puertoCodigo(), name + "el puerto", MAX_PUERTO, false);
            text(errors, e.puertoAlias(), name + "el alias del puerto", MAX_PUERTO, false);
            if (e.direccion() != null && !e.direccion().isBlank() && !isDirection(e.direccion())) {
                errors.add(name + "la dirección debe ser IN u OUT");
            }
            if (e.puertoCodigo() != null && !e.puertoCodigo().isBlank() && e.equipoId() == null) {
                errors.add(name + "para indicar un puerto hay que elegir primero el equipo");
            }
        }
    }

    private static boolean isDirection(String value) {
        String upper = value.trim().toUpperCase();
        return upper.equals("IN") || upper.equals("OUT");
    }

    private static void text(List<String> errors, String value, String label, int max, boolean required) {
        boolean blank = value == null || value.isBlank();
        if (blank && required) {
            errors.add(label + " es obligatorio");
        } else if (!blank && value.trim().length() > max) {
            errors.add(label + " no puede pasar de " + max + " caracteres");
        }
    }
}
