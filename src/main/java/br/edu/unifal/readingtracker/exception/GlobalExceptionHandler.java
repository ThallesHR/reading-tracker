package br.edu.unifal.readingtracker.exception;

import br.edu.unifal.readingtracker.dto.ErrorResponse;
import br.edu.unifal.readingtracker.dto.FieldErrorDto;
import br.edu.unifal.readingtracker.service.Messages;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;

import java.util.List;
import java.util.stream.Collectors;

/** All API errors are turned into the same JSON body here, in one place. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) {
        return body(ex.getStatus(), ex.getMessage(), ex.getErrors());
    }

    /** Body that is not valid JSON, or a value of the wrong type (e.g. "abc" as a year, "2024-13-45" as a date). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JacksonException je && !je.getPath().isEmpty()) {
            String field = je.getPath().stream()
                    .map(ref -> ref.getPropertyName() != null ? ref.getPropertyName() : String.valueOf(ref.getIndex()))
                    .collect(Collectors.joining("."))
                    .replace("firstReading.", "reading.");
            return body(HttpStatus.BAD_REQUEST, Messages.VALIDATION_FAILED,
                    List.of(new FieldErrorDto(field, Messages.invalidValue(field))));
        }
        return body(HttpStatus.BAD_REQUEST, Messages.MALFORMED_JSON, List.of());
    }

    /** e.g. GET /api/books/abc */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleBadPath(MethodArgumentTypeMismatchException ex) {
        return body(HttpStatus.BAD_REQUEST, Messages.invalidPathValue(ex.getName()), List.of());
    }

    private static ResponseEntity<ErrorResponse> body(HttpStatus status, String message, List<FieldErrorDto> errors) {
        return ResponseEntity.status(status).body(new ErrorResponse(status.value(), message, errors));
    }
}
