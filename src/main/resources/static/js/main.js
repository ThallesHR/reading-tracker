// Entry point: routing, events and the flow between forms, validation and the store.
import * as store from './store.js';
import { ApiError } from './store.js';
import * as R from './render.js';
import { S } from './strings.js';
import { STATUSES, allowsYear, allowsGrade, allowsPriority, validateAuthor, validateBook, validateReading } from './validation.js';

const $ = s => document.querySelector(s);
const view = $('#view'), notice = $('#notice');
const dlg = $('#dlg'), form = $('#dlgForm'), banner = $('#dlgBanner');
let handler = null;
let sort = { key: 'yearRead', dir: 'desc' };   // FR-05 default: year read, most recent first (ties: ID ascending)

// ---------- helpers ----------
function toast(msg) {
  const t = $('#toast'); t.textContent = msg; t.classList.add('on');
  clearTimeout(toast.timer); toast.timer = setTimeout(() => t.classList.remove('on'), 2500);
}
function showNotice(msg) {
  notice.textContent = msg; notice.hidden = !msg;
  if (msg) { notice.scrollIntoView({ block: 'nearest' }); notice.focus(); }
}
function confirmBox(msg) {
  return new Promise(resolve => {
    const c = $('#confirmDlg');
    $('#confirmMsg').textContent = msg;
    c.returnValue = '';
    c.addEventListener('close', () => resolve(c.returnValue === 'yes'), { once: true });
    c.showModal();
  });
}
function clearErrors() {
  banner.hidden = true; banner.textContent = '';
  form.querySelectorAll('.err').forEach(p => (p.textContent = ''));
  form.querySelectorAll('[aria-invalid]').forEach(i => i.removeAttribute('aria-invalid'));
}
// Shows a message next to the field that failed (FR-06). Returns false if the field is not in the form.
function fieldError(name, msg) {
  const box = form.querySelector(`[data-field="${CSS.escape(name)}"]`);
  if (!box) return false;
  box.querySelector('.err').textContent = msg;
  box.querySelector('input:not([type=search]),select,textarea')?.setAttribute('aria-invalid', 'true');
  return true;
}
// 400: one message per field. 404/409: one message; conflictField says where a 409 belongs (e.g., duplicate name).
function showErrors(err, conflictField = null) {
  let rest;
  if (err.status === 400) rest = err.errors.filter(e => !fieldError(e.field, e.message)).map(e => e.message);
  else rest = err.status === 409 && conflictField && fieldError(conflictField, err.message) ? [] : [err.message];
  if (rest.length) { banner.textContent = rest.join(' '); banner.hidden = false; }
  (form.querySelector('[aria-invalid]') || banner).focus?.();
}
// Client-side check before calling the store; throws the same error shape the API uses.
function check(errors) {
  if (errors.length) throw new ApiError(400, S.v.validationFailed, errors);
}

// Enables only the fields each status allows (FR-04).
function syncStatus() {
  form.querySelectorAll('select[name$="status"]').forEach(sel => {
    const p = sel.name.slice(0, -'status'.length), s = sel.value;
    const set = (k, on) => { const el = form.elements[p + k]; if (el) el.disabled = !on; };
    set('yearRead', allowsYear(s)); set('grade', allowsGrade(s)); set('priority', allowsPriority(s));
  });
}
function openDialog(title, html, onSubmit, conflictField = null) {
  $('#dlgTitle').textContent = title; $('#dlgBody').innerHTML = html;
  clearErrors(); handler = { onSubmit, conflictField }; syncStatus(); dlg.showModal();
  form.querySelector('input:not([readonly]),select,textarea')?.focus();
}

// Reading form values. A number input with text the browser cannot parse becomes NaN,
// so validation reports it instead of silently saving an empty value.
const text = k => { const el = form.elements[k]; if (!el || el.disabled) return null; const v = el.value.trim(); return v === '' ? null : v; };
const number = k => {
  const el = form.elements[k];
  if (!el || el.disabled) return null;
  if (el.validity?.badInput) return NaN;
  return el.value.trim() === '' ? null : Number(el.value);
};
const readReading = (p = '') => {
  const status = text(p + 'status');
  return {
    status,
    yearRead: allowsYear(status) ? number(p + 'yearRead') : null,
    grade: allowsGrade(status) ? number(p + 'grade') : null,
    priority: allowsPriority(status) ? text(p + 'priority') : null,   // FR-04: cleared when leaving Want to read
    recommendedBy: text(p + 'recommendedBy'),                         // kept on every status change
    notes: text(p + 'notes'),
  };
};
const checkedIds = name => [...form.querySelectorAll(`input[name="${name}"]:checked`)].map(i => Number(i.value));

// ---------- views ----------
function route() {
  const h = location.hash.slice(1) || 'log';
  const m = h.match(/^book\/(\d+)$/);
  return m ? { name: 'book', id: Number(m[1]) } : { name: ['books', 'authors'].includes(h) ? h : 'log' };
}

