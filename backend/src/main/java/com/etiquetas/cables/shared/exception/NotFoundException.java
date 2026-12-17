package com.etiquetas.cables.shared.exception;

public class NotFoundException extends DomainException {

    public NotFoundException(String message) {
        super(ErrorType.NOT_FOUND, message);
    }
}
