(function () {
  function el(t, c, x) { var e = document.createElement(t); if (c) e.className = c; if (x) e.textContent = x; return e; }
  var box = el('div', 'toasts'); box.id = 'toasts'; box.setAttribute('aria-live', 'polite');
  function toast(msg, kind) {
    var t = el('div', 'toast ' + (kind || 'ok'), (kind === 'err' ? '⚠ ' : '✓ ') + msg); t.setAttribute('role', kind === 'err' ? 'alert' : 'status'); box.appendChild(t);
    requestAnimationFrame(function () { t.classList.add('in'); });
    function close() { t.classList.remove('in'); setTimeout(function () { t.remove(); }, 320); }
    if (kind === 'err') { var x = el('button', 'tx', '✕'); x.type = 'button'; x.setAttribute('aria-label', 'Dismiss'); x.onclick = close; t.appendChild(x); } else setTimeout(close, 4000);
  }
  var dlg = el('dialog', 'confirm'), msg = el('p'), row = el('div', 'acts'), no = el('button', 'btn ghost', 'Cancel'), yes = el('button', 'btn', 'Confirm'), pending = null;
  no.type = yes.type = 'button'; row.append(no, yes); dlg.append(msg, row);
  no.onclick = function () { dlg.close(); pending = null; };
  yes.onclick = function () { var f = pending; dlg.close(); pending = null; if (f) { f.dataset.ok = '1'; f.requestSubmit(); } };
  document.addEventListener('DOMContentLoaded', function () {
    document.body.append(box, dlg);
    var q = new URLSearchParams(location.search), err = q.get('error');
    if (err && location.pathname !== '/login') {
      window.__formError = err; toast(err, 'err'); document.querySelectorAll('main p.err').forEach(function (p) { p.remove(); });
      q.delete('error'); history.replaceState(null, '', location.pathname + (q.toString() ? '?' + q : ''));
    } else { try { var s = sessionStorage.getItem('toast'); if (s) toast(s, 'ok'); } catch (x) {} }
    try { sessionStorage.removeItem('toast'); } catch (x) {}
  });
  document.addEventListener('submit', function (e) {
    var f = e.target;
    if (f.dataset.confirm && !f.dataset.ok) { e.preventDefault(); pending = f; msg.textContent = f.dataset.confirm; yes.className = /\/(void|delete|cancel|reject|logo\/remove|reset-password)/.test(f.getAttribute('action') || '') ? 'btn danger' : 'btn'; dlg.showModal(); yes.focus(); return; }
    if (f.dataset.popup) { try { var vals = {}; Array.prototype.forEach.call(f.elements, function (c) { if (c.name && ['hidden', 'password', 'file', 'checkbox'].indexOf(c.type) < 0 && (c.type !== 'radio' || c.checked)) vals[c.name] = c.value; }); sessionStorage.setItem('lastForm', JSON.stringify({ t: f.dataset.popup, v: vals })); } catch (x) {} }
    var a = f.getAttribute('action') || '';
    if ((f.method || '').toLowerCase() === 'post' && !/^\/(login|logout|change-password)/.test(a)) { try { sessionStorage.setItem('toast', 'Saved'); } catch (x) {} }
    f.querySelectorAll('button:not([type=button])').forEach(function (b) { b.classList.add('loading'); setTimeout(function () { b.disabled = true; }, 0); });
  });
  window.addEventListener('pageshow', function (e) { if (e.persisted) document.querySelectorAll('button.loading').forEach(function (b) { b.disabled = false; b.classList.remove('loading'); }); });
})();
/* ---- floating labels and "add new" pop-ups (progressive enhancement) ---- */
(function () {
  function el(t, c, x) { var e = document.createElement(t); if (c) e.className = c; if (x) e.textContent = x; return e; }
  var SKIP = ['hidden', 'checkbox', 'radio', 'file', 'submit', 'button', 'color'];
  function fields(root) {
    (root || document).querySelectorAll('form.grid input, form.grid select, form.grid textarea, form.login input, dialog.modal select').forEach(function (c) {
      if (SKIP.indexOf(c.type) >= 0 || c.closest('.field') || c.closest('fieldset')) return;
      var p = c.parentElement, text = c.getAttribute('aria-label') || c.getAttribute('placeholder') || '', wrapLabel = p.tagName === 'LABEL', prev = c.id ? document.querySelector('label[for="' + c.id + '"]') : null;
      if (wrapLabel) text = Array.prototype.filter.call(p.childNodes, function (n) { return n.nodeType === 3; }).map(function (n) { return n.textContent; }).join('').trim() || text;
      if (prev) { text = prev.textContent.trim(); prev.remove(); }
      if (!text) return;
      var w = el('div', 'field'), l = el('label', '', text + (c.required ? ' *' : ''));
      if (!c.id) c.id = 'f' + Math.random().toString(36).slice(2, 8);
      l.htmlFor = c.id; if (c.tagName !== 'SELECT') c.placeholder = ' ';
      (wrapLabel ? p : c).replaceWith(w); w.append(c, l);
    });
  }
  function popups() {
    document.querySelectorAll('form[data-popup]').forEach(function (f) {
      var title = f.dataset.popup, d = el('dialog', 'modal'), head = el('div', 'mhead'), h = f.querySelector('h2') || el('h2', '', title), x = el('button', 'btn ghost', '✕');
      x.type = 'button'; x.setAttribute('aria-label', 'Close'); x.onclick = function () { d.close(); };
      head.append(h, x); f.classList.remove('card'); f.prepend(head); d.appendChild(f); document.body.appendChild(d);
      d.addEventListener('click', function (e) { if (e.target === d) d.close(); });
      var hdr = document.querySelector('main > header'), b = el('button', 'btn', '+ ' + title); b.type = 'button';
      b.onclick = function () { d.showModal(); var i = f.querySelector('input:not([type=hidden]),select'); if (i) i.focus(); };
      if (hdr) hdr.appendChild(b);
    });
  }
  function services() {
    document.querySelectorAll('select[name=clientId]').forEach(function (sel) {
      var svc = sel.form && sel.form.querySelector('select[name=serviceId]'); if (!svc) return;
      function apply() {
        var ids = ((sel.selectedOptions[0] || {}).dataset || {}).services; ids = ids ? ids.split(',') : []; var first = null;
        Array.prototype.forEach.call(svc.options, function (o) { var ok = ids.indexOf(o.value) >= 0; o.hidden = !ok; o.disabled = !ok; if (ok && !first) first = o; });
        var none = svc.querySelector('option.none');
        if (first) { if (none) none.hidden = true; if (!svc.selectedOptions[0] || svc.selectedOptions[0].disabled) svc.value = first.value; }
        else { if (!none) { none = document.createElement('option'); none.className = 'none'; none.value = ''; none.disabled = true; none.textContent = 'This client has no services'; svc.appendChild(none); } none.hidden = false; none.selected = true; }
      }
      sel.addEventListener('change', apply); apply();
    });
  }
  function extras() {
    document.querySelectorAll('input[type=color][data-var]').forEach(function (i) { i.addEventListener('input', function () { document.documentElement.style.setProperty(i.dataset.var, i.value); }); });
    document.querySelectorAll('.eye').forEach(function (b) { b.onclick = function () { var i = b.parentElement.querySelector('input'), show = i.type === 'password'; i.type = show ? 'text' : 'password'; b.textContent = show ? 'Hide' : 'Show'; b.setAttribute('aria-label', show ? 'Hide password' : 'Show password'); }; });
    function iso(x) { return new Date(x.getTime() - x.getTimezoneOffset() * 60000).toISOString().slice(0, 10); }
    var d = new Date(), y = new Date(d); y.setDate(d.getDate() - 1);
    document.querySelectorAll('input[name=dateOfBirth]').forEach(function (i) { i.max = iso(y); });
    document.querySelectorAll('form[action$="/admin/payments"] input[name=date]').forEach(function (i) { i.max = iso(d); });
  }
  function restore() {   // after a rejected pop-up form: reopen it with the typed values and the message
    var err = window.__formError, raw = null; try { raw = sessionStorage.getItem('lastForm'); sessionStorage.removeItem('lastForm'); } catch (x) {}
    if (!err || !raw) return; var s = JSON.parse(raw), f = document.querySelector('form[data-popup="' + s.t + '"]'); if (!f) return;
    Object.keys(s.v).forEach(function (k) { var c = f.elements[k]; if (c && c.value !== undefined) { c.value = s.v[k]; if (c.dispatchEvent) c.dispatchEvent(new Event('change')); } });
    var p = el('p', 'err', err); p.setAttribute('role', 'alert'); f.querySelector('.mhead').after(p); f.closest('dialog').showModal();
  }
  function init() { popups(); fields(); services(); extras(); restore(); }
  document.addEventListener('DOMContentLoaded', init);
  document.addEventListener('htmx:afterSwap', function (e) { fields(e.target); });
})();

