package com.etiquetas.cables.project.domain.exception;

import com.etiquetas.cables.shared.exception.DomainException;
import com.etiquetas.cables.shared.exception.ErrorType;

public class ProjectNotConfiguredException extends DomainException {

    public ProjectNotConfiguredException(String projectName) {
        super(ErrorType.CONFIGURATION,
                "El proyecto activo «" + projectName + "» no existe o está inactivo en la base de datos. "
                        + "Revisa ETIQUETAS_PROYECTO o crea el proyecto (database/scripts/nuevo_proyecto.sql).");
    }
}
