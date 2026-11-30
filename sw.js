// COPD GOLD app: offline support for the installed app.
// Pages are fetched from the network first (so updates arrive at once) and fall back to the cached copy when offline.
// version.json is never cached. Patient data is not here: it stays in the browser's own storage.
const CACHE = 'copd-site-v1';
const SHELL = ['/', '/manifest.webmanifest', '/icons/icon-192.png', '/icons/icon-512.png', '/icons/maskable-512.png', '/icons/apple-touch-icon.png', '/icons/favicon-32.png'];
self.addEventListener('install', (e) => { e.waitUntil(caches.open(CACHE).then((c) => c.addAll(SHELL)).then(() => self.skipWaiting())); });
self.addEventListener('activate', (e) => { e.waitUntil(caches.keys().then((ks) => Promise.all(ks.filter((k) => k !== CACHE).map((k) => caches.delete(k)))).then(() => self.clients.claim())); });
self.addEventListener('fetch', (e) => {
  const req = e.request; const u = new URL(req.url);
  if (req.method !== 'GET' || u.origin !== location.origin || u.pathname === '/version.json') return;
  const page = req.mode === 'navigate' || u.pathname === '/' || u.pathname === '/index.html';
  if (page) {
    e.respondWith(fetch(req, { cache: 'no-store' }).then((r) => { if (r.ok) { const c = r.clone(); caches.open(CACHE).then((ch) => ch.put('/', c)); } return r; }).catch(() => caches.match('/')));
    return;
  }
  e.respondWith(caches.match(req).then((m) => m || fetch(req).then((r) => { if (r.ok) { const c = r.clone(); caches.open(CACHE).then((ch) => ch.put(req, c)); } return r; })));
});
