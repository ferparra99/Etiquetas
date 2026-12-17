package com.etiquetas.cables.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.etiquetas.cables.inventory.domain.model.ImportColumn;
import org.junit.jupiter.api.Test;

class ImportColumnTest {

    @Test
    void recognizesHeadersIgnoringCaseAccentsAndSymbols() {
        assertThat(ImportColumn.fromHeader("Marquilla")).contains(ImportColumn.MARQUILLA);
        assertThat(ImportColumn.fromHeader("  MARQUILLA ")).contains(ImportColumn.MARQUILLA);
        assertThat(ImportColumn.fromHeader("Tipo de cable")).contains(ImportColumn.TIPO_CABLE);
        assertThat(ImportColumn.fromHeader("Longitud (m)")).contains(ImportColumn.LONGITUD);
        assertThat(ImportColumn.fromHeader("Detalle destino")).contains(ImportColumn.DETALLE_DESTINO);
        assertThat(ImportColumn.fromHeader("ORIGEN")).contains(ImportColumn.ORIGEN);
    }

    @Test
    void ignoresUnknownOrEmptyHeaders() {
        assertThat(ImportColumn.fromHeader("Observaciones")).isEmpty();
        assertThat(ImportColumn.fromHeader("")).isEmpty();
        assertThat(ImportColumn.fromHeader(null)).isEmpty();
    }
}
