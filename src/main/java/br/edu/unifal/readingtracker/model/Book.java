package br.edu.unifal.readingtracker.model;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    /** Many-to-many: a book has zero or more authors; an author can write many books. Order is kept. */
    @ManyToMany
    @JoinTable(name = "book_author",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    @OrderColumn(name = "author_order")
    private List<Author> authors = new ArrayList<>();

    /** Negative values mean BC; null when unknown. */
    private Integer publicationYear;

    private String form;
    private String mode;
    private String content;

    @ManyToMany
    @JoinTable(name = "book_theme",
            joinColumns = @JoinColumn(name = "book_id"),
            inverseJoinColumns = @JoinColumn(name = "theme_id"))
    @OrderColumn(name = "theme_order")
    private List<Theme> themes = new ArrayList<>();

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public List<Author> getAuthors() { return authors; }
    public void setAuthors(List<Author> authors) { this.authors = authors; }
    public Integer getPublicationYear() { return publicationYear; }
    public void setPublicationYear(Integer publicationYear) { this.publicationYear = publicationYear; }
    public String getForm() { return form; }
    public void setForm(String form) { this.form = form; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public List<Theme> getThemes() { return themes; }
    public void setThemes(List<Theme> themes) { this.themes = themes; }
}
