package com.etiquetas.cables.inventory;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.etiquetas.cables.inventory.application.dto.ExtremoRequest;
import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.inventory.application.usecase.MarquillaValidator;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarquillaValidatorTest {

    private static MarquillaRequest request(String texto, BigDecimal longitud, ExtremoRequest... extremos) {
        return new MarquillaRequest(null, texto, null, null, longitud, true, List.of(extremos));
    }

    private static ExtremoRequest extremo(Integer orden, Long equipoId, String puerto, String direccion) {
        return new ExtremoRequest(orden, null, null, equipoId, puerto, null, direccion);
    }

    @Test
    void acceptsAValidRequest() {
        MarquillaValidator.validate(request("TEXTO 1", new BigDecimal("12.5"), extremo(1, 5L, "06", "OUT"), extremo(2, null, null, null)));
    }

    @Test
    void requiresTheText() {
        assertThatThrownBy(() -> MarquillaValidator.validate(request("  ", null)))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("texto impreso");
    }

    @Test
    void rejectsTextLongerThanTheColumn() {
        assertThatThrownBy(() -> MarquillaValidator.validate(request("X".repeat(201), null)))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void rejectsLengthOutOfRange() {
        assertThatThrownBy(() -> MarquillaValidator.validate(request("T", new BigDecimal("10000"))))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("longitud");
    }

    @Test
    void rejectsRepeatedOrOutOfRangeEnds() {
        assertThatThrownBy(() -> MarquillaValidator.validate(request("T", null, extremo(1, null, null, null), extremo(1, null, null, null))))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("repetido");
        assertThatThrownBy(() -> MarquillaValidator.validate(request("T", null, extremo(4, null, null, null))))
                .isInstanceOf(InvalidInputException.class);
    }

    @Test
    void requiresAnEquipoToSetAPort() {
        assertThatThrownBy(() -> MarquillaValidator.validate(request("T", null, extremo(1, null, "06", null))))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("equipo");
    }

    @Test
    void rejectsAnInvalidDirection() {
        assertThatThrownBy(() -> MarquillaValidator.validate(request("T", null, extremo(1, 5L, "06", "ARRIBA"))))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("IN u OUT");
    }
}
