package br.edu.unifal.readingtracker.controller;

import br.edu.unifal.readingtracker.dto.ReadingDto;
import br.edu.unifal.readingtracker.service.ReadingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/readings")
public class ReadingController {
    private final ReadingService service;

    public ReadingController(ReadingService service) {
        this.service = service;
    }

    @GetMapping
    public List<ReadingDto> list() {
        return service.list();
    }

    @GetMapping("/{id}")
    public ReadingDto get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public ReadingDto update(@PathVariable Long id, @RequestBody ReadingDto body) {
        return service.update(id, body);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
