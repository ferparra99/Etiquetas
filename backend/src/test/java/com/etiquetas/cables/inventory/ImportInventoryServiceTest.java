package com.etiquetas.cables.inventory;

import static com.etiquetas.cables.support.InMemoryFakes.CABLE_TYPE_D;
import static com.etiquetas.cables.support.InMemoryFakes.PROJECT_ID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.etiquetas.cables.inventory.application.usecase.ImportInventoryService;
import com.etiquetas.cables.inventory.application.usecase.MarquillaService;
import com.etiquetas.cables.inventory.domain.model.ImportColumn;
import com.etiquetas.cables.inventory.domain.model.ImportReport;
import com.etiquetas.cables.inventory.domain.model.ImportRow;
import com.etiquetas.cables.inventory.domain.port.InventoryReader;
import com.etiquetas.cables.label.application.LabelParserFactory;
import com.etiquetas.cables.label.domain.model.LabelFormat;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import com.etiquetas.cables.support.InMemoryFakes;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ImportInventoryServiceTest {

    private InMemoryFakes.Marquillas marquillas;
    private InMemoryFakes.Imports imports;
    private List<ImportRow> rows;
    private ImportInventoryService service;

    @BeforeEach
    void setUp() {
        marquillas = new InMemoryFakes.Marquillas();
        imports = new InMemoryFakes.Imports();
        rows = new ArrayList<>();
        var formats = new InMemoryFakes.Formats();
        formats.formats.add(new LabelFormat(1L, "Con código", "(?P<codigo>[A-Z]\\d{5}) [A-Z]{3}", CABLE_TYPE_D));
        var catalogs = new InMemoryFakes.Catalogs();
        var marquillaService = new MarquillaService(marquillas, new InMemoryFakes.Plant(), catalogs,
                new LabelParserFactory(formats), () -> PROJECT_ID, InMemoryFakes.normalizer());
        InventoryReader reader = input -> rows;
        service = new ImportInventoryService(reader, imports, marquillaService, catalogs, () -> PROJECT_ID);
    }

    private static ImportRow row(int number, Map<ImportColumn, String> values) {
        return new ImportRow(number, values);
    }

    private ImportReport run() {
        InputStream empty = new ByteArrayInputStream(new byte[0]);
        return service.importFile("prueba.xlsx", empty);
    }

    @Test
    void createsValidRowsAndReportsTheRejectedOnes() {
        rows.add(row(2, Map.of(ImportColumn.MARQUILLA, "X12345 ABC", ImportColumn.TIPO_CABLE, "V")));
        rows.add(row(3, Map.of(ImportColumn.MARQUILLA, "Y99999 ABC", ImportColumn.ORIGEN, "PP A 01")));
        rows.add(row(4, Map.of(ImportColumn.MEDIO, "sin marquilla")));

        ImportReport report = run();

        assertThat(report.creadas()).isEqualTo(2);
        assertThat(report.actualizadas()).isEqualTo(0);
        assertThat(report.resumen().totalFilas()).isEqualTo(3);
        assertThat(report.resumen().filasOk()).isEqualTo(2);
        assertThat(report.resumen().filasError()).isEqualTo(1);
        assertThat(report.resumen().estado()).isEqualTo("TERMINADA");
        assertThat(report.incidencias().get(0).fila()).isEqualTo(4);
    }

    @Test
    void importingTheSameFileAgainUpdatesInsteadOfDuplicating() {
        rows.add(row(2, Map.of(ImportColumn.MARQUILLA, "X12345 ABC")));

        run();
        ImportReport second = run();

        assertThat(second.creadas()).isEqualTo(0);
        assertThat(second.actualizadas()).isEqualTo(1);
        assertThat(marquillas.stored.size()).isEqualTo(1);
    }

    @Test
    void reportsAnUnknownCableTypeOnItsRow() {
        rows.add(row(2, Map.of(ImportColumn.MARQUILLA, "X12345 ABC", ImportColumn.TIPO_CABLE, "ZZ")));

        ImportReport report = run();

        assertThat(report.resumen().filasError()).isEqualTo(1);
        assertThat(report.incidencias().get(0).mensaje()).contains("Tipo de cable desconocido");
    }

    @Test
    void reportsABadLengthWithoutStoppingTheImport() {
        rows.add(row(2, Map.of(ImportColumn.MARQUILLA, "X12345 ABC", ImportColumn.LONGITUD, "abc")));
        rows.add(row(3, Map.of(ImportColumn.MARQUILLA, "Y99999 ABC", ImportColumn.LONGITUD, "12,5")));

        ImportReport report = run();

        assertThat(report.creadas()).isEqualTo(1);
        assertThat(report.resumen().filasError()).isEqualTo(1);
    }

    @Test
    void warnsHowManyRowsDidNotMatchAnyFormat() {
        rows.add(row(2, Map.of(ImportColumn.MARQUILLA, "TEXTO LIBRE")));

        ImportReport report = run();

        assertThat(report.resumen().filasError()).isEqualTo(0);
        assertThat(report.incidencias().get(0).fila()).isEqualTo(0);
        assertThat(report.incidencias().get(0).isWarning()).isTrue();
    }

    @Test
    void marksTheImportAsFailedWhenTheFileCannotBeRead() {
        InventoryReader broken = input -> {
            throw new InvalidInputException("No se pudo leer el archivo");
        };
        var catalogs = new InMemoryFakes.Catalogs();
        var marquillaService = new MarquillaService(marquillas, new InMemoryFakes.Plant(), catalogs,
                new LabelParserFactory(new InMemoryFakes.Formats()), () -> PROJECT_ID, InMemoryFakes.normalizer());
        var failing = new ImportInventoryService(broken, imports, marquillaService, catalogs, () -> PROJECT_ID);

        assertThatThrownBy(() -> failing.importFile("malo.xlsx", new ByteArrayInputStream(new byte[0])))
                .isInstanceOf(InvalidInputException.class);
        assertThat(imports.lastState).isEqualTo("FALLIDA");
    }
}
