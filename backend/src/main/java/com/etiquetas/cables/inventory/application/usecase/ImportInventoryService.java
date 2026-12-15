package com.etiquetas.cables.inventory.application.usecase;

import com.etiquetas.cables.inventory.application.dto.ExtremoRequest;
import com.etiquetas.cables.inventory.application.dto.MarquillaRequest;
import com.etiquetas.cables.inventory.domain.model.ImportColumn;
import com.etiquetas.cables.inventory.domain.model.ImportIssue;
import com.etiquetas.cables.inventory.domain.model.ImportReport;
import com.etiquetas.cables.inventory.domain.model.ImportRow;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import com.etiquetas.cables.inventory.domain.port.ImportRepository;
import com.etiquetas.cables.inventory.domain.port.InventoryReader;
import com.etiquetas.cables.label.domain.port.LabelParser;
import com.etiquetas.cables.location.domain.model.CatalogoItem;
import com.etiquetas.cables.location.domain.port.CatalogRepository;
import com.etiquetas.cables.project.domain.port.ProjectContext;
import com.etiquetas.cables.shared.constants.CatalogKeys;
import com.etiquetas.cables.shared.exception.InvalidInputException;
import com.etiquetas.cables.shared.exception.NotFoundException;
import com.etiquetas.cables.shared.logging.LogFeature;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Importa el Excel de marquillas. Cada fila pasa por el mismo caso de uso que el formulario (`MarquillaUseCase`),
 * así las reglas son idénticas. Se aceptan las columnas de {@link ImportColumn}; solo «Marquilla» es obligatoria.
 * Importar de nuevo no duplica: si el código ya existe se completan sus datos.
 */
@Service
public class ImportInventoryService extends AbstractImportUseCase<ImportRow, ImportInventoryService.Run> implements ImportInventoryUseCase {

    static final int LATEST = 10;
    static final int ISSUE_LIMIT = 1000;
    private static final int FIRST_END = 1;
    private static final int SECOND_END = 2;

    private final InventoryReader reader;
    private final ImportRepository imports;
    private final MarquillaUseCase marquillas;
    private final CatalogRepository catalogs;
    private final ProjectContext project;

    /** Lo que se prepara una vez por carga y se comparte entre sus filas (no vive en el servicio). */
    static final class Run {
        private final LabelParser parser;
        private final Map<String, Long> cableTypeIds;
        private int withoutFormat;

        Run(LabelParser parser, Map<String, Long> cableTypeIds) {
            this.parser = parser;
            this.cableTypeIds = cableTypeIds;
        }
    }

    public ImportInventoryService(InventoryReader reader, ImportRepository imports, MarquillaUseCase marquillas,
            CatalogRepository catalogs, ProjectContext project) {
        super(imports);
        this.reader = reader;
        this.imports = imports;
        this.marquillas = marquillas;
        this.catalogs = catalogs;
        this.project = project;
    }

    @Override
    @LogFeature("inventory.import")
    public ImportReport importFile(String fileName, InputStream input) {
        return run(project.activeProjectId(), fileName, input);
    }

    @Override
    @LogFeature("inventory.import.report")
    public ImportReport report(long importId) {
        long projectId = project.activeProjectId();
        ImportSummary summary = imports.find(projectId, importId)
                .orElseThrow(() -> new NotFoundException("La importación no existe"));
        return new ImportReport(summary, 0, 0, imports.issues(importId, ISSUE_LIMIT));
    }

    @Override
    @LogFeature("inventory.import.latest")
    public List<ImportSummary> latest() {
        return imports.latest(project.activeProjectId(), LATEST);
    }

    @Override
    protected List<ImportRow> read(InputStream input) {
        return reader.read(input);
    }

    @Override
    protected Run prepare(long projectId) {
        Map<String, Long> ids = new HashMap<>();
        for (CatalogoItem item : catalogs.findItems(projectId, CatalogKeys.TIPO_CABLE)) {
            ids.put(item.codigo().toUpperCase(Locale.ROOT), item.id());
        }
        return new Run(marquillas.parserForActiveProject(), ids);
    }

    @Override
    protected Outcome processRow(Run run, ImportRow row) {
        String texto = row.value(ImportColumn.MARQUILLA)
                .orElseThrow(() -> new InvalidInputException("La fila no tiene el texto de la marquilla"));
        MarquillaRequest request = new MarquillaRequest(null, texto, cableTypeOf(run, row),
                row.value(ImportColumn.MEDIO).orElse(null), lengthOf(row), true, endsOf(row));
        MarquillaUseCase.UpsertResult result = marquillas.upsert(request, run.parser);
        if (!result.formatMatched()) {
            run.withoutFormat++;
        }
        return result.created() ? Outcome.CREATED : Outcome.UPDATED;
    }

    @Override
    protected List<ImportIssue> finish(Run run) {
        if (run.withoutFormat == 0) {
            return List.of();
        }
        return List.of(new ImportIssue(0, ImportColumn.MARQUILLA.title(), null, ImportIssue.WARNING_PREFIX
                + run.withoutFormat + " marquillas no coinciden con ningún formato activo: se guardaron con el texto "
                + "completo como código"));
    }

    @Override
    protected ImportIssue issueFor(ImportRow row, String message) {
        return new ImportIssue(row.rowNumber(), ImportColumn.MARQUILLA.title(),
                row.value(ImportColumn.MARQUILLA).orElse(null), message);
    }

    private Long cableTypeOf(Run run, ImportRow row) {
        return row.value(ImportColumn.TIPO_CABLE).map(code -> {
            Long id = run.cableTypeIds.get(code.trim().toUpperCase(Locale.ROOT));
            if (id == null) {
                throw new InvalidInputException("Tipo de cable desconocido: «" + code + "»");
            }
            return id;
        }).orElse(null);
    }

    private BigDecimal lengthOf(ImportRow row) {
        return row.value(ImportColumn.LONGITUD).map(text -> {
            try {
                return new BigDecimal(text.trim().replace(',', '.'));
            } catch (NumberFormatException ex) {
                throw new InvalidInputException("La longitud «" + text + "» no es un número");
            }
        }).orElse(null);
    }

    /** Origen y destino llegan como texto impreso; si el origen coincide con el alias de un puerto, se resuelve. */
    private List<ExtremoRequest> endsOf(ImportRow row) {
        List<ExtremoRequest> ends = new ArrayList<>();
        addEnd(ends, FIRST_END, row.value(ImportColumn.ORIGEN).orElse(null), row.value(ImportColumn.DETALLE_ORIGEN).orElse(null));
        addEnd(ends, SECOND_END, row.value(ImportColumn.DESTINO).orElse(null), row.value(ImportColumn.DETALLE_DESTINO).orElse(null));
        return ends;
    }

    private static void addEnd(List<ExtremoRequest> ends, int orden, String text, String detail) {
        if (text != null || detail != null) {
            ends.add(new ExtremoRequest(orden, text, detail, null, null, text, null));
        }
    }
}
