# Reading Tracker – Delivery 2 (Full stack)

Web application that replaces the reader's Word document (*How_Books_Read_Currently_Tracked.pdf*) with structured data: authors, books and readings, with consistent input, validation and views computed automatically.

- **Backend:** Java 21, Spring Boot 4 (Spring Web MVC, Spring Data JPA, Validation), Maven (wrapper included).
- **Persistence:** H2 database stored in a file (`./data/readingtracker.mv.db`), so data survives restarts.
- **Frontend:** the Delivery 1 interface (vanilla HTML, CSS and JavaScript, ES modules), served by Spring Boot from `src/main/resources/static`. Only `js/store.js` was rewritten: it now calls the REST API with `fetch` instead of using `localStorage`.

## Team

| Name | Student ID |
|---|---|
| João Victor Martins Hollanda de Oliveira | 2026.1.08.027 |
| Thalles Henrique Gonzaga Rosa Pereira | 2024.2.08.002 |
| João Pedro Pereira de Freitas | 2024.1.08.029 |

## Video

https://youtu.be/8rvppQ0GS4c

## How to run

Requirement: **Java 21 or newer** (JDK) installed and on the `PATH` (`java -version`). Nothing else: Maven is downloaded by the wrapper on the first run.

1. Clone the repository and open the project folder:
   ```
   git clone <repository URL>
   cd <project folder>
   ```
2. Start the application with one command:
   - Windows: `mvnw.cmd spring-boot:run`
   - Linux / macOS: `./mvnw spring-boot:run`
3. Open <http://localhost:8080>.

On the **first run** the database is empty, so `src/main/resources/seed.json` is loaded into it. On later runs the data in `./data/` is kept and the seed is **not** loaded again. *Reset data* (top bar) asks for confirmation, then calls `POST /api/reset`, which deletes all data and loads the seed again.

- **IDs after a reset:** the database never reuses IDs, so after a reset the same records come back with new, higher IDs. This is expected. The frontend never hard-codes IDs.
- **Start over with IDs from 1:** stop the application, delete the `data/` folder, and start it again.
- **H2 console (optional):** <http://localhost:8080/h2-console>, JDBC URL `jdbc:h2:file:./data/readingtracker`, user `sa`, empty password.

Java version used during development: **Java 21** (Microsoft Build of OpenJDK 21.0.13).

## Requirements checklist

| ID | Requirement | Status | Where to see it |
|---|---|---|---|
| FR-01 | Manage authors | Implemented | *Authors* page. `GET/POST /api/authors`, `GET/PUT/DELETE /api/authors/{id}`. Deleting an author linked to books returns **409** with a message naming those books, shown at the top of the page. Duplicate names (ignoring case) return **409**, shown next to the name field. |
| FR-02 | Manage books | Implemented | *Books* page and book detail page. Authors and themes are chosen from existing records (`authorIds`, `themeIds`); a new theme can be created inside the book form (`POST /api/themes`). |
| FR-03 | Manage readings | Implemented | Add readings from the log, the books list or the book page (`POST /api/books/{id}/readings`); edit (`PUT /api/readings/{id}`) and delete. The new-book form has an optional *first reading* section: one Save sends `POST /api/books` with `firstReading`, and the server creates the book and the reading in **one transaction**. Deleting a book asks for confirmation stating how many readings will be deleted; the server deletes the readings with the book. |
| FR-04 | Status workflow | Implemented | The form enables only the fields the status allows; leaving *Want to read* clears the priority and keeps recommendation and notes; moving to a status that does not allow a year read or a grade asks for confirmation before clearing them. The server rejects values the status does not allow. |
| FR-05 | Reading log | Implemented | *Reading log* page (`GET /api/readings`): sortable by title, authors, status, year read and grade. Missing values shown as `-`, always sorted last. Default: year read (most recent first), then ID ascending. |
| FR-06 | Validation | Implemented | Every Section 4 rule is checked in the form **and again on the server** (services). A rejected request returns **400** with `{ status, message, errors: [{ field, message }] }`, and the frontend shows each message next to its field. |
| FR-07 | Seed data and reset | Implemented | `CommandLineRunner` loads `seed.json` only when the database is empty; data survives a restart; `POST /api/reset` restores the seed. |
| FR-18 | DTOs and global error handling | Implemented (optional) | The API never exposes JPA entities: requests and responses use records in `dto/`, converted by `DtoMapper`. All errors are handled in `GlobalExceptionHandler` (`@RestControllerAdvice`), which returns the Section 7 error format for 400, 404 and 409. |
| FR-08 to FR-17 | Other optional exercises | Not attempted | |

