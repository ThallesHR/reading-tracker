package br.edu.unifal.readingtracker.dto;

import java.time.LocalDate;

/** Same shape as an author in seed.json. Dates travel as "YYYY-MM-DD". The id is ignored in requests. */
public record AuthorDto(Long id, String name, Long countryId, LocalDate birthDate, LocalDate deathDate) { }
