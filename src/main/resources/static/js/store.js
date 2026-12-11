// Data access: the ONLY module that reads or writes application data.
// Delivery 2: every function calls the Spring Boot REST API with fetch (relative URLs, same
// origin, so no CORS). The functions, their names and the data shapes (those of seed.json) are
// the same as in Delivery 1, so the rest of the frontend did not change.
// Errors come from the API as { status, message, errors: [{ field, message }] } and are
// thrown as ApiError, exactly as before.
import { S } from './strings.js';

export class ApiError extends Error {
  constructor(status, message, errors = []) {
    super(message);
    this.status = status;     // 400, 404 or 409 (0 when the server cannot be reached)
    this.errors = errors;     // [{ field, message }] (empty for 404/409)
  }
}

// Sends one request and returns the parsed JSON (null for 204 No Content).
async function request(method, url, body) {
  const options = { method, headers: { Accept: 'application/json' } };
  if (body !== undefined) {
    options.headers['Content-Type'] = 'application/json';
    options.body = JSON.stringify(body);
  }
  let res;
  try {
    res = await fetch(url, options);
  } catch {
    throw new ApiError(0, S.networkError);
  }
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new ApiError(res.status, data?.message || S.genericError, data?.errors || []);
  return data;
}

// The API generates the id; it is sent in the URL, never in the body.
const withoutId = ({ id, ...rest }) => rest;

// Checks that the API is up (the seed is loaded by the server on its first run).
export async function init() { await request('GET', '/api/countries'); }

// FR-07: POST /api/reset deletes all data and loads the seed again (records get new IDs).
export async function resetData() { await request('POST', '/api/reset'); }

// ---------- reads ----------
export async function getCountries() { return request('GET', '/api/countries'); }
export async function getThemes() { return request('GET', '/api/themes'); }
export async function getAuthors() { return request('GET', '/api/authors'); }
export async function getBooks() { return request('GET', '/api/books'); }
export async function getReadings() { return request('GET', '/api/readings'); }
export async function getBook(id) { return request('GET', `/api/books/${id}`); }
export async function getBookReadings(bookId) { return request('GET', `/api/books/${bookId}/readings`); }

// ---------- themes ----------
export async function saveTheme(theme) { return request('POST', '/api/themes', { name: theme.name }); }

// ---------- authors ----------
export async function saveAuthor(author) {
  return author.id == null
    ? request('POST', '/api/authors', withoutId(author))
    : request('PUT', `/api/authors/${author.id}`, withoutId(author));
}
export async function deleteAuthor(id) { await request('DELETE', `/api/authors/${id}`); }

// ---------- books ----------
// firstReading (optional) is created together with a NEW book in one request and one
// transaction (FR-03); the API reports its errors as "reading.<field>".
export async function saveBook(book, firstReading = null) {
  if (book.id == null) return request('POST', '/api/books', { ...withoutId(book), firstReading });
  return request('PUT', `/api/books/${book.id}`, withoutId(book));
}
export async function deleteBook(id) { await request('DELETE', `/api/books/${id}`); }   // also deletes its readings

// ---------- readings ----------
export async function saveReading(reading) {
  return reading.id == null
    ? request('POST', `/api/books/${reading.bookId}/readings`, withoutId(reading))
    : request('PUT', `/api/readings/${reading.id}`, withoutId(reading));
}
export async function deleteReading(id) { await request('DELETE', `/api/readings/${id}`); }
