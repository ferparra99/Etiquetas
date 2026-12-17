package com.etiquetas.cables.inventory.domain.model;

import java.time.Instant;

/** Fila de la tabla `importacion`. */
public record ImportSummary(
        long id, String archivoNombre, String estado, int totalFilas, int filasOk, int filasError,
        Instant creado, Instant finalizado) {
}
