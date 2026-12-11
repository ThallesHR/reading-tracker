package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.*;
import br.edu.unifal.readingtracker.model.*;
import br.edu.unifal.readingtracker.repository.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

/**
 * FR-07: loads src/main/resources/seed.json into the database.
 * Seed IDs are NOT copied: the database generates new IDs, and a Map from each seed ID to the
 * saved entity turns references (countryId, authorIds, themeIds, bookId) into the saved objects.
 */
@Service
public class SeedService {
    private static final String SEED_FILE = "seed.json";

    private final ObjectMapper objectMapper;   // Jackson 3 (tools.jackson.databind)
    private final CountryRepository countries;
    private final ThemeRepository themes;
    private final AuthorRepository authors;
    private final BookRepository books;
    private final ReadingRepository readings;

    public SeedService(ObjectMapper objectMapper, CountryRepository countries, ThemeRepository themes,
                       AuthorRepository authors, BookRepository books, ReadingRepository readings) {
        this.objectMapper = objectMapper;
        this.countries = countries;
        this.themes = themes;
        this.authors = authors;
        this.books = books;
        this.readings = readings;
    }

    /** True when no table has data: only then is the seed loaded at startup. */
    @Transactional(readOnly = true)
    public boolean isDatabaseEmpty() {
        return countries.count() == 0 && themes.count() == 0 && authors.count() == 0
                && books.count() == 0 && readings.count() == 0;
    }

    /** POST /api/reset: deletes all data and loads the seed again, in one transaction. */
    @Transactional
    public void reset() {
        readings.deleteAllInBatch();
        books.deleteAll();               // one by one, so the book_author / book_theme rows go too
        books.flush();
        authors.deleteAllInBatch();
        themes.deleteAllInBatch();
        countries.deleteAllInBatch();
        loadSeed();
    }

    /** Inserts countries, themes, authors, books and readings, in this order. */
    @Transactional
    public void loadSeed() {
        SeedData seed = readSeedFile();

        Map<Long, Country> countryById = new HashMap<>();
        for (CountryDto c : seed.countries()) {
            countryById.put(c.id(), countries.save(new Country(c.name())));
        }

        Map<Long, Theme> themeById = new HashMap<>();
        for (ThemeDto t : seed.themes()) {
            themeById.put(t.id(), themes.save(new Theme(t.name())));
        }

        Map<Long, Author> authorById = new HashMap<>();
        for (AuthorDto a : seed.authors()) {
            Author author = new Author();
            author.setName(a.name());
            author.setCountry(a.countryId() == null ? null : countryById.get(a.countryId()));
            author.setBirthDate(a.birthDate());
            author.setDeathDate(a.deathDate());
            authorById.put(a.id(), authors.save(author));
        }

        Map<Long, Book> bookById = new HashMap<>();
        for (BookDto b : seed.books()) {
            Book book = new Book();
            book.setTitle(b.title());
            book.setPublicationYear(b.publicationYear());
            book.setForm(b.form());
            book.setMode(b.mode());
            book.setContent(b.content());
            b.authorIds().forEach(id -> book.getAuthors().add(authorById.get(id)));
            b.themeIds().forEach(id -> book.getThemes().add(themeById.get(id)));
            bookById.put(b.id(), books.save(book));
        }

        for (ReadingDto r : seed.readings()) {
            Reading reading = new Reading();
            reading.setBook(bookById.get(r.bookId()));
            reading.setStatus(r.status());
            reading.setYearRead(r.yearRead());
            reading.setGrade(r.grade());
            reading.setRecommendedBy(r.recommendedBy());
            reading.setPriority(r.priority());
            reading.setNotes(r.notes());
            readings.save(reading);
        }
    }

    private SeedData readSeedFile() {
        try (InputStream in = new ClassPathResource(SEED_FILE).getInputStream()) {
            return objectMapper.readValue(in, SeedData.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + SEED_FILE, e);
        }
    }
}