async function show() {
  const r = route();
  R.markNav(r.name === 'book' ? 'books' : r.name);
  const [authors, books, readings, countries, themes] = await Promise.all(
    [store.getAuthors(), store.getBooks(), store.getReadings(), store.getCountries(), store.getThemes()]);
  const authorsById = new Map(authors.map(a => [a.id, a]));

  if (r.name === 'books') {
    const counts = new Map();
    readings.forEach(x => counts.set(x.bookId, (counts.get(x.bookId) || 0) + 1));
    view.innerHTML = R.booksView([...books].sort(R.byText('title')), authorsById, counts);
  } else if (r.name === 'book') {
    const b = books.find(x => x.id === r.id);
    if (!b) { location.hash = 'books'; return; }
    view.innerHTML = R.bookDetailView(b, { authorsById, themesById: new Map(themes.map(t => [t.id, t])),
      readings: readings.filter(x => x.bookId === b.id) });
  } else if (r.name === 'authors') {
    const counts = new Map();
    books.forEach(b => b.authorIds.forEach(i => counts.set(i, (counts.get(i) || 0) + 1)));
    view.innerHTML = R.authorsView([...authors].sort(R.byText('name')), countries, counts);
  } else {
    const byId = new Map(books.map(b => [b.id, b]));
    const rows = readings.map(x => {
      const b = byId.get(x.bookId);
      return { id: x.id, bookId: x.bookId, title: b?.title ?? '', authors: R.authorNames(b, authorsById), status: x.status, yearRead: x.yearRead, grade: x.grade };
    });
    view.innerHTML = R.logView(sortRows(rows), sort);
  }
}

// FR-05: missing values always sort after filled ones (in both directions); ties by ID ascending.
function sortRows(rows) {
  const { key, dir } = sort;
  const isMissing = v => v === null || v === undefined || v === '';
  const value = r => (key === 'status' ? STATUSES.indexOf(r.status) : typeof r[key] === 'string' ? r[key].toLowerCase() : r[key]);
  return [...rows].sort((a, b) => {
    const x = isMissing(a[key]) ? null : value(a), y = isMissing(b[key]) ? null : value(b);
    if ((x === null) !== (y === null)) return x === null ? 1 : -1;
    if (x !== null && x !== y) {
      const c = typeof x === 'string' ? x.localeCompare(y) : x - y;
      return dir === 'asc' ? c : -c;
    }
    return a.id - b.id;
  });
}

// ---------- dialogs ----------
async function authorDialog(id) {
  const [countries, authors] = await Promise.all([store.getCountries(), store.getAuthors()]);
  const a = authors.find(x => x.id === id) || {};
  const sorted = [...countries].sort(R.byText('name'));
  openDialog(id ? S.authors.editTitle : S.authors.newTitle, R.authorForm(a, sorted), () => {
    const author = { id: a.id ?? null, name: text('name'), countryId: number('countryId'), birthDate: text('birthDate'), deathDate: text('deathDate') };
    check(validateAuthor(author, { countries }));
    return store.saveAuthor(author);
  }, 'name');
}

async function bookDialog(id) {
  const [authors, themes, books] = await Promise.all([store.getAuthors(), store.getThemes(), store.getBooks()]);
  const b = books.find(x => x.id === id) || {};
  const html = R.bookForm(b, { authors: [...authors].sort(R.byText('name')), themes: [...themes].sort(R.byText('name')), withReading: !id });
  openDialog(id ? S.books.editTitle : S.books.newTitle, html, async () => {
    const book = { id: b.id ?? null, title: text('title'), authorIds: checkedIds('authorIds'), publicationYear: number('publicationYear'),
      form: text('form'), mode: text('mode'), content: text('content'), themeIds: checkedIds('themeIds') };
    const first = form.elements.addReading?.checked ? readReading('reading.') : null;
    const errors = validateBook(book, { authors, themes: await store.getThemes() });   // themes may have been created in this form
    if (first) errors.push(...validateReading(first, book).map(e => ({ ...e, field: 'reading.' + e.field })));
    check(errors);
    return store.saveBook(book, first);
  });
}

async function readingDialog(id, bookId) {
  const [books, readings] = await Promise.all([store.getBooks(), store.getReadings()]);
  const prev = readings.find(r => r.id === id);
  const fixed = books.find(b => b.id === (prev ? prev.bookId : bookId));
  openDialog(id ? S.reading.editTitle : S.reading.newTitle, R.readingForm(prev || {}, [...books].sort(R.byText('title')), fixed), async () => {
    const r = { ...readReading(), id: prev?.id ?? null, bookId: fixed ? fixed.id : number('bookId') };
    check(validateReading(r, books.find(b => b.id === r.bookId)));
    // FR-04: values the new status does not allow are cleared only after the user confirms.
    if (prev) {
      const lostYear = prev.yearRead != null && !allowsYear(r.status), lostGrade = prev.grade != null && !allowsGrade(r.status);
      if (lostYear || lostGrade) {
        const what = lostYear && lostGrade ? S.clearBoth : lostYear ? S.clearYear : S.clearGrade;
        if (!(await confirmBox(S.confirmClear(r.status, what)))) return false;
      }
    }
    return store.saveReading(r);
  });
}

