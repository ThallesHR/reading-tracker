package br.edu.unifal.readingtracker.dto;

/** One invalid field and the reason. */
public record FieldErrorDto(String field, String message) { }
