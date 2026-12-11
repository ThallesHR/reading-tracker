// Rendering: functions that turn data into HTML strings. No data access here.
import { S } from './strings.js';
import { FORMS, MODES, CONTENTS, STATUSES, PRIORITIES } from './validation.js';

export const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const missing = v => v === null || v === undefined || v === '';
const orDash = v => (missing(v) ? S.dash : esc(v));
export const fmtYear = y => (missing(y) ? S.dash : y < 0 ? `${-y} ${S.bc}` : String(y));
export const fmtGrade = g => (missing(g) ? S.dash : Number(g).toFixed(1));
const slug = s => String(s).toLowerCase().replace(/\s+/g, '-');
export const byText = key => (a, b) => String(a[key]).localeCompare(String(b[key]), undefined, { sensitivity: 'base' });

const opts = (list, sel, blankLabel = S.none) => (blankLabel ? `<option value="">${blankLabel}</option>` : '') +
  list.map(v => `<option value="${esc(v)}"${v === sel ? ' selected' : ''}>${esc(v)}</option>`).join('');
const optsObj = (list, sel, label, blankLabel = S.none) => (blankLabel ? `<option value="">${blankLabel}</option>` : '') +
  list.map(o => `<option value="${o.id}"${o.id === sel ? ' selected' : ''}>${esc(label(o))}</option>`).join('');

// A form field: label + control + the error message shown next to it (FR-06).
const errId = name => `err-${name.replace(/\W/g, '-')}`;
const field = (name, label, control) =>
  `<div class="field" data-field="${name}"><label for="f-${name}">${label}</label>${control}<p class="err" id="${errId(name)}" aria-live="polite"></p></div>`;
const input = (name, type, value, extra = '') =>
  `<input id="f-${name}" name="${name}" type="${type}" value="${esc(value ?? '')}" aria-describedby="${errId(name)}" ${extra}>`;
const select = (name, inner, extra = '') => `<select id="f-${name}" name="${name}" aria-describedby="${errId(name)}" ${extra}>${inner}</select>`;

export function header() {
  document.getElementById('appName').textContent = S.appName;
  document.getElementById('nav').innerHTML =
    Object.entries(S.nav).map(([k, v]) => `<a href="#${k}" data-route="${k}">${esc(v)}</a>`).join('') +
    `<button type="button" class="ghost" data-action="reset">${S.reset}</button>`;
}
export function markNav(route) {
  document.querySelectorAll('#nav a').forEach(a => {
    if (a.dataset.route === route) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current');
  });
}

const empty = cols => `<tr><td colspan="${cols}" class="empty">${S.empty}</td></tr>`;
const table = (caption, head, rows) =>
  `<div class="scroll"><table><caption class="sr-only">${caption}</caption><thead><tr>${head}</tr></thead><tbody>${rows}</tbody></table></div>`;
const th = h => `<th scope="col">${h}</th>`;
const btn = (action, id, label, cls = 'ghost', extra = '') =>
  `<button type="button" class="${cls} small" data-action="${action}" data-id="${id}" ${extra}>${label}</button>`;
const bar = (title, action, label) =>
  `<div class="bar"><h2>${title}</h2>${action ? `<button type="button" class="primary" data-action="${action}">${label}</button>` : ''}</div>`;
const badge = status => `<span class="badge s-${slug(status)}">${esc(status)}</span>`;
const bookLink = (id, title) => `<a href="#book/${id}">${esc(title)}</a>`;

// FR-05
export function logView(rows, sort) {
  const sortTh = (key, label) => {
    const on = sort.key === key;
    return `<th scope="col" aria-sort="${on ? (sort.dir === 'asc' ? 'ascending' : 'descending') : 'none'}"><button type="button" class="sort" data-action="sort" data-key="${key}">${label}<span aria-hidden="true">${on ? (sort.dir === 'asc' ? ' ▲' : ' ▼') : ''}</span></button></th>`;
  };
  const head = sortTh('title', S.log.title) + sortTh('authors', S.log.authors) + sortTh('status', S.log.status) +
    sortTh('yearRead', S.log.yearRead) + sortTh('grade', S.log.grade) + th(S.actions);
  const body = rows.map(r => `<tr>
    <td data-label="${S.log.title}">${bookLink(r.bookId, r.title)}</td><td data-label="${S.log.authors}">${orDash(r.authors)}</td>
    <td data-label="${S.log.status}">${badge(r.status)}</td>
    <td data-label="${S.log.yearRead}">${fmtYear(r.yearRead)}</td><td data-label="${S.log.grade}">${fmtGrade(r.grade)}</td>
    <td class="row-actions">${btn('edit-reading', r.id, S.edit)}${btn('delete-reading', r.id, S.delete, 'danger-text')}</td></tr>`).join('');
  // Phones hide the table header, so the same sort is offered as a select there.
  const keys = ['title', 'authors', 'status', 'yearRead', 'grade'];
  const sortSelect = `<label class="mobile-sort">${S.log.sortBy} <select id="sortSelect">${keys.flatMap(k => ['asc', 'desc'].map(d =>
    `<option value="${k}:${d}"${sort.key === k && sort.dir === d ? ' selected' : ''}>${S.log[k]} (${S.log[d]})</option>`)).join('')}</select></label>`;
  return bar(S.nav.log, 'add-reading', S.log.add) + `<div class="meta"><p class="hint">${S.count(rows.length, 'reading', 'readings')}</p>${sortSelect}</div>` +
    table(S.log.caption, head, body || empty(6));
}

