package dev.kinodesu.rachamesa.domain.exception;

import lombok.Getter;

@Getter
public class InvalidValueException extends RuntimeException {

    public InvalidValueException(String message) {
        super(message);
    }
}
