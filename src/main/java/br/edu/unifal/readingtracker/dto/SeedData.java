package br.edu.unifal.readingtracker.dto;

import java.util.List;

/** The five arrays of seed.json, read with Jackson's ObjectMapper. */
public record SeedData(List<CountryDto> countries, List<AuthorDto> authors, List<ThemeDto> themes,
                       List<BookDto> books, List<ReadingDto> readings) { }
