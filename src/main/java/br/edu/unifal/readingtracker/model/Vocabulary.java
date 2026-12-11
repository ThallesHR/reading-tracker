package br.edu.unifal.readingtracker.model;

import java.util.List;

/**
 * Controlled values (Section 4). Each value has one spelling, which is the one stored and
 * returned by the API. The same lists exist in the frontend (static/js/validation.js).
 */
public final class Vocabulary {
    public static final List<String> FORMS = List.of("Novel", "Novella", "Short Story", "Short Story Collection",
            "Play", "Essay", "Treatise", "Diary", "Graphic Novel");
    public static final List<String> MODES = List.of("Prose", "Drama", "Poetry", "Sequential Art");
    public static final List<String> CONTENTS = List.of("Fiction", "Non-fiction");
    public static final List<String> STATUSES = List.of("Want to read", "Reading", "Paused", "Read", "Abandoned");
    public static final List<String> PRIORITIES = List.of("Low", "Medium", "High");

    public static final String WANT_TO_READ = "Want to read";
    public static final String READ = "Read";
    public static final String ABANDONED = "Abandoned";

    /** Maximum lengths of text columns. */
    public static final int TEXT_MAX = 255;
    public static final int NOTES_MAX = 4000;

    private Vocabulary() { }

    /** Year read and grade are allowed only for Read and Abandoned. */
    public static boolean allowsYearAndGrade(String status) {
        return READ.equals(status) || ABANDONED.equals(status);
    }

    /** Priority is allowed only for Want to read. */
    public static boolean allowsPriority(String status) {
        return WANT_TO_READ.equals(status);
    }
}
