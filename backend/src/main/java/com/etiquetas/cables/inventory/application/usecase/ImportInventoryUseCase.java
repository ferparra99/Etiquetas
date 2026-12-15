package com.etiquetas.cables.inventory.application.usecase;

import com.etiquetas.cables.inventory.domain.model.ImportReport;
import com.etiquetas.cables.inventory.domain.model.ImportSummary;
import java.io.InputStream;
import java.util.List;

public interface ImportInventoryUseCase {

    ImportReport importFile(String fileName, InputStream input);

    ImportReport report(long importId);

    List<ImportSummary> latest();
}
