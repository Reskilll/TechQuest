/* AI DARE service worker
 * Cache-first with network fallback for the app shell.
 * Anything under /api is never cached — verdicts and puzzles must stay live.
 *
 * Bump CACHE_VERSION whenever index.html changes, otherwise installed
 * players keep serving the copy already in their cache.
 */

const CACHE_VERSION = 'ai-dare-v1';

const PRECACHE = [
  './',
  './index.html',
  './manifest.json',
  './icon-192.png',
  './icon-512.png'
];

/* ---------- install: precache the shell ---------- */
self.addEventListener('install', (event) => {
  event.waitUntil(
    caches
      .open(CACHE_VERSION)
      // addAll is atomic: one bad entry fails the whole install, so add
      // individually and tolerate a miss (icons may not exist yet in dev)
      .then((cache) => Promise.all(
        PRECACHE.map((url) => cache.add(url).catch(() => null))
      ))
      .then(() => self.skipWaiting())
      .catch(() => null)
  );
});

/* ---------- activate: drop caches from older versions ---------- */
self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) => Promise.all(
        keys.filter((k) => k !== CACHE_VERSION).map((k) => caches.delete(k))
      ))
      .then(() => self.clients.claim())
      .catch(() => null)
  );
});

/* ---------- fetch: cache-first, network fallback ---------- */
self.addEventListener('fetch', (event) => {
  const req = event.request;

  // only GET is cacheable; POSTs fall straight through to the network
  if (req.method !== 'GET') return;

  let url;
  try { url = new URL(req.url); } catch (_) { return; }

  // same-origin only — never touch Google Fonts or OpenRouter traffic
  if (url.origin !== self.location.origin) return;

  // never cache the API
  if (url.pathname.startsWith('/api/') || url.pathname === '/api') return;

  // never cache the APK download — multi-MB and only ever fetched once
  if (url.pathname.endsWith('.apk')) return;

  event.respondWith(
    caches.match(req).then((cached) => {
      if (cached) {
        // serve instantly, then quietly refresh the entry for next launch
        event.waitUntil(
          fetch(req)
            .then((fresh) => {
              if (fresh && fresh.ok) {
                return caches.open(CACHE_VERSION).then((c) => c.put(req, fresh.clone()));
              }
              return null;
            })
            .catch(() => null)
        );
        return cached;
      }

      return fetch(req)
        .then((res) => {
          if (res && res.ok && res.type === 'basic') {
            const copy = res.clone();
            caches.open(CACHE_VERSION).then((c) => c.put(req, copy)).catch(() => null);
          }
          return res;
        })
        .catch(() =>
          // offline and not cached: fall back to the shell for navigations
          req.mode === 'navigate' ? caches.match('./index.html') : Response.error()
        );
    })
  );
});
