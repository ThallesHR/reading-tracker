package br.edu.unifal.readingtracker.exception;

import br.edu.unifal.readingtracker.dto.FieldErrorDto;
import br.edu.unifal.readingtracker.service.Messages;
import org.springframework.http.HttpStatus;

import java.util.List;

/** 400: one or more fields broke a Section 4 rule. */
public class ValidationException extends ApiException {
    public ValidationException(List<FieldErrorDto> errors) {
        super(HttpStatus.BAD_REQUEST, Messages.VALIDATION_FAILED, errors);
    }
}
