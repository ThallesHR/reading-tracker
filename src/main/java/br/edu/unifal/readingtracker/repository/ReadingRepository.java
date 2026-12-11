package br.edu.unifal.readingtracker.repository;

import br.edu.unifal.readingtracker.model.Reading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReadingRepository extends JpaRepository<Reading, Long> {
    List<Reading> findByBook_IdOrderByIdAsc(Long bookId);

    long countByBook_Id(Long bookId);

    /** True if some reading of the book was read before the given year. */
    boolean existsByBook_IdAndYearReadLessThan(Long bookId, Integer year);

    void deleteByBook_Id(Long bookId);
}
