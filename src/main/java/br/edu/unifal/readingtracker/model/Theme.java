package br.edu.unifal.readingtracker.model;

import jakarta.persistence.*;

@Entity
public class Theme {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Unique ignoring upper/lower case (checked in ThemeService). */
    @Column(nullable = false)
    private String name;

    protected Theme() { }

    public Theme(String name) { this.name = name; }

    public Long getId() { return id; }
    public String getName() { return name; }
}
