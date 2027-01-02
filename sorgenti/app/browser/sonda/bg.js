const port = browser.runtime.connectNative("app");
const F = {urls: ["<all_urls>"]};
const base = d => ({url: String(d.url).slice(0, 400), type: d.type, origin: d.originUrl || d.documentUrl || "", tab: d.tabId});
const manda = (d, t, altro) => port.postMessage(Object.assign({t}, base(d), altro || {}));
// solo quello che serve al numero sullo scudo: raccontare ogni richiesta costava fatica al box proprio mentre il video scaricava
browser.webRequest.onBeforeRequest.addListener(d => manda(d, "req"), {urls: ["<all_urls>"], types: ["main_frame"]});
browser.webRequest.onErrorOccurred.addListener(d => manda(d, "err", {error: d.error}), F);
browser.webRequest.onBeforeRedirect.addListener(d => { if (/^(moz-extension|data):/.test(d.redirectUrl)) manda(d, "sub"); }, F);
browser.runtime.onMessage.addListener((m, s) => { port.postMessage(Object.assign(m, {tab: s.tab ? s.tab.id : -1, attiva: !!(s.tab && s.tab.active)})); });
// la colonna Adblock del foglio: i siti dove uBlock deve stare fermo. uBlock puo' non essere ancora pronto: si riprova
let senza = null, prove = 0, attesa = 0;
const passa = () => { clearTimeout(attesa); if (!senza) return; browser.runtime.sendMessage("uBlock0@raymondhill.net", {senza}).then(r => { if (r !== true) throw 0; }).catch(() => { if (prove++ < 40) attesa = setTimeout(passa, 3000); }); };
port.onMessage.addListener(m => { if (m && Array.isArray(m.senza)) { senza = m.senza; prove = 0; passa(); } });
