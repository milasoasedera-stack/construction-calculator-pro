const CACHE_NAME = "construction-Calculator-pro-v1.18_Stable";

const ASSETS = [
  "./",
  "./index.html",
  "./style.css",
  "./app.js",
  "./manifest.json",
  "./assets/guide/01-ecran.webp",
  "./assets/guide/03-pieds-pouces.webp",
  "./assets/guide/04-fractions.webp",
  "./assets/guide/06-volume.webp",
  "./assets/guide/08-conversion.webp",
  "./assets/guide/12-toiture.webp",
  "./assets/guide/14-escalier.webp",
  "./icons/icon-192.png",
  "./icons/icon-512.png"
];

// Installation

self.addEventListener("install", (event) => {

  event.waitUntil(

    caches.open(CACHE_NAME)
      .then((cache) => cache.addAll(ASSETS))

  );

  self.skipWaiting();

});

// Activation

self.addEventListener("activate", (event) => {

  event.waitUntil(

    caches.keys().then((keys) => {

      return Promise.all(

        keys.map((key) => {

          if (key !== CACHE_NAME) {

            return caches.delete(key);

          }

        })

      );

    })

  );

  self.clients.claim();

});

// Requêtes

self.addEventListener("fetch", (event) => {

  if (
    event.request.method !== "GET"
  ) {
    return;
  }

  event.respondWith(

    caches.match(event.request)

      .then((cachedResponse) => {

        if (cachedResponse) {

          return cachedResponse;

        }

        return fetch(event.request)

          .then((networkResponse) => {

            const responseClone =
              networkResponse.clone();

            caches.open(CACHE_NAME)

              .then((cache) => {

                cache.put(
                  event.request,
                  responseClone
                );

              });

            return networkResponse;

          })

          .catch(() => {

            if (
              event.request.destination === "document"
            ) {

              return caches.match(
                "./index.html"
              );

            }

          });

      })

  );

});