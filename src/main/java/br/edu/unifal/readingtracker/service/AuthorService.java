package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.AuthorDto;
import br.edu.unifal.readingtracker.dto.DtoMapper;
import br.edu.unifal.readingtracker.exception.ConflictException;
import br.edu.unifal.readingtracker.exception.NotFoundException;
import br.edu.unifal.readingtracker.model.Author;
import br.edu.unifal.readingtracker.model.Book;
import br.edu.unifal.readingtracker.model.Country;
import br.edu.unifal.readingtracker.model.Vocabulary;
import br.edu.unifal.readingtracker.repository.AuthorRepository;
import br.edu.unifal.readingtracker.repository.BookRepository;
import br.edu.unifal.readingtracker.repository.CountryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** FR-01: authors. */
@Service
@Transactional
public class AuthorService {
    private final AuthorRepository authors;
    private final CountryRepository countries;
    private final BookRepository books;

    public AuthorService(AuthorRepository authors, CountryRepository countries, BookRepository books) {
        this.authors = authors;
        this.countries = countries;
        this.books = books;
    }

    @Transactional(readOnly = true)
    public List<AuthorDto> list() {
        return authors.findAll(Sort.by("id")).stream().map(DtoMapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AuthorDto get(Long id) {
        return DtoMapper.toDto(find(id));
    }

    public AuthorDto create(AuthorDto in) {
        return DtoMapper.toDto(authors.save(apply(new Author(), in)));
    }

    public AuthorDto update(Long id, AuthorDto in) {
        return DtoMapper.toDto(apply(find(id), in));
    }

    /** An author linked to a book cannot be deleted: 409 with the titles of those books. */
    public void delete(Long id) {
        Author author = find(id);
        List<Book> linked = books.findByAuthors_IdOrderByTitleAsc(id);
        if (!linked.isEmpty()) {
            String titles = linked.stream().map(Book::getTitle).collect(Collectors.joining(", "));
            throw new ConflictException(Messages.authorLinked(linked.size(), titles));
        }
        authors.delete(author);
    }

    private Author find(Long id) {
        return authors.findById(id).orElseThrow(() -> new NotFoundException(Messages.AUTHOR_NOT_FOUND));
    }

    /** Validates the request (Section 4) and copies it into the entity. */
    private Author apply(Author author, AuthorDto in) {
        String name = FieldErrors.clean(in.name());
        FieldErrors errors = new FieldErrors();
        if (name == null) errors.add("name", Messages.NAME_REQUIRED);
        errors.maxLength("name", name, Vocabulary.TEXT_MAX);

        Country country = null;
        if (in.countryId() != null) {
            country = countries.findById(in.countryId()).orElse(null);
            if (country == null) errors.add("countryId", Messages.COUNTRY_FROM_LIST);
        }
        LocalDate birth = in.birthDate(), death = in.deathDate();
        if (birth != null && birth.isAfter(LocalDate.now())) errors.add("birthDate", Messages.BIRTH_FUTURE);
        if (death != null && birth != null && !death.isAfter(birth)) errors.add("deathDate", Messages.DEATH_AFTER_BIRTH);
        errors.throwIfAny();

        // Unique name, ignoring upper/lower case (409)
        authors.findFirstByNameIgnoreCase(name)
                .filter(other -> !Objects.equals(other.getId(), author.getId()))
                .ifPresent(other -> { throw new ConflictException(Messages.nameTaken(other.getName())); });

        author.setName(name);
        author.setCountry(country);
        author.setBirthDate(birth);
        author.setDeathDate(death);
        return author;
    }
}
