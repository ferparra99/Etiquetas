package com.etiquetas.cables.label;

import static org.assertj.core.api.Assertions.assertThat;

import com.etiquetas.cables.label.domain.model.LabelFormat;
import com.etiquetas.cables.label.domain.model.ParsedLabel;
import com.etiquetas.cables.label.domain.service.RegexLabelParser;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Los formatos de estas pruebas son inventados: no representan marquillas reales. */
class RegexLabelParserTest {

    private static final LabelFormat WITH_CODE =
            new LabelFormat(1L, "Con código", "(?P<codigo>[A-Z]\\d{5}) (?P<alias_puerto>[A-Z]{3} [A-Z]{2}\\d{2})", 10L);
    private static final LabelFormat WITHOUT_CODE =
            new LabelFormat(2L, "Sin código", "(?P<tipo>IDC) (?P<alias_puerto>[A-Z]{2}\\d{2})", null);

    @Test
    void parsesWithTheFirstFormatThatMatches() {
        var parser = new RegexLabelParser(List.of(WITH_CODE, WITHOUT_CODE));

        Optional<ParsedLabel> parsed = parser.parse("X12345 ABC XY12");

        assertThat(parsed).isPresent();
        assertThat(parsed.get().format().id()).isEqualTo(1L);
        assertThat(parsed.get().group("codigo")).contains("X12345");
        assertThat(parsed.get().group("alias_puerto")).contains("ABC XY12");
    }

    @Test
    void usesFullTextAsCodeWhenFormatHasNoCodeGroup() {
        var parser = new RegexLabelParser(List.of(WITH_CODE, WITHOUT_CODE));

        ParsedLabel parsed = parser.parse("IDC AA23").orElseThrow();

        assertThat(parsed.format().id()).isEqualTo(2L);
        assertThat(parsed.codeOr("IDC AA23")).isEqualTo("IDC AA23");
    }

    @Test
    void returnsEmptyWhenNothingMatches() {
        var parser = new RegexLabelParser(List.of(WITH_CODE, WITHOUT_CODE));

        assertThat(parser.parse("TEXTO CUALQUIERA")).isEmpty();
        assertThat(parser.parse("   ")).isEmpty();
    }

    @Test
    void skipsFormatsWhosePatternIsInvalid() {
        var broken = new LabelFormat(3L, "Roto", "(", null);
        var parser = new RegexLabelParser(List.of(broken, WITHOUT_CODE));

        assertThat(parser.parse("IDC AA23")).isPresent();
    }

    @Test
    void matchesLowerCaseText() {
        var parser = new RegexLabelParser(List.of(WITH_CODE));

        assertThat(parser.parse("x12345 abc xy12")).isPresent();
    }
}
