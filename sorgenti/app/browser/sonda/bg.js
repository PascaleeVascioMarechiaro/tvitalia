const port = browser.runtime.connectNative("app");
const F = {urls: ["<all_urls>"]};
const base = d => ({url: String(d.url).slice(0, 400), type: d.type, origin: d.originUrl || d.documentUrl || "", tab: d.tabId});
const manda = (d, t, altro) => port.postMessage(Object.assign({t}, base(d), altro || {}));
browser.webRequest.onBeforeRequest.addListener(d => manda(d, "req"), F);
browser.webRequest.onErrorOccurred.addListener(d => manda(d, "err", {error: d.error}), F);
browser.webRequest.onBeforeRedirect.addListener(d => { if (/^(moz-extension|data):/.test(d.redirectUrl)) manda(d, "sub"); }, F);
browser.runtime.onMessage.addListener((m, s) => { port.postMessage(Object.assign(m, {tab: s.tab ? s.tab.id : -1, attiva: !!(s.tab && s.tab.active)})); });