/* ---- Material-style ripple on every button ---- */
(function () {
  var rm = matchMedia('(prefers-reduced-motion: reduce)').matches;
  document.addEventListener('pointerdown', function (e) {
    var b = e.target.closest && e.target.closest('.btn'); if (!b || b.disabled || rm) return;
    var r = b.getBoundingClientRect(), d = Math.max(r.width, r.height) * 2, s = document.createElement('span');
    s.className = 'ripple'; s.style.width = s.style.height = d + 'px'; s.style.left = (e.clientX - r.left - d / 2) + 'px'; s.style.top = (e.clientY - r.top - d / 2) + 'px';
    b.appendChild(s); setTimeout(function () { s.remove(); }, 650);
  });
})();

/* ---- copy buttons (credentials screen) ---- */
document.addEventListener('click', function (e) {
  var b = e.target.closest && e.target.closest('[data-copy]'); if (!b) return; var i = document.getElementById(b.dataset.copy), t = b.textContent;
  if (navigator.clipboard) navigator.clipboard.writeText(i.value).then(function () { b.textContent = 'Copied ✓'; setTimeout(function () { b.textContent = t; }, 1600); });
  else { i.select(); document.execCommand('copy'); }
});

/* ---- back navigation, subtitles, Manage menus, active filter ---- */
document.addEventListener('DOMContentLoaded', function () {
  var path = location.pathname, m = path.match(/^\/(admin|me)\/([a-z-]+)\/\d+/), main = document.querySelector('main'); if (!main) return;
  if (m) {
    var url = '/' + m[1] + '/' + m[2], side = document.querySelector('.sidebar nav a[href="' + url + '"]');
    var nav = document.createElement('nav'), a = document.createElement('a'), here = document.createElement('span');
    nav.className = 'crumbs'; nav.setAttribute('aria-label', 'Breadcrumb'); a.href = url;
    a.textContent = '← ' + (side ? side.textContent.trim() : m[2]); here.textContent = main.querySelector('h1').textContent; here.setAttribute('aria-current', 'page');
    nav.append(a, here); main.prepend(nav);
  }
  var subs = { '/super/businesses': 'Manage workspaces, brand themes and primary administrators.', '/admin/tasks': 'Track deliverables, assignees, due dates and approvals.', '/admin/projects': 'Track client projects, dates and status.', '/admin/clients': 'Manage clients and their services.', '/admin/employees': 'Manage your team and their access.', '/admin/payments': 'Record and review money received.', '/admin/spendings': 'Record and review money spent.' };
  var h = main.querySelector('header h1');
  if (subs[path] && h) { var box = document.createElement('div'), p = document.createElement('p'); p.textContent = subs[path]; h.replaceWith(box); box.append(h, p); }
  document.querySelectorAll('tbody td:last-child').forEach(function (td) {
    if (!td.querySelector('form')) return;
    var d = document.createElement('details'), s = document.createElement('summary'), body = document.createElement('div');
    d.className = 'menu'; s.className = 'btn ghost'; s.textContent = 'Manage ▾'; body.append.apply(body, Array.from(td.childNodes)); d.append(s, body); td.append(d);
  });
  document.addEventListener('click', function (e) { document.querySelectorAll('details.menu[open]').forEach(function (d) { if (!d.contains(e.target) && !e.target.closest('dialog')) d.open = false; }); });
  document.querySelectorAll('.card.acts > a').forEach(function (a) { if (a.pathname === path && a.search === location.search) a.classList.add('on'); });
});

