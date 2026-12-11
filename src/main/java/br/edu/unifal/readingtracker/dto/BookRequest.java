package br.edu.unifal.readingtracker.dto;

import java.util.List;

/**
 * Body of POST/PUT /api/books: the fields of BookDto plus an optional first reading (FR-03).
 * On POST, a non-null firstReading is created together with the book in one transaction,
 * so the user can add a book to the wishlist (or log it as read) with a single Save.
 * Errors in it are reported with the prefix "reading." (e.g. "reading.yearRead").
 */
public record BookRequest(String title, List<Long> authorIds, Integer publicationYear,
                          String form, String mode, String content, List<Long> themeIds,
                          ReadingDto firstReading) { }
