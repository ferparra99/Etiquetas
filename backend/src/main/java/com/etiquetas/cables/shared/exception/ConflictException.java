package com.etiquetas.cables.shared.exception;

public class ConflictException extends DomainException {

    public ConflictException(String message) {
        super(ErrorType.CONFLICT, message);
    }
}
