package br.edu.unifal.readingtracker.model;

import jakarta.persistence.*;

/** One time the person read (or plans to read) a book. A book can have several readings. */
@Entity
public class Reading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false)
    private String status;

    private Integer yearRead;
    private Double grade;
    private String recommendedBy;
    private String priority;

    @Column(length = Vocabulary.NOTES_MAX)
    private String notes;

    public Long getId() { return id; }
    public Book getBook() { return book; }
    public void setBook(Book book) { this.book = book; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getYearRead() { return yearRead; }
    public void setYearRead(Integer yearRead) { this.yearRead = yearRead; }
    public Double getGrade() { return grade; }
    public void setGrade(Double grade) { this.grade = grade; }
    public String getRecommendedBy() { return recommendedBy; }
    public void setRecommendedBy(String recommendedBy) { this.recommendedBy = recommendedBy; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
