package com.etiquetas.cables.project.domain.port;

/** Proyecto sobre el que opera la aplicación. En la v1 es uno solo; con login será el del usuario. */
public interface ProjectContext {

    long activeProjectId();
}
