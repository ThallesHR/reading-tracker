package br.edu.unifal.readingtracker.repository;

import br.edu.unifal.readingtracker.model.Country;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CountryRepository extends JpaRepository<Country, Long> {
}
