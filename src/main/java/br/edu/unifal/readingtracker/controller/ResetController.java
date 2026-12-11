package br.edu.unifal.readingtracker.controller;

import br.edu.unifal.readingtracker.service.SeedService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-07: Reset data. After a reset the records come back with new, higher IDs. */
@RestController
@RequestMapping("/api/reset")
public class ResetController {
    private final SeedService service;

    public ResetController(SeedService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Void> reset() {
        service.reset();
        return ResponseEntity.noContent().build();
    }
}
