package com.etiquetas.cables.location.application.dto;

/**
 * Alta de un equipo. La ubicación se indica por id o, si aún no existe, por código y tipo (se crea al vuelo).
 * Sin ninguna de las dos, el equipo queda sin ubicación.
 */
public record CreateEquipoRequest(
        Long tipoId, String codigo, Long ubicacionId, String ubicacionCodigo, Long ubicacionTipoId) {
}
