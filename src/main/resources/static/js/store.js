// Data access: the ONLY module that reads or writes application data.
// Every function is async and returns plain objects shaped like seed.json, so in
// Delivery 2 only this file is rewritten (fetch to /api/...); the rest stays the same.
// Errors use the same structure as the API's 400/404/409 responses.
import { S } from './strings.js';
import { validateAuthor, validateBook, validateReading, validateTheme } from './validation.js';

export class ApiError extends Error {
  constructor(status, message, errors = []) {
    super(message);
    this.status = status;     // 400, 404 or 409
    this.errors = errors;     // [{ field, message }] (empty for 404/409)
  }
}

const KEY = 'readingTracker.data';
const SEED_URL = 'data/seed.json';

const nextId = list => Math.max(0, ...list.map(x => x.id)) + 1;   // next integer after the highest ID
const clone = x => structuredClone(x);
const lc = s => String(s).trim().toLowerCase();
const trimOrNull = v => (v == null || String(v).trim() === '' ? null : String(v).trim());

function throwIfInvalid(errors) {
  if (errors.length) throw new ApiError(400, S.v.validationFailed, errors);
}

// If the browser blocks localStorage (e.g., private mode), data is kept in memory for this visit.
let memory = null;
function read() {
  try { return JSON.parse(localStorage.getItem(KEY)) ?? memory; } catch { return memory; }
}
function write(d) {
  memory = d;
  try { localStorage.setItem(KEY, JSON.stringify(d)); } catch { /* storage unavailable: keep the in-memory copy */ }
}

async function loadSeed() {
  const res = await fetch(SEED_URL, { cache: 'no-store' });
  if (!res.ok) throw new Error(`Could not load ${SEED_URL} (${res.status})`);
  return res.json();
}
async function db() {
  let d = read();
  if (!d) { d = await loadSeed(); write(d); }   // FR-07: seed only on first use
  return d;
}

export async function init() { await db(); }

// FR-07: delete all data and load the seed again (the seed is fetched first, so a
// failed fetch never leaves the app without data).
export async function resetData() {
  const seed = await loadSeed();
  try { localStorage.removeItem(KEY); } catch { /* ignore */ }
  write(seed);
}

// ---------- reads ----------
export async function getCountries() { return clone((await db()).countries); }
export async function getThemes() { return clone((await db()).themes); }
export async function getAuthors() { return clone((await db()).authors); }
export async function getBooks() { return clone((await db()).books); }
export async function getReadings() { return clone((await db()).readings); }

export async function getBook(id) {
  const b = (await db()).books.find(x => x.id === id);
  if (!b) throw new ApiError(404, S.notFound);
  return clone(b);
}
export async function getBookReadings(bookId) {
  return clone((await db()).readings.filter(r => r.bookId === bookId));
}

// ---------- themes ----------
export async function saveTheme(theme) {
  const d = await db();
  throwIfInvalid(validateTheme(theme));
  const dup = d.themes.find(t => lc(t.name) === lc(theme.name));
  if (dup) throw new ApiError(409, S.v.themeTaken(dup.name));
  const saved = { id: nextId(d.themes), name: theme.name.trim() };
  d.themes.push(saved);
  write(d);
  return clone(saved);
}

// ---------- authors ----------
export async function saveAuthor(author) {
  const d = await db();
  if (author.id != null && !d.authors.some(a => a.id === author.id)) throw new ApiError(404, S.notFound);
  throwIfInvalid(validateAuthor(author, d));
  const dup = d.authors.find(a => a.id !== author.id && lc(a.name) === lc(author.name));
  if (dup) throw new ApiError(409, S.v.nameTaken(dup.name));
  const rec = { id: author.id, name: author.name.trim(), countryId: author.countryId ?? null,
    birthDate: author.birthDate || null, deathDate: author.deathDate || null };
  const i = d.authors.findIndex(a => a.id === author.id);
  if (i >= 0) d.authors[i] = rec; else { rec.id = nextId(d.authors); d.authors.push(rec); }
  write(d);
  return clone(rec);
}

export async function deleteAuthor(id) {
  const d = await db();
  const linked = d.books.filter(b => b.authorIds.includes(id));
  if (linked.length) throw new ApiError(409, S.v.authorLinked(linked.length, linked.map(b => b.title).join(', ')));
  d.authors = d.authors.filter(a => a.id !== id);
  write(d);
}

// ---------- books ----------
// firstReading (optional) is saved together with a NEW book in one step (FR-03).
// In Delivery 2 this becomes POST /api/books followed by POST /api/books/{id}/readings.
export async function saveBook(book, firstReading = null) {
  const d = await db();
  if (book.id != null && !d.books.some(b => b.id === book.id)) throw new ApiError(404, S.notFound);
  const errors = validateBook(book, d);
  if (firstReading) errors.push(...validateReading(firstReading, book).map(e => ({ ...e, field: 'reading.' + e.field })));
  if (book.id != null && Number.isInteger(book.publicationYear)) {
    const early = d.readings.some(r => r.bookId === book.id && r.yearRead != null && r.yearRead < book.publicationYear);
    if (early) errors.push({ field: 'publicationYear', message: S.v.pubYearAfterReading });
  }
  throwIfInvalid(errors);
  const rec = { id: book.id, title: book.title.trim(), authorIds: [...(book.authorIds || [])], publicationYear: book.publicationYear ?? null,
    form: book.form || null, mode: book.mode || null, content: book.content || null, themeIds: [...(book.themeIds || [])] };
  const i = d.books.findIndex(b => b.id === book.id);
  if (i >= 0) d.books[i] = rec; else { rec.id = nextId(d.books); d.books.push(rec); }
  if (firstReading) d.readings.push(normalizeReading({ ...firstReading, id: nextId(d.readings), bookId: rec.id }));
  write(d);
  return clone(rec);
}

export async function deleteBook(id) {
  const d = await db();
  d.books = d.books.filter(b => b.id !== id);
  d.readings = d.readings.filter(r => r.bookId !== id);   // cascade (FR-03)
  write(d);
}

// ---------- readings ----------
function normalizeReading(r) {
  return { id: r.id, bookId: r.bookId, status: r.status, yearRead: r.yearRead ?? null, grade: r.grade ?? null,
    recommendedBy: trimOrNull(r.recommendedBy), priority: r.priority ?? null, notes: trimOrNull(r.notes) };
}

export async function saveReading(reading) {
  const d = await db();
  if (reading.id != null && !d.readings.some(r => r.id === reading.id)) throw new ApiError(404, S.notFound);
  const book = d.books.find(b => b.id === reading.bookId);
  throwIfInvalid(validateReading(reading, book));
  const rec = normalizeReading(reading);
  const i = d.readings.findIndex(r => r.id === reading.id);
  if (i >= 0) d.readings[i] = rec; else { rec.id = nextId(d.readings); d.readings.push(rec); }
  write(d);
  return clone(rec);
}

export async function deleteReading(id) {
  const d = await db();
  d.readings = d.readings.filter(r => r.id !== id);
  write(d);
}
