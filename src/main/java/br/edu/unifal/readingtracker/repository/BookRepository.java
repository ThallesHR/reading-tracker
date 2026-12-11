package br.edu.unifal.readingtracker.repository;

import br.edu.unifal.readingtracker.model.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {
    /** Books that have the given author (used to block deleting a linked author). */
    List<Book> findByAuthors_IdOrderByTitleAsc(Long authorId);
}
