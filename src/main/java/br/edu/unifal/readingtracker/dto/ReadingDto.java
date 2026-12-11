package br.edu.unifal.readingtracker.dto;

/** Same shape as a reading in seed.json. In requests, id is ignored and bookId comes from the URL when present. */
public record ReadingDto(Long id, Long bookId, String status, Integer yearRead, Double grade,
                         String recommendedBy, String priority, String notes) { }