// ---------- events ----------
form.addEventListener('submit', async e => {
  e.preventDefault(); clearErrors();
  try {
    if ((await handler.onSubmit()) === false) return;
    dlg.close(); toast(S.saved); await show();
  } catch (err) {
    if (err instanceof ApiError) showErrors(err, handler.conflictField);
    else { console.error(err); banner.textContent = S.genericError; banner.hidden = false; }
  }
});
form.addEventListener('change', e => {
  if (e.target.matches('select[name$="status"]')) syncStatus();
  if (e.target.id === 'addReading') {
    const fs = $('#firstReading');
    fs.hidden = fs.disabled = !e.target.checked;
    syncStatus();
  }
});
form.addEventListener('input', e => {
  if (e.target.id !== 'authorFilter') return;
  const q = e.target.value.trim().toLowerCase();
  form.querySelectorAll('#authorList .check').forEach(l => { l.hidden = q && !l.textContent.toLowerCase().includes(q); });
});
form.addEventListener('keydown', e => {   // Enter in "New theme" adds the theme instead of submitting the form
  if (e.key === 'Enter' && e.target.id === 'newTheme') { e.preventDefault(); form.querySelector('[data-action="add-theme"]').click(); }
});

async function addTheme() {
  const inp = $('#newTheme'), box = form.querySelector('[data-field="themeIds"]');
  box.querySelector('.err').textContent = '';
  try {
    const t = await store.saveTheme({ name: inp.value });
    $('#themeList').insertAdjacentHTML('beforeend', R.themeItem(t, true));
    inp.value = '';
  } catch (err) {
    if (!(err instanceof ApiError)) throw err;
    if (err.status === 409) {   // already exists: just select it
      const existing = (await store.getThemes()).find(t => t.name.toLowerCase() === inp.value.trim().toLowerCase());
      const cb = existing && form.querySelector(`input[name="themeIds"][value="${existing.id}"]`);
      if (cb) { cb.checked = true; inp.value = ''; }
    }
    fieldError('themeIds', err.status === 400 ? err.errors[0].message : err.message);
  }
}

document.addEventListener('click', async e => {
  const el = e.target.closest('[data-action]');
  if (!el) return;
  const { action } = el.dataset, id = el.dataset.id ? Number(el.dataset.id) : null;
  if (action !== 'add-theme') showNotice('');
  try {
    if (action === 'sort') {
      const k = el.dataset.key;
      sort = sort.key === k ? { key: k, dir: sort.dir === 'asc' ? 'desc' : 'asc' } : { key: k, dir: k === 'yearRead' || k === 'grade' ? 'desc' : 'asc' };
      await show();
    } else if (action === 'reset') {
      if (await confirmBox(S.confirmReset)) { await store.resetData(); sort = { key: 'yearRead', dir: 'desc' }; location.hash = 'log'; await show(); toast(S.resetDone); }
    } else if (action === 'new-author') await authorDialog(null);
    else if (action === 'edit-author') await authorDialog(id);
    else if (action === 'delete-author') {
      const a = (await store.getAuthors()).find(x => x.id === id);
      if (await confirmBox(S.confirmDeleteAuthor(a.name))) { await store.deleteAuthor(id); toast(S.deleted); await show(); }
    } else if (action === 'new-book') await bookDialog(null);
    else if (action === 'edit-book') await bookDialog(id);
    else if (action === 'delete-book') {
      const [book, rs] = await Promise.all([store.getBook(id), store.getBookReadings(id)]);
      if (await confirmBox(S.confirmDeleteBook(book.title, rs.length))) {
        await store.deleteBook(id); toast(S.deleted);
        if (route().name === 'book') location.hash = 'books'; else await show();
      }
    } else if (action === 'add-reading') await readingDialog(null, el.dataset.bookId ? Number(el.dataset.bookId) : null);
    else if (action === 'edit-reading') await readingDialog(id);
    else if (action === 'delete-reading') {
      const [rs, bs] = await Promise.all([store.getReadings(), store.getBooks()]);
      const r = rs.find(x => x.id === id);
      if (await confirmBox(S.confirmDeleteReading(bs.find(b => b.id === r.bookId)?.title ?? ''))) { await store.deleteReading(id); toast(S.deleted); await show(); }
    } else if (action === 'add-theme') await addTheme();
  } catch (err) {
    if (err instanceof ApiError) showNotice(err.message);   // e.g., 409: author linked to books (names the books)
    else { console.error(err); showNotice(S.genericError); }
  }
});

view.addEventListener('change', e => {
  if (e.target.id !== 'sortSelect') return;
  const [key, dir] = e.target.value.split(':');
  sort = { key, dir };
  show().then(() => $('#sortSelect')?.focus());
});
$('#dlgCancel').addEventListener('click', () => dlg.close());
window.addEventListener('hashchange', () => { showNotice(''); show(); window.scrollTo(0, 0); });

// ---------- start ----------
async function start() {
  R.header();
  $('#dlgCancel').textContent = S.cancel; $('#dlgSave').textContent = S.save;
  $('#confirmNo').textContent = S.no; $('#confirmYes').textContent = S.yes;
  try { await store.init(); await show(); }
  catch (err) { console.error(err); showNotice(S.seedError); }
}
start();
