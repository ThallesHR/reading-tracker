package br.edu.unifal.readingtracker.service;

/**
 * All text the API sends to the user, in one place (so it could be translated later).
 * The validation messages are the same ones the frontend uses (static/js/strings.js).
 */
public final class Messages {
    private Messages() { }

    public static final String VALIDATION_FAILED = "Validation failed";
    public static final String MALFORMED_JSON = "The request body is not valid JSON";

    public static final String AUTHOR_NOT_FOUND = "Author not found";
    public static final String BOOK_NOT_FOUND = "Book not found";
    public static final String READING_NOT_FOUND = "Reading not found";

    // Author
    public static final String NAME_REQUIRED = "Name is required";
    public static final String COUNTRY_FROM_LIST = "Choose a country from the list";
    public static final String BIRTH_INVALID = "Birth date is not a valid date";
    public static final String BIRTH_FUTURE = "Birth date cannot be in the future";
    public static final String DEATH_INVALID = "Death date is not a valid date";
    public static final String DEATH_AFTER_BIRTH = "Death date must be after the birth date";

    // Book
    public static final String TITLE_REQUIRED = "Title is required";
    public static final String PUB_YEAR_INTEGER = "Publication year must be a whole number";
    public static final String PUB_YEAR_ZERO = "Year 0 does not exist; use 1 for AD 1 or -1 for 1 BC";
    public static final String PUB_YEAR_FUTURE = "Publication year cannot be in the future";
    public static final String PUB_YEAR_AFTER_READING = "A reading of this book has a year read earlier than this publication year";
    public static final String FORM_FROM_LIST = "Choose a form from the list";
    public static final String MODE_FROM_LIST = "Choose a mode from the list";
    public static final String CONTENT_FROM_LIST = "Choose a content type from the list";
    public static final String UNKNOWN_AUTHOR = "Unknown author selected";
    public static final String DUPLICATE_AUTHOR = "The same author was selected twice";
    public static final String UNKNOWN_THEME = "Unknown theme selected";
    public static final String DUPLICATE_THEME = "The same theme was selected twice";

    // Reading
    public static final String BOOK_REQUIRED = "Book is required";
    public static final String STATUS_FROM_LIST = "Choose a status from the list";
    public static final String YEAR_READ_REQUIRED = "Year read is required when status is Read";
    public static final String YEAR_READ_NOT_ALLOWED = "Year read is only allowed when status is Read or Abandoned";
    public static final String YEAR_READ_INTEGER = "Year read must be a whole number";
    public static final String YEAR_READ_FUTURE = "Year read cannot be in the future";
    public static final String YEAR_READ_BEFORE_PUB = "Year read cannot be earlier than the book's publication year";
    public static final String GRADE_NOT_ALLOWED = "Grade is only allowed when status is Read or Abandoned";
    public static final String GRADE_RANGE = "Grade must be between 0.0 and 10.0 in steps of 0.5";
    public static final String PRIORITY_NOT_ALLOWED = "Priority is only allowed when status is Want to read";
    public static final String PRIORITY_FROM_LIST = "Choose a priority from the list";

    // Theme
    public static final String THEME_REQUIRED = "Theme name is required";

    public static String nameTaken(String name) {
        return "An author named \"" + name + "\" already exists";
    }

    public static String themeTaken(String name) {
        return "Theme \"" + name + "\" already exists";
    }

    public static String authorLinked(int count, String titles) {
        return "Author is linked to " + count + " book" + (count == 1 ? "" : "s") + ": " + titles;
    }

    public static String tooLong(int max) {
        return "Must have at most " + max + " characters";
    }

    public static String invalidPathValue(String name) {
        return "Invalid value for " + name;
    }

    /** Message for a JSON value of the wrong type, by field name. */
    public static String invalidValue(String field) {
        String name = field.substring(field.lastIndexOf('.') + 1);
        return switch (name) {
            case "birthDate" -> BIRTH_INVALID;
            case "deathDate" -> DEATH_INVALID;
            case "publicationYear" -> PUB_YEAR_INTEGER;
            case "yearRead" -> YEAR_READ_INTEGER;
            case "grade" -> GRADE_RANGE;
            default -> "Invalid value";
        };
    }
}