## Architecture

```
src/main/java/br/edu/unifal/readingtracker/
  ReadingTrackerApplication.java   Spring Boot entry point
  controller/   HTTP only (paths, status codes); no business rules
                AuthorController, BookController (books + a book's readings), ReadingController,
                ThemeController, CountryController, ResetController
  service/      the rules of Section 4 and the FRs
                AuthorService, BookService, ReadingService, ThemeService, CountryService,
                SeedService (loads seed.json, reset), FieldErrors (collects 400 errors),
                Messages (all text sent by the API)
  repository/   one Spring Data JpaRepository per entity
  model/        JPA entities: Country, Theme, Author, Book, Reading; Vocabulary (controlled lists)
  dto/          request/response records with the seed.json shapes; DtoMapper; ErrorResponse
  exception/    ApiException (+ ValidationException 400, NotFoundException 404, ConflictException 409)
                and GlobalExceptionHandler (@RestControllerAdvice)
  config/       SeedRunner (CommandLineRunner: loads the seed on the first run)
src/main/resources/
  application.properties   H2 file database, JPA, H2 console
  seed.json                instructor-provided seed data
  static/                  the Delivery 1 frontend (index.html, css/, js/)
    js/store.js            the ONLY module that talks to the API (fetch, relative URLs)
    js/main.js, render.js, validation.js, strings.js   unchanged from Delivery 1 (only two new texts in strings.js)
```

**Data model.** `Book` ↔ `Author` and `Book` ↔ `Theme` are many-to-many (join tables `book_author`, `book_theme`, keeping the order). `Reading` → `Book` is many-to-one. `Author` → `Country` is many-to-one. IDs are generated by the database (`IDENTITY`). Controlled values (forms, modes, content, statuses, priorities) are stored as text with one spelling, listed in `Vocabulary`.

**Seed loading.** `SeedService` reads `seed.json` with Jackson 3's `ObjectMapper` (`tools.jackson.databind`) and inserts countries, themes, authors, books and readings, in this order. Seed IDs are not copied: a `Map` from each seed ID to the saved entity converts `countryId`, `authorIds`, `themeIds` and `bookId` into the saved objects. The same method is reused by `POST /api/reset`.

## REST API

