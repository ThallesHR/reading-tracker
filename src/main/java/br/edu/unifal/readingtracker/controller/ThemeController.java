package br.edu.unifal.readingtracker.controller;

import br.edu.unifal.readingtracker.dto.ThemeDto;
import br.edu.unifal.readingtracker.service.ThemeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/themes")
public class ThemeController {
    private final ThemeService service;

    public ThemeController(ThemeService service) {
        this.service = service;
    }

    @GetMapping
    public List<ThemeDto> list() {
        return service.list();
    }

    @PostMapping
    public ResponseEntity<ThemeDto> create(@RequestBody ThemeDto body) {
        ThemeDto saved = service.create(body);
        return ResponseEntity.created(URI.create("/api/themes/" + saved.id())).body(saved);
    }
}
