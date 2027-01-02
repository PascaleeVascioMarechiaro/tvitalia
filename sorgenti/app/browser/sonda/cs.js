(() => {
  let errs = [];
  const top = window === window.top;
  addEventListener("error", e => { if (e.message && errs.length < 20) errs.push(String(e.message).slice(0, 200)); }, true);
  const AVV = /ad[\s-]?block|adblocker|ad blocker|blocco (degli )?annunci|blocca(tore)?[- ]?(di |la )?(pubblicit|annunci)|disattiva.{0,40}(pubblicit|annunci|estension)|disable.{0,30}(ad|extension)|whitelist/i;
  const visibile = e => { const r = e.getBoundingClientRect(), s = getComputedStyle(e); return r.width > 40 && r.height > 10 && s.visibility !== "hidden" && s.display !== "none" && +s.opacity > 0.05; };
  const avviso = () => {
    if (!document.body) return "";
    const w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT); let n, i = 0;
    while ((n = w.nextNode()) && i++ < 6000) {
      const t = n.nodeValue.trim(); const p = n.parentElement;
      if (t.length > 5 && p && !/^(SCRIPT|STYLE|NOSCRIPT|TEMPLATE)$/.test(p.tagName) && AVV.test(t) && visibile(p)) return t.slice(0, 160);
    }
    return "";
  };
  const send = () => {
    const v = [...document.querySelectorAll("video")].map(x => ({
      stato: x.error ? "errore" : (!x.paused && x.currentTime > 0 && x.readyState > 2) ? "va" : (x.readyState > 1 ? "pronto" : "vuoto")}));
    if (!top && !v.length) return;
    try {
      browser.runtime.sendMessage({t: "stato", url: location.href, top, video: v, errori: errs, pronta: document.readyState === "complete",
        testo: top && document.body ? document.body.innerText.trim().length : 0, avviso: top ? avviso() : ""});
    } catch (e) {}
  };
  addEventListener("load", () => setTimeout(send, 300));
  setInterval(send, 1500);
})();
// Spotify: una canzone parte col doppio clic, e col telecomando non si puo' fare. OK sulla riga vale come doppio clic; i tasti e i link dentro la riga restano com'erano.
if (location.hostname === "open.spotify.com") addEventListener("click", e => {
  if (e.mozInputSource !== 5 || !e.target || !e.target.closest) return; // 5 = tocco: e' cosi' che arriva OK
  const riga = e.target.closest('[data-testid="tracklist-row"]');
  if (!riga || e.target.closest('button, a, input, [role="button"], [role="link"]')) return;
  setTimeout(() => e.target.dispatchEvent(new MouseEvent("dblclick", {bubbles: true, cancelable: true, composed: true, detail: 2, clientX: e.clientX, clientY: e.clientY})), 0);
}, true);
