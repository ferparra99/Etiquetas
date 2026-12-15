package com.etiquetas.cables.label;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.etiquetas.cables.label.domain.service.RegexPatternTranslator;
import java.util.regex.Matcher;
import java.util.regex.PatternSyntaxException;
import org.junit.jupiter.api.Test;

class RegexPatternTranslatorTest {

    @Test
    void translatesPythonNamedGroupsToJava() {
        var translated = RegexPatternTranslator.translate("(?P<rack>\\d+)-(?P<pto>\\d+)");

        Matcher matcher = translated.pattern().matcher("12-07");

        assertThat(matcher.matches()).isTrue();
        assertThat(matcher.group("rack")).isEqualTo("12");
        assertThat(matcher.group("pto")).isEqualTo("07");
    }

    @Test
    void removesUnderscoresBecauseJavaDoesNotAllowThemInGroupNames() {
        var translated = RegexPatternTranslator.translate("(?P<panel_a>[A-Z]+)(?P<puerto_a>\\d+)");

        assertThat(translated.javaToOriginalName().get("panela")).isEqualTo("panel_a");
        assertThat(translated.javaToOriginalName().get("puertoa")).isEqualTo("puerto_a");
        assertThat(translated.pattern().matcher("AB12").matches()).isTrue();
    }

    @Test
    void keepsEscapesAndStillTranslatesTheGroupThatFollowsThem() {
        var literalParentheses = RegexPatternTranslator.translate("\\(abc\\)");
        var escapedBackslash = RegexPatternTranslator.translate("\\\\(?P<x>a)");

        assertThat(literalParentheses.pattern().matcher("(abc)").matches()).isTrue();
        Matcher matcher = escapedBackslash.pattern().matcher("\\a");
        assertThat(matcher.matches()).isTrue();
        assertThat(matcher.group("x")).isEqualTo("a");
    }

    @Test
    void translatesBackReferences() {
        var translated = RegexPatternTranslator.translate("(?P<l>[A-Z])(?P=l)");

        assertThat(translated.pattern().matcher("AA").matches()).isTrue();
        assertThat(translated.pattern().matcher("AB").matches()).isFalse();
    }

    @Test
    void matchesIgnoringCase() {
        var translated = RegexPatternTranslator.translate("(?P<codigo>[A-Z]\\d{2})");

        assertThat(translated.pattern().matcher("a12").matches()).isTrue();
    }

    @Test
    void rejectsInvalidPatterns() {
        assertThatThrownBy(() -> RegexPatternTranslator.translate("(")).isInstanceOf(PatternSyntaxException.class);
    }
}
