package br.edu.unifal.readingtracker.dto;

import java.util.List;

/** Body of every 400, 404 and 409 response (Section 7). errors is empty for 404 and 409. */
public record ErrorResponse(int status, String message, List<FieldErrorDto> errors) { }
