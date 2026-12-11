package com.etiquetas.cables.cable.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.etiquetas.cables.cable.domain.service.LevenshteinSimilarity;
import org.junit.jupiter.api.Test;

class LevenshteinSimilarityTest {

    private final LevenshteinSimilarity similarity = new LevenshteinSimilarity();

    @Test
    void identicalTextsScoreOne() {
        assertThat(similarity.score("ZX0234 QWE R56", "ZX0234 QWE R56")).isEqualTo(1.0);
    }

    @Test
    void oneConfusedCharacterLowersScoreSlightly() {
        // 1 sustitución (O por 0) sobre 14 caracteres
        assertThat(similarity.score("ZXO234 QWE R56", "ZX0234 QWE R56")).isCloseTo(1.0 - 1.0 / 14, within(0.0001));
    }

    @Test
    void unrelatedTextsScoreLow() {
        assertThat(similarity.score("ZZZZZZ", "ZX0234 QWE R56")).isLessThan(0.3);
    }
}
