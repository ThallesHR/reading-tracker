package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.DtoMapper;
import br.edu.unifal.readingtracker.dto.ReadingDto;
import br.edu.unifal.readingtracker.exception.NotFoundException;
import br.edu.unifal.readingtracker.model.Book;
import br.edu.unifal.readingtracker.model.Reading;
import br.edu.unifal.readingtracker.model.Vocabulary;
import br.edu.unifal.readingtracker.repository.BookRepository;
import br.edu.unifal.readingtracker.repository.ReadingRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;

/** FR-03 and FR-04: readings and their status rules. */
@Service
@Transactional
public class ReadingService {
    private final ReadingRepository readings;
    private final BookRepository books;

    public ReadingService(ReadingRepository readings, BookRepository books) {
        this.readings = readings;
        this.books = books;
    }

    /** All readings, for the reading log (FR-05 sorting is done in the frontend). */
    @Transactional(readOnly = true)
    public List<ReadingDto> list() {
        return readings.findAll(Sort.by("id")).stream().map(DtoMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ReadingDto get(Long id) {
        return DtoMapper.toDto(find(id));
    }

    @Transactional(readOnly = true)
    public List<ReadingDto> listByBook(Long bookId) {
        findBook(bookId);   // 404 if the book does not exist
        return readings.findByBook_IdOrderByIdAsc(bookId).stream().map(DtoMapper::toDto).toList();
    }

    /** POST /api/books/{bookId}/readings */
    public ReadingDto create(Long bookId, ReadingDto in) {
        Book book = findBook(bookId);
        FieldErrors errors = new FieldErrors();
        validate(in, book.getPublicationYear(), "", errors);
        errors.throwIfAny();
        return DtoMapper.toDto(readings.save(copy(in, new Reading(), book)));
    }

    /**
     * PUT /api/readings/{id}. A status change is just an update: the new values must fit the
     * new status (the frontend asks the user before clearing a year read or a grade, FR-04).
     * The book can be changed by sending another bookId; null keeps the current one.
     */
    public ReadingDto update(Long id, ReadingDto in) {
        Reading reading = find(id);
        Book book = reading.getBook();
        FieldErrors errors = new FieldErrors();
        if (in.bookId() != null && !in.bookId().equals(book.getId())) {
            book = books.findById(in.bookId()).orElse(null);
            if (book == null) errors.add("bookId", Messages.BOOK_REQUIRED);
        }
        validate(in, book == null ? null : book.getPublicationYear(), "", errors);
        errors.throwIfAny();
        return DtoMapper.toDto(copy(in, reading, book));
    }

    public void delete(Long id) {
        readings.delete(find(id));
    }

    /**
     * Section 4 rules for a reading. prefix is "" for a reading request and "reading." for the
     * first reading sent inside a book request, so the frontend can show each message next to its field.
     */
    public void validate(ReadingDto r, Integer publicationYear, String prefix, FieldErrors errors) {
        String status = r.status();
        if (status == null || !Vocabulary.STATUSES.contains(status)) errors.add(prefix + "status", Messages.STATUS_FROM_LIST);

        Integer year = r.yearRead();
        if (year != null) {
            if (!Vocabulary.allowsYearAndGrade(status)) errors.add(prefix + "yearRead", Messages.YEAR_READ_NOT_ALLOWED);
            else if (year > Year.now().getValue()) errors.add(prefix + "yearRead", Messages.YEAR_READ_FUTURE);
            else if (publicationYear != null && year < publicationYear) errors.add(prefix + "yearRead", Messages.YEAR_READ_BEFORE_PUB);
        } else if (Vocabulary.READ.equals(status)) {
            errors.add(prefix + "yearRead", Messages.YEAR_READ_REQUIRED);
        }

        Double grade = r.grade();
        if (grade != null) {
            if (!Vocabulary.allowsYearAndGrade(status)) errors.add(prefix + "grade", Messages.GRADE_NOT_ALLOWED);
            else if (grade.isNaN() || grade < 0 || grade > 10 || (grade * 2) % 1 != 0) errors.add(prefix + "grade", Messages.GRADE_RANGE);
        }

        String priority = FieldErrors.clean(r.priority());
        if (priority != null) {
            if (!Vocabulary.allowsPriority(status)) errors.add(prefix + "priority", Messages.PRIORITY_NOT_ALLOWED);
            else if (!Vocabulary.PRIORITIES.contains(priority)) errors.add(prefix + "priority", Messages.PRIORITY_FROM_LIST);
        }
        errors.maxLength(prefix + "recommendedBy", FieldErrors.clean(r.recommendedBy()), Vocabulary.TEXT_MAX);
        errors.maxLength(prefix + "notes", FieldErrors.clean(r.notes()), Vocabulary.NOTES_MAX);
    }

    /** Copies an already validated request into the entity. */
    public Reading copy(ReadingDto in, Reading reading, Book book) {
        reading.setBook(book);
        reading.setStatus(in.status());
        reading.setYearRead(in.yearRead());
        reading.setGrade(in.grade());
        reading.setPriority(FieldErrors.clean(in.priority()));
        reading.setRecommendedBy(FieldErrors.clean(in.recommendedBy()));   // kept on every status change
        reading.setNotes(FieldErrors.clean(in.notes()));
        return reading;
    }

    private Reading find(Long id) {
        return readings.findById(id).orElseThrow(() -> new NotFoundException(Messages.READING_NOT_FOUND));
    }

    private Book findBook(Long id) {
        return books.findById(id).orElseThrow(() -> new NotFoundException(Messages.BOOK_NOT_FOUND));
    }
}
