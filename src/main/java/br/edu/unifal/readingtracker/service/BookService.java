package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.BookDto;
import br.edu.unifal.readingtracker.dto.BookRequest;
import br.edu.unifal.readingtracker.dto.DtoMapper;
import br.edu.unifal.readingtracker.exception.NotFoundException;
import br.edu.unifal.readingtracker.model.*;
import br.edu.unifal.readingtracker.repository.AuthorRepository;
import br.edu.unifal.readingtracker.repository.BookRepository;
import br.edu.unifal.readingtracker.repository.ReadingRepository;
import br.edu.unifal.readingtracker.repository.ThemeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.*;
import java.util.function.Function;

/** FR-02 and FR-03: books, the optional first reading, and cascade delete. */
@Service
@Transactional
public class BookService {
    private final BookRepository books;
    private final AuthorRepository authors;
    private final ThemeRepository themes;
    private final ReadingRepository readings;
    private final ReadingService readingService;

    public BookService(BookRepository books, AuthorRepository authors, ThemeRepository themes,
                       ReadingRepository readings, ReadingService readingService) {
        this.books = books;
        this.authors = authors;
        this.themes = themes;
        this.readings = readings;
        this.readingService = readingService;
    }

    @Transactional(readOnly = true)
    public List<BookDto> list() {
        return books.findAll(Sort.by("id")).stream().map(DtoMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public BookDto get(Long id) {
        return DtoMapper.toDto(find(id));
    }

    /** Creates the book and, if present, its first reading in the same transaction (one Save, FR-03). */
    public BookDto create(BookRequest in) {
        FieldErrors errors = new FieldErrors();
        Book book = apply(new Book(), in, errors);
        if (in.firstReading() != null) {
            readingService.validate(in.firstReading(), in.publicationYear(), "reading.", errors);
        }
        errors.throwIfAny();
        Book saved = books.save(book);
        if (in.firstReading() != null) {
            readings.save(readingService.copy(in.firstReading(), new Reading(), saved));
        }
        return DtoMapper.toDto(saved);
    }

    public BookDto update(Long id, BookRequest in) {
        Book book = find(id);
        FieldErrors errors = new FieldErrors();
        // The new publication year must not come after a year in which the book was already read.
        if (in.publicationYear() != null && in.publicationYear() != 0
                && readings.existsByBook_IdAndYearReadLessThan(id, in.publicationYear())) {
            errors.add("publicationYear", Messages.PUB_YEAR_AFTER_READING);
        }
        apply(book, in, errors);
        errors.throwIfAny();
        return DtoMapper.toDto(book);
    }

    /** Deleting a book also deletes its readings (the frontend confirms first, saying how many). */
    public void delete(Long id) {
        Book book = find(id);
        readings.deleteByBook_Id(id);
        books.delete(book);
    }

    private Book find(Long id) {
        return books.findById(id).orElseThrow(() -> new NotFoundException(Messages.BOOK_NOT_FOUND));
    }

    /** Validates the book fields (Section 4) and, if they are valid, copies them into the entity. */
    private Book apply(Book book, BookRequest in, FieldErrors errors) {
        String title = FieldErrors.clean(in.title());
        if (title == null) errors.add("title", Messages.TITLE_REQUIRED);
        errors.maxLength("title", title, Vocabulary.TEXT_MAX);

        Integer year = in.publicationYear();
        if (year != null) {
            if (year == 0) errors.add("publicationYear", Messages.PUB_YEAR_ZERO);
            else if (year > Year.now().getValue()) errors.add("publicationYear", Messages.PUB_YEAR_FUTURE);
        }
        String form = FieldErrors.clean(in.form()), mode = FieldErrors.clean(in.mode()), content = FieldErrors.clean(in.content());
        if (form != null && !Vocabulary.FORMS.contains(form)) errors.add("form", Messages.FORM_FROM_LIST);
        if (mode != null && !Vocabulary.MODES.contains(mode)) errors.add("mode", Messages.MODE_FROM_LIST);
        if (content != null && !Vocabulary.CONTENTS.contains(content)) errors.add("content", Messages.CONTENT_FROM_LIST);

        // Authors and themes are selected from existing records, never retyped.
        List<Author> bookAuthors = resolve(in.authorIds(), authors, Author::getId, "authorIds",
                Messages.UNKNOWN_AUTHOR, Messages.DUPLICATE_AUTHOR, errors);
        List<Theme> bookThemes = resolve(in.themeIds(), themes, Theme::getId, "themeIds",
                Messages.UNKNOWN_THEME, Messages.DUPLICATE_THEME, errors);

        book.setTitle(title);
        book.setPublicationYear(year);
        book.setForm(form);
        book.setMode(mode);
        book.setContent(content);
        book.setAuthors(bookAuthors);
        book.setThemes(bookThemes);
        return book;   // only saved by the caller when there are no errors
    }

    /** Loads the records with the given IDs, in order; reports unknown or repeated IDs. */
    private static <T> List<T> resolve(List<Long> ids, JpaRepository<T, Long> repo,
                                       Function<T, Long> idOf, String field,
                                       String unknownMsg, String duplicateMsg, FieldErrors errors) {
        if (ids == null || ids.isEmpty()) return new ArrayList<>();
        if (ids.contains(null)) { errors.add(field, unknownMsg); return new ArrayList<>(); }
        if (new HashSet<>(ids).size() != ids.size()) { errors.add(field, duplicateMsg); return new ArrayList<>(); }
        Map<Long, T> found = new HashMap<>();
        for (T t : repo.findAllById(ids)) found.put(idOf.apply(t), t);
        if (found.size() != ids.size()) { errors.add(field, unknownMsg); return new ArrayList<>(); }
        return new ArrayList<>(ids.stream().map(found::get).toList());
    }
}
