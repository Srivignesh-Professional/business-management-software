document.addEventListener('DOMContentLoaded', function () {
  var el = document.getElementById('cal'); if (!el || !window.FullCalendar) return;
  var narrow = matchMedia('(max-width: 700px)').matches;
  new FullCalendar.Calendar(el, {
    initialView: narrow ? 'listMonth' : 'dayGridMonth', height: 'auto', firstDay: 1,
    headerToolbar: { left: 'prev,next today', center: 'title', right: narrow ? 'listMonth,dayGridMonth' : 'dayGridMonth,listMonth' },
    events: el.dataset.events, eventDisplay: 'block',
    noEventsContent: 'Nothing scheduled in this period.'
  }).render();
});
