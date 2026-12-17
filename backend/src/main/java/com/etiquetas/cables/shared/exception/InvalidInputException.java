package com.etiquetas.cables.shared.exception;

public class InvalidInputException extends DomainException {

    public InvalidInputException(String message) {
        super(ErrorType.INVALID_INPUT, message);
    }
}