// FR-02
export function booksView(books, authorsById, counts) {
  const head = [S.books.title, S.books.authors, S.books.year, S.books.form, S.books.readings, S.actions].map(th).join('');
  const body = books.map(b => `<tr>
    <td data-label="${S.books.title}">${bookLink(b.id, b.title)}</td>
    <td data-label="${S.books.authors}">${orDash(authorNames(b, authorsById))}</td>
    <td data-label="${S.books.year}">${fmtYear(b.publicationYear)}</td><td data-label="${S.books.form}">${orDash(b.form)}</td>
    <td data-label="${S.books.readings}">${counts.get(b.id) || 0}</td>
    <td class="row-actions">${btn('add-reading', '', S.addReadingTo, 'ghost', `data-book-id="${b.id}"`)}${btn('edit-book', b.id, S.edit)}${btn('delete-book', b.id, S.delete, 'danger-text')}</td></tr>`).join('');
  return bar(S.nav.books, 'new-book', S.books.add) + `<p class="hint">${S.count(books.length, 'book', 'books')}</p>` +
    table(S.books.caption, head, body || empty(6));
}

export const authorNames = (b, authorsById) => (b?.authorIds ?? []).map(i => authorsById.get(i)?.name).filter(Boolean).join(', ');

// FR-02 (view one book) + FR-03 (its readings: add, edit, delete)
export function bookDetailView(b, { authorsById, themesById, readings }) {
  const themes = b.themeIds.map(i => themesById.get(i)?.name).filter(Boolean).join(', ');
  const row = (label, value) => `<div><dt>${label}</dt><dd>${value}</dd></div>`;
  const details = `<dl class="details">
    ${row(S.book.authors, orDash(authorNames(b, authorsById)))}
    ${row(S.book.year, fmtYear(b.publicationYear))}
    ${row(S.book.form, orDash(b.form))}
    ${row(S.book.mode, orDash(b.mode))}
    ${row(S.book.content, orDash(b.content))}
    ${row(S.book.themes, orDash(themes))}</dl>`;
  const head = [S.log.status, S.log.yearRead, S.log.grade, S.book.priority, S.book.recommendedBy, S.book.notes, S.actions].map(th).join('');
  const body = readings.map(r => `<tr>
    <td data-label="${S.log.status}">${badge(r.status)}</td><td data-label="${S.log.yearRead}">${fmtYear(r.yearRead)}</td>
    <td data-label="${S.log.grade}">${fmtGrade(r.grade)}</td><td data-label="${S.book.priority}">${orDash(r.priority)}</td>
    <td data-label="${S.book.recommendedBy}">${orDash(r.recommendedBy)}</td><td data-label="${S.book.notes}" class="notes">${orDash(r.notes)}</td>
    <td class="row-actions">${btn('edit-reading', r.id, S.edit)}${btn('delete-reading', r.id, S.delete, 'danger-text')}</td></tr>`).join('');
  return `<p><a href="#books">${S.back}</a></p>
    <div class="bar"><h2>${esc(b.title)}</h2><div class="btns">${btn('edit-book', b.id, S.edit)}${btn('delete-book', b.id, S.delete, 'danger-text')}</div></div>
    <section class="card" aria-labelledby="h-details"><h3 id="h-details">${S.book.details}</h3>${details}</section>
    <section aria-labelledby="h-readings"><div class="bar"><h3 id="h-readings">${S.book.readings}</h3>${btn('add-reading', '', S.addReadingTo, 'primary', `data-book-id="${b.id}"`)}</div>
    ${readings.length ? table(S.book.readings, head, body) : `<p class="hint">${S.book.noReadings}</p>`}</section>`;
}

