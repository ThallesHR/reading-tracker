package br.edu.unifal.readingtracker.controller;

import br.edu.unifal.readingtracker.dto.AuthorDto;
import br.edu.unifal.readingtracker.service.AuthorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/** HTTP only: every rule is in AuthorService. */
@RestController
@RequestMapping("/api/authors")
public class AuthorController {
    private final AuthorService service;

    public AuthorController(AuthorService service) {
        this.service = service;
    }

    @GetMapping
    public List<AuthorDto> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public AuthorDto get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<AuthorDto> create(@RequestBody AuthorDto body) {
        AuthorDto saved = service.create(body);
        return ResponseEntity.created(URI.create("/api/authors/" + saved.id())).body(saved);
    }

    @PutMapping("/{id}")
    public AuthorDto update(@PathVariable Long id, @RequestBody AuthorDto body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