/* ---- mobile sidebar drawer ---- */
document.addEventListener('DOMContentLoaded', function () {
  var side = document.querySelector('body > .sidebar'); if (!side) return;
  var bar = document.createElement('div'), btn = document.createElement('button'), name = document.createElement('strong'), scrim = document.createElement('div');
  bar.className = 'topbar'; scrim.className = 'scrim'; btn.type = 'button'; btn.textContent = '☰'; btn.setAttribute('aria-label', 'Menu');
  var biz = side.querySelector('.biz'); var logo = side.querySelector('.brandlogo'); if (biz) name.textContent = biz.textContent; else if (logo) name.append(logo.cloneNode());
  function set(open) { document.body.classList.toggle('nav-open', open); btn.setAttribute('aria-expanded', open); }
  btn.addEventListener('click', function () { set(true); }); scrim.addEventListener('click', function () { set(false); });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') set(false); });
  set(false); bar.append(btn, name); side.before(bar, scrim);
});

/* ---- tabs ---- */
document.addEventListener('DOMContentLoaded', function () {
  var tabs = document.querySelectorAll('.tabs [data-tab]'); if (!tabs.length) return;
  function show(name) {
    tabs.forEach(function (t) { t.setAttribute('aria-selected', t.dataset.tab === name); });
    document.querySelectorAll('[data-panel]').forEach(function (p) { p.hidden = p.dataset.panel !== name; });
    var add = document.querySelector('main > header > button.btn'); if (add) add.hidden = name !== 'people';
    try { sessionStorage.setItem('tab:' + location.pathname, name); } catch (e) {}
  }
  tabs.forEach(function (t) { t.addEventListener('click', function () { show(t.dataset.tab); }); });
  var saved; try { saved = sessionStorage.getItem('tab:' + location.pathname); } catch (e) {}
  show(saved || 'people');
});

