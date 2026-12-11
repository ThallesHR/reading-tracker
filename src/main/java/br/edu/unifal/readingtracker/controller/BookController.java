package br.edu.unifal.readingtracker.controller;

import br.edu.unifal.readingtracker.dto.BookDto;
import br.edu.unifal.readingtracker.dto.BookRequest;
import br.edu.unifal.readingtracker.dto.ReadingDto;
import br.edu.unifal.readingtracker.service.BookService;
import br.edu.unifal.readingtracker.service.ReadingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** HTTP only: every rule is in BookService and ReadingService. */
@RestController
@RequestMapping("/api/books")
public class BookController {
    private final BookService books;
    private final ReadingService readings;

    public BookController(BookService books, ReadingService readings) {
        this.books = books;
        this.readings = readings;
    }

    @GetMapping
    public List<BookDto> list() {
        return books.list();
    }

    @GetMapping("/{id}")
    public BookDto get(@PathVariable Long id) {
        return books.get(id);
    }

    @PostMapping
    public ResponseEntity<BookDto> create(@RequestBody BookRequest body) {
        BookDto saved = books.create(body);
        return ResponseEntity.created(URI.create("/api/books/" + saved.id())).body(saved);
    }

    @PutMapping("/{id}")
    public BookDto update(@PathVariable Long id, @RequestBody BookRequest body) {
        return books.update(id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        books.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/readings")
    public List<ReadingDto> listReadings(@PathVariable Long id) {
        return readings.listByBook(id);
    }

    @PostMapping("/{id}/readings")
    public ResponseEntity<ReadingDto> addReading(@PathVariable Long id, @RequestBody ReadingDto body) {
        ReadingDto saved = readings.create(id, body);
        return ResponseEntity.created(URI.create("/api/readings/" + saved.id())).body(saved);
    }
}
