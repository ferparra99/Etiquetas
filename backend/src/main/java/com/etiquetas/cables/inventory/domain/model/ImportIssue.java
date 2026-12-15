package com.etiquetas.cables.inventory.domain.model;

/** Rechazo o advertencia de una carga. `fila` 0 = sin fila asociada; las advertencias empiezan con "ADVERTENCIA:". */
public record ImportIssue(int fila, String columna, String datoCrudo, String mensaje) {

    public static final String WARNING_PREFIX = "ADVERTENCIA: ";

    public boolean isWarning() {
        return mensaje != null && mensaje.startsWith(WARNING_PREFIX);
    }
}
