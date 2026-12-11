package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.CountryDto;
import br.edu.unifal.readingtracker.dto.DtoMapper;
import br.edu.unifal.readingtracker.repository.CountryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Countries are read-only: they come from the seed and cannot be created, edited or deleted. */
@Service
@Transactional(readOnly = true)
public class CountryService {
    private final CountryRepository countries;

    public CountryService(CountryRepository countries) {
        this.countries = countries;
    }

    public List<CountryDto> list() {
        return countries.findAll(Sort.by("id")).stream().map(DtoMapper::toDto).toList();
    }
}
