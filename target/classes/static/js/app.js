(function () {
  var reduce = matchMedia('(prefers-reduced-motion: reduce)').matches;
  function fmt(n, p) { return p + n.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }); }
  function countUp() {
    document.querySelectorAll('[data-count]').forEach(function (el) {
      var v = parseFloat(el.dataset.count), p = el.dataset.prefix || '';
      if (reduce || isNaN(v)) return;
      var t0 = null; (function f(t) { if (!t0) t0 = t; var k = Math.min(1, (t - t0) / 600);
        el.textContent = (v < 0 ? '−' : '') + fmt(Math.abs(v) * (1 - Math.pow(1 - k, 3)), p); if (k < 1) requestAnimationFrame(f); })(performance.now());
    });
  }
  function chart() {
    var c = document.getElementById('flow'); if (!c || !window.Chart) return; var d = JSON.parse(c.dataset.chart);
    new Chart(c, { type: 'bar', data: { labels: d.labels, datasets: [{ label: 'Income', data: d.income, backgroundColor: (getComputedStyle(document.documentElement).getPropertyValue('--aqua').trim() || '#7BC4C4'), borderRadius: 6 }, { label: 'Spending', data: d.spent, backgroundColor: '#E8A87C', borderRadius: 6 }] },
      options: { animation: { duration: reduce ? 0 : 600, easing: 'easeOutQuad' }, responsive: true, maintainAspectRatio: false } });
  }
  document.addEventListener('DOMContentLoaded', function () { countUp(); chart(); });
  document.body && document.body.addEventListener('htmx:afterSwap', countUp);
})();

(function () {
  function sparks() {
    var c = document.getElementById('flow'); if (!c) return; var d = JSON.parse(c.dataset.chart);
    document.querySelectorAll('.spark').forEach(function (s) {
      var v = d[s.dataset.series], max = Math.max.apply(null, v) || 1;
      s.innerHTML = '<polyline points="' + v.map(function (n, i) { return i * 100 / (v.length - 1) + ',' + (26 - n / max * 24); }).join(' ') + '"/>';
    });
  }
  document.addEventListener('DOMContentLoaded', function () {
    if (location.hash === '#new') { var b = document.querySelector('main > header > button.btn'); if (b) b.click(); }
    var g = document.getElementById('greet'); if (!g) return; var now = new Date(), h = now.getHours();
    g.textContent = h < 12 ? 'Good morning' : h < 17 ? 'Good afternoon' : 'Good evening';
    document.getElementById('today').textContent = '· ' + now.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' });
    sparks(); document.body.addEventListener('htmx:afterSwap', sparks);
    var el = document.getElementById('status'); if (!el || !window.Chart) return;
    var counts = JSON.parse(el.dataset.counts), css = getComputedStyle(document.documentElement);
    if (!counts.some(Boolean)) { el.parentElement.textContent = 'No tasks yet.'; return; }
    new Chart(el, { type: 'doughnut', data: { labels: ['Created', 'Assigned', 'In progress', 'Pending approval', 'Closed'], datasets: [{ data: counts, backgroundColor: ['#E8A87C', '#6FB8B5', css.getPropertyValue('--aqua').trim(), '#E0B44C', '#B8C0C2'] }] },
      options: { maintainAspectRatio: false, cutout: '68%', plugins: { legend: { display: false } } } });
    var names = ['Created', 'Assigned', 'In progress', 'Pending approval', 'Closed'], colors = ['#E8A87C', '#6FB8B5', css.getPropertyValue('--aqua').trim(), '#E0B44C', '#B8C0C2'], total = counts.reduce(function (x, y) { return x + y; }, 0);
    var list = document.getElementById('legend');
    names.forEach(function (n, i) { var li = document.createElement('li'), dot = document.createElement('i'), t = document.createElement('span'), v = document.createElement('b'); dot.style.background = colors[i]; t.textContent = n; v.textContent = counts[i]; li.append(dot, t, v); list.append(li); });
    var mid = document.createElement('div'); mid.className = 'mid'; mid.textContent = total + ' tasks'; el.parentElement.append(mid);
    function progress() { var bar = document.getElementById('donebar'); if (!bar) return; bar.style.width = (counts[4] * 100 / total) + '%'; document.getElementById('donetext').textContent = counts[4] + ' of ' + total + ' tasks closed'; }
    progress(); document.body.addEventListener('htmx:afterSwap', progress);
  });
})();
