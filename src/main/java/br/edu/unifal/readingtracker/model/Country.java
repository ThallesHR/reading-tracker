package br.edu.unifal.readingtracker.model;

import jakarta.persistence.*;

/** Fixed list loaded from the seed; it cannot be changed through the API. */
@Entity
public class Country {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    protected Country() { }

    public Country(String name) { this.name = name; }

    public Long getId() { return id; }
    public String getName() { return name; }
}
