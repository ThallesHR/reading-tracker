package br.edu.unifal.readingtracker.repository;

import br.edu.unifal.readingtracker.model.Author;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthorRepository extends JpaRepository<Author, Long> {
    Optional<Author> findFirstByNameIgnoreCase(String name);
}
