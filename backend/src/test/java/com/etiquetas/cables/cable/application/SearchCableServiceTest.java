package com.etiquetas.cables.cable.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.etiquetas.cables.cable.application.dto.CableSearchResponse;
import com.etiquetas.cables.cable.application.usecase.SearchCableService;
import com.etiquetas.cables.cable.domain.exception.InvalidSearchException;
import com.etiquetas.cables.cable.domain.model.Cable;
import com.etiquetas.cables.cable.domain.port.CableRepository;
import com.etiquetas.cables.cable.domain.service.CollapseSpacesNormalizer;
import com.etiquetas.cables.cable.domain.service.LevenshteinSimilarity;
import com.etiquetas.cables.cable.domain.service.TextNormalizationChain;
import com.etiquetas.cables.cable.domain.service.UppercaseNormalizer;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SearchCableServiceTest {

    private static final String CODE = "ZX0234 QWE R56";
    private static final long PROJECT_ID = 7L;

    @Mock
    private CableRepository repository;

    private SearchCableService service;

    @BeforeEach
    void setUp() {
        var normalizer = new TextNormalizationChain(List.of(new UppercaseNormalizer(), new CollapseSpacesNormalizer()));
        service = new SearchCableService(repository, normalizer, new LevenshteinSimilarity(), () -> PROJECT_ID);
    }

    @Test
    void returnsExactMatchAfterNormalizing() {
        when(repository.findByCode(PROJECT_ID, CODE)).thenReturn(Optional.of(cable(CODE)));

        CableSearchResponse response = service.search("  zx0234  qwe r56 ");

        assertThat(response.exact()).isNotNull();
        assertThat(response.exact().code()).isEqualTo(CODE);
        assertThat(response.candidates()).isEmpty();
    }

    @Test
    void suggestsClosestCodeWhenOcrConfusesCharacters() {
        when(repository.findByCode(PROJECT_ID, "ZXO234 QWE R56")).thenReturn(Optional.empty());
        when(repository.findAll(PROJECT_ID)).thenReturn(List.of(cable(CODE), cable("ZZZZZZ")));

        CableSearchResponse response = service.search("ZXO234 QWE R56");

        assertThat(response.exact()).isNull();
        assertThat(response.candidates()).hasSize(1);
        assertThat(response.candidates().get(0).cable().code()).isEqualTo(CODE);
    }

    @Test
    void rejectsBlankCode() {
        assertThatThrownBy(() -> service.search("   ")).isInstanceOf(InvalidSearchException.class);
    }

    private static Cable cable(String code) {
        return new Cable(1L, code, "Ejemplo", null, "Wallbox 3", "Puerto 6", "Toma de red", "Rack #2", "Puerto 6", null);
    }
}
