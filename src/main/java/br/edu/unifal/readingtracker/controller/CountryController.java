package br.edu.unifal.readingtracker.controller;

import br.edu.unifal.readingtracker.dto.CountryDto;
import br.edu.unifal.readingtracker.service.CountryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/countries")
public class CountryController {
    private final CountryService service;

    public CountryController(CountryService service) {
        this.service = service;
    }

    @GetMapping
    public List<CountryDto> list() {
        return service.list();
    }
}
