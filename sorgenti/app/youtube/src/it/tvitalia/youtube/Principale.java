package it.tvitalia.youtube;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

/** YouTube nella sua versione per televisori (youtube.com/tv), fatta per il telecomando. */
public class Principale extends Activity {
    static final String CASA = "https://www.youtube.com/tv";
    /** YouTube da' la versione TV solo a chi si presenta come un televisore o una console. Se una non passa, si prova la successiva. */
    static final String[] CHI = {
        "Mozilla/5.0 (PS4; Leanback Shell) Gecko/20100101 Firefox/65.0 LeanbackShell/01.00.01.75 Sony PS4/ (PS4, , no, CH)",
        "Mozilla/5.0 (SMART-TV; Linux; Tizen 5.0) AppleWebKit/537.36 (KHTML, like Gecko) SamsungBrowser/2.2 Chrome/108.0.0.0 TV Safari/537.36",
        "Mozilla/5.0 (Web0S; Linux/SmartTV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/87.0.4280.88 WebAppManager Safari/537.36"};
    /** Pagina larga 1920 come una TV Full HD, e solo H.264: e' il formato che ogni box decodifica con la sua parte video. */
    static final String AIUTO = "(function(){if(window.__tvi)return;window.__tvi=1;"
        + "var no=function(t){return /vp0?9|vp8|av01|av1/i.test(String(t||''))};"
        + "if(window.MediaSource){var f=MediaSource.isTypeSupported.bind(MediaSource);MediaSource.isTypeSupported=function(t){return !no(t)&&f(t)}}"
        + "var c=HTMLMediaElement.prototype.canPlayType;HTMLMediaElement.prototype.canPlayType=function(t){return no(t)?'':c.call(this,t)};"
        + "try{var m=navigator.mediaCapabilities,d=m&&m.decodingInfo.bind(m);if(d)m.decodingInfo=function(x){return x&&x.video&&no(x.video.contentType)?Promise.resolve({supported:false,smooth:false,powerEfficient:false}):d(x)}}catch(e){}"
        + "var v=function(){var h=document.head;if(!h)return;var l=document.querySelectorAll('meta[name=viewport]'),i;for(i=0;i<l.length;i++)if(l[i].content!=='width=1920')l[i].content='width=1920';if(!l.length){var n=document.createElement('meta');n.name='viewport';n.content='width=1920';h.appendChild(n)}};"
        + "v();document.addEventListener('DOMContentLoaded',v);window.addEventListener('load',v)})()";
    /** Blocco della pubblicita', come fanno uBlock e le app YouTube libere per TV: dalle risposte di YouTube si tolgono gli spazi pubblicitari prima che la pagina li legga.
        Conta anche quanti ce n'erano e lo dice all'apertura di ogni video ("TVI|..." nella console), acceso o spento che sia: serve a provare i propri video. */
    static final String BLOCCO = "(function(){if(window.__tviB)return;window.__tviB=1;var V={},ora='',vista=0;"
        + "function n(x){return Array.isArray(x)?x.length:x?1:0}function on(){return !(window.__tviOp&&!window.__tviOp.ad)}"
        + "function via(l){return Array.isArray(l)?l.filter(function(e){return!(e&&(e.adSlotRenderer||e.tvMastheadRenderer))}):l}"
        + "function sez(l){if(!l||!Array.isArray(l.contents))return;l.contents=via(l.contents);l.contents.forEach(function(e){var o=e&&e.shelfRenderer&&e.shelfRenderer.content&&e.shelfRenderer.content.horizontalListRenderer;if(o&&o.items)o.items=via(o.items)})}"
        + "function pulisci(r){try{if(!r||typeof r!=='object'||Array.isArray(r))return r;"
        + "if(r.playerResponse&&typeof r.playerResponse==='object')pulisci(r.playerResponse);"
        + "if(r.videoDetails&&r.videoDetails.videoId)V[r.videoDetails.videoId]=Math.max(n(r.adPlacements),n(r.adSlots),n(r.playerAds));"
        + "if(!on())return r;if(r.adPlacements)delete r.adPlacements;if(r.adSlots)delete r.adSlots;if(r.playerAds)delete r.playerAds;"
        + "if(Array.isArray(r.entries))r.entries=r.entries.filter(function(e){var c=e&&e.command&&e.command.reelWatchEndpoint;return!(c&&c.adClientParams&&c.adClientParams.isAd)});"
        + "var c=r.contents,t=c&&c.tvBrowseRenderer&&c.tvBrowseRenderer.content&&c.tvBrowseRenderer.content.tvSurfaceContentRenderer;if(t&&t.content)sez(t.content.sectionListRenderer);if(c)sez(c.sectionListRenderer);"
        + "if(r.continuationContents)sez(r.continuationContents.sectionListContinuation)}catch(e){}return r}"
        + "var p=JSON.parse;JSON.parse=function(){return pulisci(p.apply(this,arguments))};"
        + "if(window.Response){var j=Response.prototype.json;Response.prototype.json=function(){return j.apply(this,arguments).then(pulisci)}}"
        + "setInterval(function(){var m=/[?&]v=([\\w-]{6,})/.exec(location.hash),v=m?m[1]:'';if(v!==ora){if(!v){ora='';vista=0}else if(V[v]!==undefined){ora=v;vista=0;console.log('TVI|video|'+V[v]+'|'+(on()?1:0))}}"
        + "if(v&&!vista&&document.querySelector('.ad-showing,.ad-interrupting')){vista=1;console.log('TVI|passata')}},700)})()";
    /** Sponsor registrati dentro ai video: i punti da saltare li segnala chi usa SponsorBlock (dati di sponsor.ajay.app). Li chiede l'app, qui arrivano in __tviSp.
        Ogni pezzo si salta una volta sola: chi torna indietro lo puo' vedere. */
    static final String SPONSOR = "(function(){if(window.__tviC)return;window.__tviC=1;var ora='';"
        + "setInterval(function(){var m=/[?&]v=([\\w-]{6,})/.exec(location.hash),v=m?m[1]:'',S,q,t,i,x;if(v!==ora){ora=v;window.__tviSp=null;if(v)console.log('TVI|cerca|'+v)}"
        + "var O=window.__tviOp||{sponsor:1};S=window.__tviSp;if(!v||!S||S.v!==v||document.querySelector('.ad-showing,.ad-interrupting'))return;"
        + "q=document.querySelector('video');if(!q||q.paused||q.seeking||!(q.duration>0))return;t=q.currentTime;"
        + "for(i=0;i<S.l.length;i++){x=S.l[i];if(t<.5)x[3]=0;if(x[3]||!O[x[4]]||x[2]&&Math.abs(x[2]-q.duration)>5)continue;"
        + "if(t>=x[0]-.1&&t<x[1]-.5){x[3]=1;window.__tviRi=t;q.currentTime=Math.min(x[1],q.duration-.3);console.log('TVI|salto|'+x[4]+'|'+Math.round(x[1]-t));return}}},250)})()";
    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout base; private WebView web; private TextView msg; private SharedPreferences mem; private int chi, giri; private boolean errore; private TextView nota; private long salto;
    /** Le voci della schermata Opzioni: chiave, nome, spiegazione, accesa all'inizio. */
    static final String[][] VOCI = {
        {"ad", "Blocca la pubblicit\u00e0 di YouTube", "Vale dal prossimo video", "1"},
        {"sponsor", "Salta gli sponsor dentro ai video", "Quelli segnalati su SponsorBlock", "1"},
        {"sigle", "Salta sigle iniziali e finali", "", ""},
        {"iscriviti", "Salta \u00abiscriviti al canale\u00bb e simili", "", ""},
        {"promo", "Salta l\u2019autopromozione", "Prodotti e canali di chi ha fatto il video", ""}};
    private final boolean[] op = new boolean[VOCI.length]; private android.widget.LinearLayout opz; private int riga, muto = -1; private final Runnable zitto = new Runnable() { public void run() { nota.setVisibility(View.GONE); } };
    private View pieno; private WebChromeClient.CustomViewCallback pienoVia;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        mem = getSharedPreferences("yt", MODE_PRIVATE); chi = mem.getInt("chi", 0) % CHI.length; for (int i = 0; i < op.length; i++) op[i] = mem.getBoolean("op." + VOCI[i][0], !VOCI[i][3].isEmpty());
        base = new FrameLayout(this); base.setBackgroundColor(Color.BLACK); setContentView(base);
        msg = new TextView(this); msg.setTextColor(0xffdddddd); msg.setTextSize(24); msg.setGravity(Gravity.CENTER); msg.setPadding(96, 96, 96, 96); msg.setText("Apro YouTube\u2026");
        try { crea(); } catch (RuntimeException e) { msg.setText("Su questo box manca il componente Android System WebView. Installalo o aggiornalo e riapri."); }
        base.addView(msg, new FrameLayout.LayoutParams(-1, -1));
        nota = new TextView(this); nota.setTextColor(0xffffffff); nota.setTextSize(18); nota.setBackgroundColor(0xe0202020); nota.setPadding(36, 20, 36, 20); nota.setVisibility(View.GONE);
        FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT); l.setMargins(48, 48, 48, 48); base.addView(nota, l);
    }
    private String opJs() { StringBuilder t = new StringBuilder("window.__tviOp={"); for (int i = 0; i < op.length; i++) t.append(i > 0 ? "," : "").append(VOCI[i][0]).append(':').append(op[i] ? 1 : 0); return t.append("};").toString(); }
    /** La schermata Opzioni: su e giu' scelgono, OK accende o spegne, Indietro chiude. */
    private void apriOpz() {
        if (opz != null) return; riga = 0; nota.setVisibility(View.GONE);
        opz = new android.widget.LinearLayout(this); opz.setOrientation(android.widget.LinearLayout.VERTICAL); opz.setGravity(Gravity.CENTER_VERTICAL); opz.setBackgroundColor(0xf2101010);
        float d = getResources().getDisplayMetrics().density; opz.setPadding((int) (72 * d), (int) (24 * d), (int) (72 * d), (int) (24 * d));
        base.addView(opz, new FrameLayout.LayoutParams(-1, -1)); disOpz();
    }
    private void scritta(String t, int c, float g, int sf) { TextView x = new TextView(this); x.setText(t); x.setTextColor(c); x.setTextSize(g); float d = getResources().getDisplayMetrics().density; x.setPadding((int) (18 * d), (int) (9 * d), (int) (18 * d), (int) (9 * d)); if (sf != 0) x.setBackgroundColor(sf); opz.addView(x, new android.widget.LinearLayout.LayoutParams(-1, -2)); }
    private void disOpz() {
        opz.removeAllViews(); scritta("Opzioni", 0xffffffff, 28, 0);
        for (int i = 0; i < op.length; i++) scritta((op[i] ? "\u2611  " : "\u2610  ") + VOCI[i][1] + (VOCI[i][2].isEmpty() ? "" : "  \u00b7  " + VOCI[i][2]), i == riga ? 0xff101010 : 0xffdddddd, 19, i == riga ? 0xffffffff : 0);
        scritta("OK accende o spegne. Indietro chiude. Per riaprirle: tasto Menu, oppure tieni premuta la freccia Su.", 0xff999999, 15, 0);
    }
    private void tastoOpz(int k) {
        if (k == KeyEvent.KEYCODE_DPAD_UP) riga = Math.max(0, riga - 1); else if (k == KeyEvent.KEYCODE_DPAD_DOWN) riga = Math.min(op.length - 1, riga + 1);
        else if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_NUMPAD_ENTER) { op[riga] = !op[riga]; mem.edit().putBoolean("op." + VOCI[riga][0], op[riga]).apply(); if (web != null) web.evaluateJavascript(opJs(), null); }
        else if (k == KeyEvent.KEYCODE_BACK || k == KeyEvent.KEYCODE_MENU) { base.removeView(opz); opz = null; if (web != null) web.requestFocus(); return; } else return;
        disOpz();
    }
    private void aiuta(WebView w) { w.evaluateJavascript(opJs() + AIUTO + ";" + BLOCCO + ";" + SPONSOR, null); }
    private String cerco = "", detto = "", delVideo = "";
    static String voce(String c) { return c.equals("sponsor") ? "sponsor" : c.equals("intro") || c.equals("outro") ? "sigle" : c.equals("interaction") ? "iscriviti" : c.equals("selfpromo") ? "promo" : ""; }
    private boolean accesa(String k) { for (int i = 0; i < op.length; i++) if (VOCI[i][0].equals(k)) return op[i]; return false; }
    /** I punti si chiedono con le prime 4 cifre dell'impronta del video: SponsorBlock non viene a sapere quale video si guarda. */
    static String impronta(String v) throws Exception { byte[] b = java.security.MessageDigest.getInstance("SHA-256").digest(v.getBytes("UTF-8")); return String.format("%02x%02x", b[0], b[1]); }
    /** Dalla risposta di SponsorBlock alla lista [inizio, fine, durata, 0, voce] del solo video che interessa. */
    static org.json.JSONArray punti(String testo, String v) throws org.json.JSONException {
        org.json.JSONArray t = new org.json.JSONArray(testo), l = new org.json.JSONArray();
        for (int i = 0; i < t.length(); i++) { org.json.JSONObject x = t.getJSONObject(i); if (!v.equals(x.optString("videoID"))) continue; org.json.JSONArray g = x.getJSONArray("segments");
            for (int k = 0; k < g.length(); k++) { org.json.JSONObject y = g.getJSONObject(k); org.json.JSONArray z = y.getJSONArray("segment"); if (voce(y.optString("category")).isEmpty() || !"skip".equals(y.optString("actionType", "skip")) || z.getDouble(1) - z.getDouble(0) < 1) continue; l.put(new org.json.JSONArray().put(z.getDouble(0)).put(z.getDouble(1)).put(y.optDouble("videoDuration", 0)).put(0).put(voce(y.optString("category")))); } }
        return l;
    }
    private void sponsor(final String v) {
        cerco = v; detto = delVideo = "";
        new Thread() { public void run() {
            String t = null; java.net.HttpURLConnection c = null;
            try {
                c = (java.net.HttpURLConnection) new java.net.URL("https://sponsor.ajay.app/api/skipSegments/" + impronta(v) + "?category=sponsor&category=selfpromo&category=interaction&category=intro&category=outro&actionType=skip").openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(8000);
                int e = c.getResponseCode(); if (e == 404) t = "[]"; else if (e == 200) { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; try (java.io.InputStream i = c.getInputStream()) { while ((n = i.read(b)) > 0 && o.size() < 4000000) o.write(b, 0, n); } t = o.toString("UTF-8"); }
            } catch (Exception e) { /* senza risposta il video va avanti normale */ } finally { if (c != null) c.disconnect(); }
            final String r = t; h.post(new Runnable() { public void run() { trovati(v, r); } });
        } }.start();
    }
    void trovati(String v, String r) {
        if (web == null || !v.equals(cerco)) return; int n = -1;
        if (r != null) try { org.json.JSONArray l = punti(r, v); n = 0; for (int i = 0; i < l.length(); i++) if (accesa(l.getJSONArray(i).getString(4))) n++; if (l.length() > 0) web.evaluateJavascript("window.__tviSp={v:" + org.json.JSONObject.quote(v) + ",l:" + l + "}", null); } catch (org.json.JSONException e) { n = -1; }
        boolean una = false; for (int i = 1; i < op.length; i++) una |= op[i]; if (!una) return;
        detto = n < 0 ? "Parti da saltare: SponsorBlock non risponde" : n == 0 ? "Parti da saltare: nessuna segnalata su SponsorBlock tra quelle scelte" : "Parti da saltare: " + n + " (SponsorBlock)";
        annota(delVideo.isEmpty() ? detto : delVideo + "\n" + detto);
    }
    private void annota(String t) { nota.setText(t); nota.setVisibility(View.VISIBLE); nota.bringToFront(); h.removeCallbacks(zitto); h.postDelayed(zitto, 8000); }
    /** "video|quanti spazi|1 acceso 0 spento" oppure "passata". */
    static String frase(String t) {
        String[] q = t.split("\\|"); if (q[0].equals("passata")) return "Pubblicit\u00e0 passata: qui il blocco non ha funzionato";
        int n; try { n = Integer.parseInt(q[1]); } catch (RuntimeException e) { return null; }
        String quanti = n == 1 ? "1 spazio pubblicitario" : n + " spazi pubblicitari";
        if (q[2].equals("1")) return n == 0 ? "Blocco acceso: questo video non aveva pubblicit\u00e0" : "Blocco acceso, tolti: " + quanti;
        return n == 0 ? "Blocco spento: questo video non ha pubblicit\u00e0" : "Blocco spento: questo video ha " + quanti;
    }
    @SuppressLint("SetJavaScriptEnabled") private void crea() {
        web = new WebView(this); web.setBackgroundColor(Color.BLACK); WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true); s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setUserAgentString(CHI[chi]);
        web.setVerticalScrollBarEnabled(false); web.setHorizontalScrollBarEnabled(false);
        CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView w, String u, Bitmap f) { errore = false; aiuta(w); }
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) { return !buono(r.getUrl().getHost()); }
            @Override public void onReceivedError(WebView w, WebResourceRequest r, WebResourceError e) { if (r.isForMainFrame()) { errore = true; di("Manca internet. Riprovo tra poco\u2026"); h.postDelayed(new Runnable() { public void run() { if (web != null && errore) web.loadUrl(CASA); } }, 6000); } }
            @Override public void onPageFinished(WebView w, String u) { aiuta(w); if (!errore) controlla(u); }
            @Override public boolean onRenderProcessGone(WebView w, RenderProcessGoneDetail d) { base.removeView(web); web.destroy(); web = null; recreate(); return true; }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView w, int n) { aiuta(w); }
            @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage m) { String t = m.message(); if (t == null || !t.startsWith("TVI|")) return true; if (t.equals("TVI|passata") && !op[0]) return true; if (t.startsWith("TVI|cerca|")) { sponsor(t.substring(10)); return true; } if (t.startsWith("TVI|salto|")) { String[] q = t.split("\\|"); salto = android.os.SystemClock.uptimeMillis(); annota((q[2].equals("sponsor") ? "Saltato uno sponsor" : q[2].equals("sigle") ? "Saltata la sigla" : q[2].equals("promo") ? "Saltata l\u2019autopromozione" : "Saltato un invito a iscriversi") + ", " + q[3] + " secondi\nFreccia sinistra: torna indietro"); return true; } t = frase(t.substring(4)); if (t != null) { delVideo = t; annota(detto.isEmpty() ? t : t + "\n" + detto); } return true; }
            @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888); }
            @Override public void onCloseWindow(WebView w) { finish(); }
            @Override public void onShowCustomView(View v, CustomViewCallback c) { if (pieno != null) { c.onCustomViewHidden(); return; } pieno = v; pienoVia = c; base.addView(v, new FrameLayout.LayoutParams(-1, -1)); }
            @Override public void onHideCustomView() { if (pieno != null) { base.removeView(pieno); pieno = null; pienoVia.onCustomViewHidden(); web.requestFocus(); } }
        });
        base.addView(web, 0, new FrameLayout.LayoutParams(-1, -1)); web.requestFocus(); web.loadUrl(CASA);
    }
    private static boolean buono(String x) { return x != null && (x.equals("youtube.com") || x.endsWith(".youtube.com") || x.endsWith(".google.com") || x.equals("google.com") || x.equals("accounts.youtube.com")); }
    private void di(String t) { msg.setText(t); msg.setVisibility(View.VISIBLE); }
    /** Se YouTube ci ha mandati alla pagina normale, si riprova presentandosi in un altro modo. */
    private void controlla(String u) {
        String p = android.net.Uri.parse(u).getPath();
        if (p != null && p.startsWith("/tv")) { if (msg.getVisibility() == View.VISIBLE) { if (!mem.getBoolean("viste", false)) { mem.edit().putBoolean("viste", true).apply(); apriOpz(); } else annota("Opzioni: tasto Menu, oppure tieni premuta la freccia Su"); } msg.setVisibility(View.GONE); mem.edit().putInt("chi", chi).apply(); return; }
        if (++giri >= CHI.length) { msg.setVisibility(View.GONE); return; }
        chi = (chi + 1) % CHI.length; web.getSettings().setUserAgentString(CHI[chi]); web.loadUrl(CASA);
    }
    private void manda(int azione, int k) { web.dispatchKeyEvent(new KeyEvent(azione, k)); }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(), a = e.getAction();
        // il tasto che ha aperto o chiuso le opzioni non deve arrivare a YouTube quando si alza
        if (muto == k) { if (a == KeyEvent.ACTION_UP) muto = -1; return true; }
        if (opz != null) { if (a == KeyEvent.ACTION_DOWN && (e.getRepeatCount() == 0 || k == KeyEvent.KEYCODE_DPAD_DOWN)) { tastoOpz(k); if (opz == null) muto = k; } return k != KeyEvent.KEYCODE_VOLUME_UP && k != KeyEvent.KEYCODE_VOLUME_DOWN || super.dispatchKeyEvent(e); }
        if (web == null) return super.dispatchKeyEvent(e);
        if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_NUMPAD_ENTER) { manda(a, KeyEvent.KEYCODE_ENTER); return true; }
        // dopo un salto, per 8 secondi, sinistra riporta dove si era
        if (k == KeyEvent.KEYCODE_DPAD_LEFT && salto > 0 && android.os.SystemClock.uptimeMillis() - salto < 8000) { if (a == KeyEvent.ACTION_UP) { salto = 0; nota.setVisibility(View.GONE); } else if (e.getRepeatCount() == 0) web.evaluateJavascript("(function(){var q=document.querySelector('video');if(q&&window.__tviRi>=0)q.currentTime=window.__tviRi})()", null); return true; }
        // tasto Menu, oppure freccia Su tenuta premuta: apre le opzioni
        if (k == KeyEvent.KEYCODE_MENU || k == KeyEvent.KEYCODE_SETTINGS || k == KeyEvent.KEYCODE_INFO || k == KeyEvent.KEYCODE_PROG_YELLOW) { if (a == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) apriOpz(); muto = k; return true; }
        if (k == KeyEvent.KEYCODE_DPAD_UP && a == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 20) { manda(KeyEvent.ACTION_UP, k); apriOpz(); muto = k; return true; }
        if (k == KeyEvent.KEYCODE_BACK) {
            // Indietro torna indietro dentro YouTube; tenuto premuto, o due volte di fila sulla schermata d'errore, esce
            if (a == KeyEvent.ACTION_DOWN && (e.getRepeatCount() == 8 || msg.getVisibility() == View.VISIBLE)) { finish(); return true; }
            if (e.getRepeatCount() == 0) manda(a, KeyEvent.KEYCODE_ESCAPE);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }
    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); CookieManager.getInstance().flush(); }
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); if (web != null) { base.removeView(web); web.destroy(); web = null; } super.onDestroy(); }
}
