package com.etiquetas.cables.inventory.domain.model;

/**
 * Lo que se quiere guardar de un extremo. Con `equipoId` y `puertoCodigo` el puerto se busca o se crea en ese equipo.
 * Sin ellos, `puertoAlias` solo sirve para encontrar un puerto que ya exista (notación jackfield).
 */
public record ExtremoDraft(
        int orden,
        String textoOriginal,
        String detalle,
        Long equipoId,
        String puertoCodigo,
        String puertoAlias,
        String direccion) {
}
