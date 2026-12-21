// Guarda la app y los regalos ya abiertos para verlos sin conexión.
const SHELL='shell-v2', DATA='data-v1';
self.addEventListener('install',e=>{e.waitUntil(caches.open(SHELL).then(c=>c.addAll(['./','index.html','icon.svg','manifest.webmanifest'].map(x=>new Request(x,{cache:'reload'}))).catch(()=>{})));self.skipWaiting()});
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k.startsWith('shell-')&&k!==SHELL).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
  const u=new URL(e.request.url);
  if(e.request.method!=='GET'||u.origin!==location.origin)return;
  const isData=u.pathname.includes('/data/')&&!u.pathname.endsWith('manifest.json');
  if(isData){ // archivos cifrados: nunca cambian de contenido, primero caché
    e.respondWith(caches.open(DATA).then(async c=>{const hit=await c.match(e.request);if(hit)return hit;const r=await fetch(e.request);if(r.ok)c.put(e.request,r.clone());return r}));
    return;
  }
  // app y manifest: primero red, si no hay conexión usa la copia guardada
  e.respondWith(fetch(e.request,{cache:'no-cache'}).then(r=>{if(r.ok&&!u.pathname.endsWith('manifest.json')){const cl=r.clone();caches.open(SHELL).then(c=>c.put(e.request,cl))}return r}).catch(()=>caches.match(e.request).then(h=>h||caches.match('index.html'))));
});
