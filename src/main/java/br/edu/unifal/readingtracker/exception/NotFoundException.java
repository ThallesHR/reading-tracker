package br.edu.unifal.readingtracker.exception;

import org.springframework.http.HttpStatus;

import java.util.List;

/** 404: the record does not exist. */
public class NotFoundException extends ApiException {
    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message, List.of());
    }
}
