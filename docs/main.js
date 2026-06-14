/* Android // Portfolio — interactions
   Two concerns only: theme persistence and scroll-reveal. Kept tiny + dependency-free. */
(function () {
  'use strict';

  /* ---- Theme toggle (persisted, respects OS preference on first visit) ---- */
  var root = document.documentElement;
  var toggle = document.getElementById('themeToggle');
  var STORE_KEY = 'ap-theme';

  function preferred() {
    try {
      var saved = localStorage.getItem(STORE_KEY);
      if (saved === 'light' || saved === 'dark') return saved;
    } catch (e) { /* storage blocked — fall through */ }
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }

  function apply(theme) {
    root.setAttribute('data-theme', theme);
    if (toggle) toggle.setAttribute('aria-pressed', String(theme === 'dark'));
    var meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', theme === 'dark' ? '#15120C' : '#F4F1E9');
  }

  apply(preferred());

  if (toggle) {
    toggle.addEventListener('click', function () {
      var next = root.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
      apply(next);
      try { localStorage.setItem(STORE_KEY, next); } catch (e) { /* ignore */ }
    });
  }

  /* ---- Scroll reveal ---- */
  var items = Array.prototype.slice.call(document.querySelectorAll('[data-reveal]'));
  var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  if (reduce || !('IntersectionObserver' in window)) {
    items.forEach(function (el) { el.classList.add('is-in'); });
  } else {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-in');
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12, rootMargin: '0px 0px -8% 0px' });
    items.forEach(function (el) { io.observe(el); });
  }
})();