// FR-01
export function authorsView(authors, countries, bookCounts) {
  const cn = new Map(countries.map(c => [c.id, c.name]));
  const head = [S.authors.name, S.authors.country, S.authors.born, S.authors.died, S.authors.books, S.actions].map(th).join('');
  const body = authors.map(a => `<tr>
    <td data-label="${S.authors.name}">${esc(a.name)}</td><td data-label="${S.authors.country}">${orDash(cn.get(a.countryId))}</td>
    <td data-label="${S.authors.born}">${orDash(a.birthDate)}</td><td data-label="${S.authors.died}">${orDash(a.deathDate)}</td>
    <td data-label="${S.authors.books}">${bookCounts.get(a.id) || 0}</td>
    <td class="row-actions">${btn('edit-author', a.id, S.edit)}${btn('delete-author', a.id, S.delete, 'danger-text')}</td></tr>`).join('');
  return bar(S.nav.authors, 'new-author', S.authors.add) + `<p class="hint">${S.count(authors.length, 'author', 'authors')}</p>` +
    table(S.authors.caption, head, body || empty(6));
}

// ---------- forms ----------
export function authorForm(a, countries) {
  return field('name', S.f.name, input('name', 'text', a.name, 'required autocomplete="off"')) +
    field('countryId', S.f.country, select('countryId', optsObj(countries, a.countryId, c => c.name))) +
    field('birthDate', S.f.birth, input('birthDate', 'date', a.birthDate)) +
    field('deathDate', S.f.death, input('deathDate', 'date', a.deathDate));
}

export const themeItem = (t, checked) =>
  `<label class="check"><input type="checkbox" name="themeIds" value="${t.id}"${checked ? ' checked' : ''}> ${esc(t.name)}</label>`;

export function readingFields(prefix, r = {}) {
  const n = k => prefix + k;
  return field(n('status'), S.reading.status, select(n('status'), opts(STATUSES, r.status || 'Want to read', null))) +
    field(n('yearRead'), S.reading.yearRead, input(n('yearRead'), 'number', r.yearRead, 'step="1" inputmode="numeric"')) +
    field(n('grade'), S.reading.grade, input(n('grade'), 'number', r.grade, 'step="0.5" min="0" max="10" inputmode="decimal"')) +
    field(n('priority'), S.reading.priority, select(n('priority'), opts(PRIORITIES, r.priority))) +
    field(n('recommendedBy'), S.reading.recommendedBy, input(n('recommendedBy'), 'text', r.recommendedBy)) +
    field(n('notes'), S.reading.notes, `<textarea id="f-${n('notes')}" name="${n('notes')}" rows="3" aria-describedby="${errId(n('notes'))}">${esc(r.notes ?? '')}</textarea>`);
}

export function bookForm(b, { authors, themes, withReading }) {
  const authorList = authors.length
    ? authors.map(a => `<label class="check"><input type="checkbox" name="authorIds" value="${a.id}"${b.authorIds?.includes(a.id) ? ' checked' : ''}> ${esc(a.name)}</label>`).join('')
    : `<p class="hint">${S.noAuthors}</p>`;
  return field('title', S.f.title, input('title', 'text', b.title, 'required autocomplete="off"')) +
    `<fieldset class="field" data-field="authorIds"><legend>${S.f.authors}</legend>
      <input type="search" id="authorFilter" placeholder="${S.f.filterAuthors}" aria-label="${S.f.filterAuthors}" autocomplete="off">
      <div class="checklist" id="authorList">${authorList}</div><p class="err" id="${errId('authorIds')}" aria-live="polite"></p></fieldset>` +
    field('publicationYear', S.f.pubYear, input('publicationYear', 'number', b.publicationYear, 'step="1" inputmode="numeric"')) +
    field('form', S.f.form, select('form', opts(FORMS, b.form))) +
    field('mode', S.f.mode, select('mode', opts(MODES, b.mode))) +
    field('content', S.f.content, select('content', opts(CONTENTS, b.content))) +
    `<fieldset class="field" data-field="themeIds"><legend>${S.f.themes}</legend>
      <div class="checklist" id="themeList">${themes.map(t => themeItem(t, b.themeIds?.includes(t.id))).join('')}</div>
      <div class="inline"><input id="newTheme" type="text" placeholder="${S.f.newTheme}" aria-label="${S.f.newTheme}" autocomplete="off"><button type="button" class="ghost" data-action="add-theme">${S.f.addTheme}</button></div>
      <p class="err" id="${errId('themeIds')}" aria-live="polite"></p></fieldset>` +
    (withReading ? `<label class="check toggle"><input type="checkbox" name="addReading" id="addReading"> ${S.reading.first}</label>
      <fieldset id="firstReading" hidden disabled><legend>${S.reading.firstLegend}</legend>${readingFields('reading.', {})}</fieldset>` : '');
}

export function readingForm(r, books, lockedBook) {
  const bookControl = lockedBook
    ? `<input id="f-bookId" type="text" value="${esc(lockedBook.title)}" readonly>`
    : select('bookId', optsObj(books, r.bookId, b => b.title, S.reading.chooseBook));
  return field('bookId', S.reading.book, bookControl) + readingFields('', r);
}
