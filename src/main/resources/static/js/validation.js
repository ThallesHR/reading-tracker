// Validation: controlled lists and every Section 4 rule.
// Pure functions: each returns a list of { field, message } (empty = valid).
// main.js calls them before saving (client-side check, FR-06) and store.js calls
// them again, the way the server will in Delivery 2.
import { S } from './strings.js';

export const FORMS = ['Novel', 'Novella', 'Short Story', 'Short Story Collection', 'Play', 'Essay', 'Treatise', 'Diary', 'Graphic Novel'];
export const MODES = ['Prose', 'Drama', 'Poetry', 'Sequential Art'];
export const CONTENTS = ['Fiction', 'Non-fiction'];
export const STATUSES = ['Want to read', 'Reading', 'Paused', 'Read', 'Abandoned'];
export const PRIORITIES = ['Low', 'Medium', 'High'];

export const allowsYear = s => s === 'Read' || s === 'Abandoned';
export const allowsGrade = s => s === 'Read' || s === 'Abandoned';
export const allowsPriority = s => s === 'Want to read';

const V = S.v;
const thisYear = () => new Date().getFullYear();
const pad = n => String(n).padStart(2, '0');
const today = () => { const d = new Date(); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; };
const isDate = v => /^\d{4}-\d{2}-\d{2}$/.test(v) && !isNaN(Date.parse(v));
const blank = v => v === null || v === undefined || v === '';
const blankText = v => blank(v) || !String(v).trim();

function collector() {
  const errors = [];
  return { errors, add: (field, message) => errors.push({ field, message }) };
}

// ctx: { countries }
export function validateAuthor(a, ctx) {
  const { errors, add } = collector();
  if (blankText(a.name)) add('name', V.nameRequired);
  if (!blank(a.countryId) && !ctx.countries.some(c => c.id === a.countryId)) add('countryId', V.countryFromList);
  if (!blank(a.birthDate)) {
    if (!isDate(a.birthDate)) add('birthDate', V.birthInvalid);
    else if (a.birthDate > today()) add('birthDate', V.birthFuture);
  }
  if (!blank(a.deathDate)) {
    if (!isDate(a.deathDate)) add('deathDate', V.deathInvalid);
    else if (!blank(a.birthDate) && isDate(a.birthDate) && a.deathDate <= a.birthDate) add('deathDate', V.deathAfterBirth);
  }
  return errors;
}

// ctx: { authors, themes }
export function validateBook(b, ctx) {
  const { errors, add } = collector();
  if (blankText(b.title)) add('title', V.titleRequired);
  if (!blank(b.publicationYear)) {
    const y = b.publicationYear;
    if (!Number.isInteger(y)) add('publicationYear', V.pubYearInteger);
    else if (y === 0) add('publicationYear', V.pubYearZero);
    else if (y > thisYear()) add('publicationYear', V.pubYearFuture);
  }
  if (!blank(b.form) && !FORMS.includes(b.form)) add('form', V.formFromList);
  if (!blank(b.mode) && !MODES.includes(b.mode)) add('mode', V.modeFromList);
  if (!blank(b.content) && !CONTENTS.includes(b.content)) add('content', V.contentFromList);
  const authorIds = b.authorIds || [], themeIds = b.themeIds || [];
  if (authorIds.some(id => !ctx.authors.some(a => a.id === id))) add('authorIds', V.unknownAuthor);
  else if (new Set(authorIds).size !== authorIds.length) add('authorIds', V.duplicateAuthor);
  if (themeIds.some(id => !ctx.themes.some(t => t.id === id))) add('themeIds', V.unknownTheme);
  else if (new Set(themeIds).size !== themeIds.length) add('themeIds', V.duplicateTheme);
  return errors;
}

// book: the book this reading belongs to (needed for the publication-year rule)
export function validateReading(r, book) {
  const { errors, add } = collector();
  if (!book) add('bookId', V.bookRequired);
  if (blank(r.status) || !STATUSES.includes(r.status)) add('status', V.statusFromList);
  if (!blank(r.yearRead)) {
    if (!allowsYear(r.status)) add('yearRead', V.yearReadNotAllowed);
    else if (!Number.isInteger(r.yearRead)) add('yearRead', V.yearReadInteger);
    else if (r.yearRead > thisYear()) add('yearRead', V.yearReadFuture);
    else if (book && !blank(book.publicationYear) && r.yearRead < book.publicationYear) add('yearRead', V.yearReadBeforePub);
  } else if (r.status === 'Read') add('yearRead', V.yearReadRequired);
  if (!blank(r.grade)) {
    if (!allowsGrade(r.status)) add('grade', V.gradeNotAllowed);
    else if (typeof r.grade !== 'number' || isNaN(r.grade) || r.grade < 0 || r.grade > 10 || (r.grade * 2) % 1 !== 0) add('grade', V.gradeRange);
  }
  if (!blank(r.priority)) {
    if (!allowsPriority(r.status)) add('priority', V.priorityNotAllowed);
    else if (!PRIORITIES.includes(r.priority)) add('priority', V.priorityFromList);
  }
  return errors;
}

export function validateTheme(t) {
  return blankText(t.name) ? [{ field: 'name', message: V.themeRequired }] : [];
}
