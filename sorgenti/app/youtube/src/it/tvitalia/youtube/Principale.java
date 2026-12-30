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
        + "function n(x){return Array.isArray(x)?x.length:x?1:0}function on(){return window.__tviAd!==false}"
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
    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout base; private WebView web; private TextView msg; private SharedPreferences mem; private int chi, giri; private boolean errore; private boolean blocca; private TextView nota; private final Runnable zitto = new Runnable() { public void run() { nota.setVisibility(View.GONE); } };
    private View pieno; private WebChromeClient.CustomViewCallback pienoVia;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        mem = getSharedPreferences("yt", MODE_PRIVATE); chi = mem.getInt("chi", 0) % CHI.length; blocca = mem.getBoolean("blocca", true);
        base = new FrameLayout(this); base.setBackgroundColor(Color.BLACK); setContentView(base);
        msg = new TextView(this); msg.setTextColor(0xffdddddd); msg.setTextSize(24); msg.setGravity(Gravity.CENTER); msg.setPadding(96, 96, 96, 96); msg.setText("Apro YouTube\u2026");
        try { crea(); } catch (RuntimeException e) { msg.setText("Su questo box manca il componente Android System WebView. Installalo o aggiornalo e riapri."); }
        base.addView(msg, new FrameLayout.LayoutParams(-1, -1));
        nota = new TextView(this); nota.setTextColor(0xffffffff); nota.setTextSize(18); nota.setBackgroundColor(0xe0202020); nota.setPadding(36, 20, 36, 20); nota.setVisibility(View.GONE);
        FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT); l.setMargins(48, 48, 48, 48); base.addView(nota, l);
    }
    private void aiuta(WebView w) { w.evaluateJavascript("window.__tviAd=" + blocca + ";" + AIUTO + ";" + BLOCCO, null); }
    private void annota(String t) { nota.setText(t); nota.setVisibility(View.VISIBLE); nota.bringToFront(); h.removeCallbacks(zitto); h.postDelayed(zitto, 8000); }
    /** "video|quanti spazi|1 acceso 0 spento" oppure "passata". */
    static String frase(String t) {
        String[] q = t.split("\\|"); if (q[0].equals("passata")) return "Pubblicit\u00e0 passata: qui il blocco non ha funzionato";
        int n; try { n = Integer.parseInt(q[1]); } catch (RuntimeException e) { return null; }
        String quanti = n == 1 ? "1 spazio pubblicitario" : n + " spazi pubblicitari";
        if (q[2].equals("1")) return n == 0 ? "Blocco acceso: questo video non aveva pubblicit\u00e0" : "Blocco acceso, tolti: " + quanti;
        return n == 0 ? "Blocco spento: questo video non ha pubblicit\u00e0" : "Blocco spento: questo video ha " + quanti;
    }
    private void cambiaBlocco() { blocca = !blocca; mem.edit().putBoolean("blocca", blocca).apply(); web.evaluateJavascript("window.__tviAd=" + blocca, null); annota(blocca ? "Blocco pubblicit\u00e0 acceso. Vale dal prossimo video" : "Blocco pubblicit\u00e0 spento. Vale dal prossimo video"); }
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
            @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage m) { String t = m.message(); if (t == null || !t.startsWith("TVI|")) return true; if (t.equals("TVI|passata") && !blocca) return true; t = frase(t.substring(4)); if (t != null) annota(t); return true; }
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
        if (p != null && p.startsWith("/tv")) { msg.setVisibility(View.GONE); mem.edit().putInt("chi", chi).apply(); return; }
        if (++giri >= CHI.length) { msg.setVisibility(View.GONE); return; }
        chi = (chi + 1) % CHI.length; web.getSettings().setUserAgentString(CHI[chi]); web.loadUrl(CASA);
    }
    private void manda(int azione, int k) { web.dispatchKeyEvent(new KeyEvent(azione, k)); }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (web == null) return super.dispatchKeyEvent(e);
        int k = e.getKeyCode(), a = e.getAction();
        if (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_NUMPAD_ENTER) { manda(a, KeyEvent.KEYCODE_ENTER); return true; }
        // tasto Menu, oppure freccia Su tenuta premuta: accende o spegne il blocco della pubblicita'
        if (k == KeyEvent.KEYCODE_MENU) { if (a == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) cambiaBlocco(); return true; }
        if (k == KeyEvent.KEYCODE_DPAD_UP && a == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 20) { cambiaBlocco(); return true; }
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
