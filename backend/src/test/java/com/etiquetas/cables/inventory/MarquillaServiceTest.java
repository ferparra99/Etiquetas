package com.etiquetas.cables.inventory;

import static com.etiquetas.cables.support.InMemoryFakes.CABLE_TYPE_D;
import static com.etiquetas.cables.support.InMemoryFakes.PROJECT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.etiquetas.cables.inventory.application.dto.ExtremoRequest;
import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.inventory.application.usecase.MarquillaService;
import com.etiquetas.cables.inventory.application.usecase.MarquillaUseCase;
import com.etiquetas.cables.inventory.domain.model.Marquilla;
import com.etiquetas.cables.label.application.LabelParserFactory;
import com.etiquetas.cables.label.domain.model.LabelFormat;
import com.etiquetas.cables.shared.exception.ConflictException;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import com.etiquetas.cables.shared.exception.NotFoundException;
import com.etiquetas.cables.support.InMemoryFakes;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MarquillaServiceTest {

    private InMemoryFakes.Marquillas repository;
    private InMemoryFakes.Formats formats;
    private MarquillaService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryFakes.Marquillas();
        formats = new InMemoryFakes.Formats();
        formats.formats.add(new LabelFormat(1L, "Con código", "(?P<codigo>[A-Z]\\d{5}) [A-Z]{3}", CABLE_TYPE_D));
        service = new MarquillaService(repository, new InMemoryFakes.Plant(), new InMemoryFakes.Catalogs(),
                new LabelParserFactory(formats), () -> PROJECT_ID, InMemoryFakes.normalizer());
    }

    private static MarquillaRequest request(String texto) {
        return new MarquillaRequest(null, texto, null, null, null, true, List.of());
    }

    @Test
    void createDerivesCodeAndTypeFromTheMatchingFormat() {
        Marquilla created = service.create(request("  x12345   abc "));

        assertThat(created.codigo()).isEqualTo("X12345");
        assertThat(created.textoCompleto()).isEqualTo("X12345 ABC");
        assertThat(created.formatoId()).isEqualTo(1L);
        assertThat(created.tipoCableId()).isEqualTo(CABLE_TYPE_D);
    }

    @Test
    void createUsesTheFullTextAsCodeWhenNoFormatMatches() {
        Marquilla created = service.create(request("otro texto"));

        assertThat(created.codigo()).isEqualTo("OTRO TEXTO");
        assertThat(created.formatoId()).isNull();
    }

    @Test
    void createKeepsTheCodeTheUserTyped() {
        var typed = new MarquillaRequest("mi-codigo", "otro texto", null, null, null, true, List.of());

        assertThat(service.create(typed).codigo()).isEqualTo("MI-CODIGO");
    }

    @Test
    void createRejectsADuplicatedCode() {
        service.create(request("X12345 ABC"));

        assertThatThrownBy(() -> service.create(request("x12345 abc"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void createRejectsAnUnknownEquipo() {
        var withBadEnd = new MarquillaRequest(null, "T", null, null, null, true,
                List.of(new ExtremoRequest(1, null, null, 99L, null, null, null)));

        assertThatThrownBy(() -> service.create(withBadEnd))
                .isInstanceOf(InvalidInputException.class)
                .hasMessageContaining("equipo");
    }

    @Test
    void createRejectsAnUnknownCableType() {
        var badType = new MarquillaRequest(null, "T", 999L, null, null, true, List.of());

        assertThatThrownBy(() -> service.create(badType)).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void updateCanKeepItsOwnCodeButNotTakeAnotherOne() {
        long first = service.create(request("X12345 ABC")).id();
        service.create(request("Y99999 ABC"));

        assertThat(service.update(first, request("x12345 abc")).codigo()).isEqualTo("X12345");
        assertThatThrownBy(() -> service.update(first, request("Y99999 ABC"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void getFailsWhenTheMarquillaDoesNotExist() {
        assertThatThrownBy(() -> service.get(404L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void upsertCreatesThenCompletesTheSameMarquilla() {
        var parser = service.parserForActiveProject();

        MarquillaUseCase.UpsertResult first = service.upsert(request("X12345 ABC"), parser);
        MarquillaUseCase.UpsertResult second = service.upsert(request("X12345 ABC"), parser);

        assertThat(first.created()).isTrue();
        assertThat(first.formatMatched()).isTrue();
        assertThat(second.created()).isFalse();
        assertThat(second.id()).isEqualTo(first.id());
        assertThat(repository.stored.size()).isEqualTo(1);
    }
}
