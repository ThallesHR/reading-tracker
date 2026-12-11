package br.edu.unifal.readingtracker.dto;

import java.util.List;

/** Same shape as a book in seed.json: authors and themes are referenced by ID. */
public record BookDto(Long id, String title, List<Long> authorIds, Integer publicationYear,
                      String form, String mode, String content, List<Long> themeIds) { }
