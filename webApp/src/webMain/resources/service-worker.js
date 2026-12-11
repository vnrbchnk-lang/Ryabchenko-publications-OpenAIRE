importScripts("./offline-manifest.js");

const cachePrefix = `openaire:${self.registration.scope}:`;
const cacheName = cachePrefix + self.openaireVersion;
const index = new URL("index.html", self.registration.scope).href;
const assets = new Set(self.openaireAssets.map(path => new URL(path, self.registration.scope).href));

self.addEventListener("install", event => {
    event.waitUntil(caches.open(cacheName).then(cache => cache.addAll([...assets])));
});

self.addEventListener("activate", event => {
    event.waitUntil((async () => {
        const keys = await caches.keys();
        await Promise.all(keys.filter(key => key.startsWith(cachePrefix) && key !== cacheName)
            .map(key => caches.delete(key)));
        await self.clients.claim();
    })());
});

self.addEventListener("fetch", event => {
    const request = event.request;
    if (request.method !== "GET") return;
    const url = new URL(request.url);
    const home = new URL(self.registration.scope);
    const rootNavigation = request.mode === "navigate" &&
        url.origin === home.origin && (url.pathname === home.pathname || url.pathname === new URL(index).pathname);
    if (!rootNavigation && !assets.has(url.href)) return;
    const path = rootNavigation ? index : url.href;
    event.respondWith(caches.open(cacheName).then(async cache => (await cache.match(path)) || fetch(request)));
});
