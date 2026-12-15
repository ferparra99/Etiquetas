package com.etiquetas.cables.inventory.application.usecase;

import com.etiquetas.cables.inventory.domain.model.ImportIssue;
import com.etiquetas.cables.inventory.domain.model.ImportReport;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import com.etiquetas.cables.inventory.domain.port.ImportRepository;
import com.etiquetas.cables.shared.exception.DomainException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Template Method: el flujo de toda importación (abrir carga → leer → procesar fila a fila → reportar → cerrar)
 * es fijo; cada fuente solo define cómo leer y qué hacer con una fila.
 */
public abstract class AbstractImportUseCase<ROW, CTX> {

    public static final String STATE_FINISHED = "TERMINADA";
    public static final String STATE_FAILED = "FALLIDA";
    static final int MAX_ISSUES_IN_RESPONSE = 200;
    private static final Logger log = LoggerFactory.getLogger(AbstractImportUseCase.class);

    protected enum Outcome { CREATED, UPDATED }

    private final ImportRepository imports;

    protected AbstractImportUseCase(ImportRepository imports) {
        this.imports = imports;
    }

    protected abstract List<ROW> read(InputStream input);

    /** Se ejecuta una vez antes de las filas (cargar catálogos, formatos…). Su resultado viaja a cada fila. */
    protected abstract CTX prepare(long projectId);

    protected abstract Outcome processRow(CTX context, ROW row);

    /** Convierte el fallo de una fila en una incidencia con su número de fila y dato crudo. */
    protected abstract ImportIssue issueFor(ROW row, String message);

    /** Advertencias finales (p. ej. filas sin formato). Se ejecuta una vez después de las filas. */
    protected abstract List<ImportIssue> finish(CTX context);

    public final ImportReport run(long projectId, String fileName, InputStream input) {
        long importId = imports.start(projectId, fileName);
        List<ROW> rows;
        try {
            rows = read(input);
        } catch (RuntimeException ex) {
            imports.addIssues(importId, List.of(new ImportIssue(0, null, null, messageOf(ex))));
            imports.finish(importId, STATE_FAILED, 0, 0, 1);
            throw ex;
        }
        CTX context = prepare(projectId);
        List<ImportIssue> issues = new ArrayList<>();
        int created = 0;
        int updated = 0;
        for (ROW row : rows) {
            try {
                if (processRow(context, row) == Outcome.CREATED) {
                    created++;
                } else {
                    updated++;
                }
            } catch (RuntimeException ex) {
                issues.add(issueFor(row, messageOf(ex)));
            }
        }
        int errors = issues.size();
        issues.addAll(finish(context));
        imports.addIssues(importId, issues);
        imports.finish(importId, STATE_FINISHED, rows.size(), created + updated, errors);
        log.info("Importación {} terminada: {} filas, {} creadas, {} actualizadas, {} con error",
                importId, rows.size(), created, updated, errors);
        ImportSummary summary = imports.find(projectId, importId).orElseThrow();
        return new ImportReport(summary, created, updated, issues.stream().limit(MAX_ISSUES_IN_RESPONSE).toList());
    }

    private static String messageOf(RuntimeException ex) {
        if (ex instanceof DomainException) {
            return ex.getMessage();
        }
        log.warn("Fallo inesperado al importar una fila", ex);
        return "Error inesperado al guardar la fila (revisa el log del servidor)";
    }
}
