package com.etiquetas.cables.inventory.domain.model;

import java.util.List;

/** Resultado de una carga. `creadas` y `actualizadas` solo se conocen al terminar la carga (no se guardan). */
public record ImportReport(ImportSummary resumen, int creadas, int actualizadas, List<ImportIssue> incidencias) {

    public ImportReport {
        incidencias = List.copyOf(incidencias);
    }
}
