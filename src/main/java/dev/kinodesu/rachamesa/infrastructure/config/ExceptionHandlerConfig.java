package dev.kinodesu.rachamesa.infrastructure.config;

import dev.kinodesu.rachamesa.domain.entity.Error;
import dev.kinodesu.rachamesa.domain.entity.Errors;
import dev.kinodesu.rachamesa.domain.exception.InvalidValueException;
import dev.kinodesu.rachamesa.domain.exception.UnauthorizedException;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.NoSuchElementException;

/**
 * Todo erro da API sai no formato {@code { errors: [{ code, message, level, description }] }},
 * inclusive os do próprio Spring (id inválido, JSON malformado, rota inexistente...).
 */
@Slf4j
@RestControllerAdvice
public class ExceptionHandlerConfig extends ResponseEntityExceptionHandler {

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Errors> handlerEntityNotFoundException(EntityNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", ex.getMessage(), Error.LevelEnum.ERROR);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Errors> handlerNoSuchElementException(NoSuchElementException ex) {
        return build(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Registro não encontrado.", Error.LevelEnum.ERROR);
    }

    @ExceptionHandler(InvalidValueException.class)
    public ResponseEntity<Errors> handlerInvalidValueException(InvalidValueException ex) {
        return build(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", ex.getMessage(), Error.LevelEnum.WARNING);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<Errors> handlerUnauthorizedException(UnauthorizedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", ex.getMessage(), Error.LevelEnum.WARNING);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Errors> handlerDataIntegrityViolationException(DataIntegrityViolationException ex) {
        log.warn("Violação de integridade de dados", ex);
        return build(HttpStatus.CONFLICT, "CONFLICT",
                "Os dados enviados conflitam com os dados existentes.", Error.LevelEnum.WARNING);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Errors> handlerUnexpectedException(Exception ex) {
        log.error("Erro inesperado", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "Erro interno. Tente novamente em instantes.", Error.LevelEnum.ERROR);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode statusCode,
            WebRequest request
    ) {
        int status = statusCode.value();

        String message;
        String code;

        switch (status) {
            case 400 -> {
                code = "INVALID_REQUEST";
                message = "Requisição inválida. Verifique os dados enviados.";
            }
            case 404 -> {
                code = "RESOURCE_NOT_FOUND";
                message = "Recurso não encontrado.";
            }
            case 405 -> {
                code = "METHOD_NOT_ALLOWED";
                message = "Método não permitido.";
            }
            case 406, 415 -> {
                code = "UNSUPPORTED_FORMAT";
                message = "Formato de requisição não suportado.";
            }
            default -> {
                code = status >= 500 ? "INTERNAL_SERVER_ERROR" : "INVALID_REQUEST";
                message = status >= 500
                        ? "Erro interno. Tente novamente em instantes."
                        : "Não foi possível processar a requisição.";
            }
        }

        Error.LevelEnum level = status >= 500 || status == 404 ? Error.LevelEnum.ERROR : Error.LevelEnum.WARNING;

        Errors errors = new Errors().addErrorsItem(new Error(code, message, level, message));

        return new ResponseEntity<>(errors, headers, statusCode);
    }

    private ResponseEntity<Errors> build(HttpStatus status, String code, String message, Error.LevelEnum level) {
        Errors errors = new Errors().addErrorsItem(new Error(code, message, level, message));
        return new ResponseEntity<>(errors, status);
    }
}
