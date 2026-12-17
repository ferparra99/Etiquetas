package com.etiquetas.cables.inventory.domain.port;

import com.etiquetas.cables.inventory.domain.model.ImportRow;
import java.io.InputStream;
import java.util.List;

/** Abstrae la fuente del inventario: hoy un Excel (.xlsx); mañana puede ser un CSV u otra. */
public interface InventoryReader {

    /** @throws com.etiquetas.cables.shared.exception.InvalidInputException si el archivo no se puede leer. */
    List<ImportRow> read(InputStream input);
}
