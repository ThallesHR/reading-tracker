package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.FieldErrorDto;
import br.edu.unifal.readingtracker.exception.ValidationException;

import java.util.ArrayList;
import java.util.List;

/** Collects the invalid fields of one request; throws a 400 if there is any. */
public class FieldErrors {
    private final List<FieldErrorDto> errors = new ArrayList<>();

    public void add(String field, String message) {
        errors.add(new FieldErrorDto(field, message));
    }

    public void throwIfAny() {
        if (!errors.isEmpty()) throw new ValidationException(errors);
    }

    /** Trims text; blank becomes null. */
    public static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Adds an error if the (already cleaned) text is longer than max. */
    public void maxLength(String field, String value, int max) {
        if (value != null && value.length() > max) add(field, Messages.tooLong(max));
    }
}
