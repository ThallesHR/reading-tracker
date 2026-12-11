package br.edu.unifal.readingtracker.service;

import br.edu.unifal.readingtracker.dto.DtoMapper;
import br.edu.unifal.readingtracker.dto.ThemeDto;
import br.edu.unifal.readingtracker.exception.ConflictException;
import br.edu.unifal.readingtracker.model.Theme;
import br.edu.unifal.readingtracker.model.Vocabulary;
import br.edu.unifal.readingtracker.repository.ThemeRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ThemeService {
    private final ThemeRepository themes;

    public ThemeService(ThemeRepository themes) {
        this.themes = themes;
    }

    @Transactional(readOnly = true)
    public List<ThemeDto> list() {
        return themes.findAll(Sort.by("id")).stream().map(DtoMapper::toDto).toList();
    }

    /** Theme names are unique ignoring upper/lower case: a duplicate gives 409. */
    public ThemeDto create(ThemeDto in) {
        String name = FieldErrors.clean(in.name());
        FieldErrors errors = new FieldErrors();
        if (name == null) errors.add("name", Messages.THEME_REQUIRED);
        errors.maxLength("name", name, Vocabulary.TEXT_MAX);
        errors.throwIfAny();
        themes.findFirstByNameIgnoreCase(name).ifPresent(t -> {
            throw new ConflictException(Messages.themeTaken(t.getName()));
        });
        return DtoMapper.toDto(themes.save(new Theme(name)));
    }
}
