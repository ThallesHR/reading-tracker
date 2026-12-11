package br.edu.unifal.readingtracker.exception;

import org.springframework.http.HttpStatus;

import java.util.List;

/** 409: duplicate name, or deleting an author linked to books. */
public class ConflictException extends ApiException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message, List.of());
    }
}