All bodies are JSON, with the same shapes as `seed.json` (books refer to authors and themes by `authorIds` and `themeIds`). Dates use `YYYY-MM-DD`.

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/api/authors` | List authors | 200 |
| POST | `/api/authors` | Create an author | 201 (409 if the name exists) |
| GET | `/api/authors/{id}` | Read one author | 200 / 404 |
| PUT | `/api/authors/{id}` | Update an author | 200 / 400 / 404 / 409 |
| DELETE | `/api/authors/{id}` | Delete an author | 204 / 404 / 409 if linked to books |
| GET | `/api/books` | List books | 200 |
| POST | `/api/books` | Create a book (optionally with its first reading, field `firstReading`) | 201 / 400 |
| GET | `/api/books/{id}` | Read one book | 200 / 404 |
| PUT | `/api/books/{id}` | Update a book | 200 / 400 / 404 |
| DELETE | `/api/books/{id}` | Delete a book and its readings | 204 / 404 |
| GET | `/api/books/{id}/readings` | List a book's readings | 200 / 404 |
| POST | `/api/books/{id}/readings` | Add a reading to a book | 201 / 400 / 404 |
| GET | `/api/readings` | List all readings (reading log) | 200 |
| GET | `/api/readings/{id}` | Read one reading (extra) | 200 / 404 |
| PUT | `/api/readings/{id}` | Update a reading (including status changes) | 200 / 400 / 404 |
| DELETE | `/api/readings/{id}` | Delete a reading | 204 / 404 |
| GET | `/api/themes` | List themes | 200 |
| POST | `/api/themes` | Create a theme | 201 / 400 / 409 if the name exists |
| GET | `/api/countries` | List countries (fixed list) | 200 |
| POST | `/api/reset` | Delete all data and load the seed again | 204 |

### Error format (400, 404, 409)

```json
{
  "status": 400,
  "message": "Validation failed",
  "errors": [
    { "field": "yearRead", "message": "Year read is required when status is Read" },
    { "field": "grade", "message": "Grade must be between 0.0 and 10.0 in steps of 0.5" }
  ]
}
```

404 and 409 use the same format with an empty `errors` list, for example `DELETE /api/authors/{id}` for a linked author:

```json
{ "status": 409, "message": "Author is linked to 2 books: Crime and Punishment, The Idiot", "errors": [] }
```

### Example – authors

`POST /api/authors`

```json
{ "name": "Anton Chekhov", "countryId": 2, "birthDate": "1860-01-29", "deathDate": "1904-07-15" }
```

Response `201 Created` (header `Location: /api/authors/5`):

```json
{ "id": 5, "name": "Anton Chekhov", "countryId": 2, "birthDate": "1860-01-29", "deathDate": "1904-07-15" }
```

### Example – books

`POST /api/books` (book plus its first reading, i.e. a wishlist entry, with a single Save)

```json
{
  "title": "The Brothers Karamazov", "authorIds": [1], "publicationYear": 1880,
  "form": "Novel", "mode": "Prose", "content": "Fiction", "themeIds": [1],
  "firstReading": { "status": "Want to read", "priority": "High", "recommendedBy": "Ana", "notes": null }
}
```

Response `201 Created` (header `Location: /api/books/6`):

```json
{ "id": 6, "title": "The Brothers Karamazov", "authorIds": [1], "publicationYear": 1880,
  "form": "Novel", "mode": "Prose", "content": "Fiction", "themeIds": [1] }
```

`firstReading` is optional. Errors in it come with the prefix `reading.` (e.g. `reading.yearRead`).

### Example – readings

`POST /api/books/1/readings`

```json
{ "status": "Read", "yearRead": 2025, "grade": 8.5, "recommendedBy": null, "priority": null, "notes": "Second reading" }
```

Response `201 Created` (header `Location: /api/readings/7`):

```json
{ "id": 7, "bookId": 1, "status": "Read", "yearRead": 2025, "grade": 8.5, "recommendedBy": null, "priority": null, "notes": "Second reading" }
```

Invalid request, `POST /api/books/1/readings` with `{ "status": "Read", "grade": 8.3 }` → `400`:

```json
{ "status": 400, "message": "Validation failed", "errors": [
  { "field": "yearRead", "message": "Year read is required when status is Read" },
  { "field": "grade", "message": "Grade must be between 0.0 and 10.0 in steps of 0.5" } ] }
```

## Libraries

Only the ones allowed in Section 3: Spring Web MVC, Spring Data JPA, Validation, H2 (with the `spring-boot-h2console` module) and Spring Boot's test starters. No other library; no instructor approval needed.

## AI usage

| Tool | Used for | Parts affected |
|---|---|---|
| Claude (Anthropic) | Generated the first version of the whole frontend (Delivery 1) | `src/main/resources/static/**` |
| Claude (Anthropic) | Reviewed the Delivery 1 code against the assignment statement and fixed the gaps | `static/js/*.js`, `static/css/style.css`, `static/index.html` |
| Claude Code (Anthropic) | Delivery 2: generated the Spring Boot backend (entities, repositories, services, controllers, error handling, seed loading), rewrote `store.js` to call the API, and wrote this README | `src/main/java/**`, `src/main/resources/application.properties`, `static/js/store.js`, `static/js/strings.js`, `README.md` |

*(Edit this table to reflect your real usage. Every team member must be able to explain any part of the code.)*