/* ---- row edit dialogs ---- */
document.addEventListener('click', function (e) {
  var o = e.target.closest('[data-open]'), c = e.target.closest('[data-close]');
  if (o) { var m = o.closest('details'); if (m) m.open = false; document.getElementById(o.dataset.open).showModal(); }
  if (c) c.closest('dialog').close();
});

/* ---- client-side paging for long tables, keep filters in server pager, reveal page ---- */
document.addEventListener('DOMContentLoaded', function () {
  document.querySelectorAll('.card > table > tbody').forEach(function (body) {
    var rows = Array.from(body.rows), size = 20, page = 0, pages = Math.ceil(rows.length / size); if (pages < 2) return;
    var nav = document.createElement('div'), prev = document.createElement('button'), next = document.createElement('button'), label = document.createElement('span');
    nav.className = 'cpager'; [prev, next].forEach(function (b) { b.type = 'button'; b.className = 'btn ghost'; }); prev.textContent = 'Previous'; next.textContent = 'Next';
    function draw() { rows.forEach(function (r, i) { r.hidden = i < page * size || i >= (page + 1) * size; }); label.textContent = (page + 1) + ' / ' + pages; prev.disabled = !page; next.disabled = page === pages - 1; }
    prev.onclick = function () { page--; draw(); }; next.onclick = function () { page++; draw(); };
    nav.append(prev, label, next); body.closest('.card').append(nav); draw();
  });
  document.querySelectorAll('main a[href*="page="]').forEach(function (a) {
    var u = new URL(location.href); u.searchParams.set('page', new URL(a.href).searchParams.get('page')); a.href = u.pathname + u.search;
  });
  document.body.classList.add('ready');
});
