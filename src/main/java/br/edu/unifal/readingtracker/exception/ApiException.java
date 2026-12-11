package br.edu.unifal.readingtracker.exception;

import br.edu.unifal.readingtracker.dto.FieldErrorDto;
import org.springframework.http.HttpStatus;

import java.util.List;

/** Thrown by the services; GlobalExceptionHandler turns it into the Section 7 error body. */
public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final List<FieldErrorDto> errors;

    public ApiException(HttpStatus status, String message, List<FieldErrorDto> errors) {
        super(message);
        this.status = status;
        this.errors = List.copyOf(errors);
    }

    public HttpStatus getStatus() { return status; }
    public List<FieldErrorDto> getErrors() { return errors; }
}
