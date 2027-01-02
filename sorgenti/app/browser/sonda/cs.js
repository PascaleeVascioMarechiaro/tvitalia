// Come va la pagina, detto di rado e senza costringere il sito a ricalcolarsi: prima lo si chiedeva ogni secondo e mezzo, e i video andavano a scatti.
(() => {
  const errs = [], top = window === window.top; let testo = 0, mis = null;
  addEventListener("error", e => { if (e.message && errs.length < 20) errs.push(String(e.message).slice(0, 200)); }, true);
  const invia = m => { try { browser.runtime.sendMessage(m); } catch (e) {} };
  const giro = () => {
    const l = [...document.querySelectorAll("video")]; if (!top && !l.length) return;
    invia({t: "stato", url: location.href, top, video: l.map(x => ({stato: x.error ? "errore" : (!x.paused && x.currentTime > 0 && x.readyState > 2) ? "va" : (x.readyState > 1 ? "pronto" : "vuoto")})), errori: errs, pronta: document.readyState === "complete", testo, avviso: ""});
    // immagini al secondo del video che sta andando: le dirette a 25 o 50 vogliono la TV a 50 Hz
    const v = l.find(x => !x.paused && !x.ended && x.readyState > 2 && x.videoWidth >= 300), q = v && v.getVideoPlaybackQuality && v.getVideoPlaybackQuality(), t = performance.now();
    if (!q) { mis = null; return; }
    if (mis && mis.v === v && q.totalVideoFrames > mis.n) invia({t: "fps", url: location.href, fps: (q.totalVideoFrames - mis.n) * 1000 / (t - mis.t) / (v.playbackRate || 1)});
    mis = {v, n: q.totalVideoFrames, t};
  };
  addEventListener("load", () => setTimeout(() => { testo = top && document.body ? document.body.textContent.trim().length : 0; giro(); }, 2500));
  setInterval(giro, 8000);
})();
// Spotify: una canzone parte col doppio clic, e col telecomando non si puo' fare. OK sulla riga vale come doppio clic; i tasti e i link dentro la riga restano com'erano.
if (location.hostname === "open.spotify.com") addEventListener("click", e => {
  if (e.mozInputSource !== 5 || !e.target || !e.target.closest) return; // 5 = tocco: e' cosi' che arriva OK
  const riga = e.target.closest('[data-testid="tracklist-row"]');
  if (!riga || e.target.closest('button, a, input, [role="button"], [role="link"]')) return;
  setTimeout(() => e.target.dispatchEvent(new MouseEvent("dblclick", {bubbles: true, cancelable: true, composed: true, detail: 2, clientX: e.clientX, clientY: e.clientY})), 0);
}, true);
