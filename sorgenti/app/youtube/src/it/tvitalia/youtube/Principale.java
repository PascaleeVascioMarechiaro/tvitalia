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
    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout base; private WebView web; private TextView msg; private SharedPreferences mem; private int chi, giri; private boolean errore; private long indietro;
    private View pieno; private WebChromeClient.CustomViewCallback pienoVia;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        mem = getSharedPreferences("yt", MODE_PRIVATE); chi = mem.getInt("chi", 0) % CHI.length;
        base = new FrameLayout(this); base.setBackgroundColor(Color.BLACK); setContentView(base);
        msg = new TextView(this); msg.setTextColor(0xffdddddd); msg.setTextSize(24); msg.setGravity(Gravity.CENTER); msg.setPadding(96, 96, 96, 96); msg.setText("Apro YouTube\u2026");
        try { crea(); } catch (RuntimeException e) { msg.setText("Su questo box manca il componente Android System WebView. Installalo o aggiornalo e riapri."); }
        base.addView(msg, new FrameLayout.LayoutParams(-1, -1));
    }
    @SuppressLint("SetJavaScriptEnabled") private void crea() {
        web = new WebView(this); web.setBackgroundColor(Color.BLACK); WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true); s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setUserAgentString(CHI[chi]);
        web.setVerticalScrollBarEnabled(false); web.setHorizontalScrollBarEnabled(false);
        CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView w, String u, Bitmap f) { errore = false; w.evaluateJavascript(AIUTO, null); }
            @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) { return !buono(r.getUrl().getHost()); }
            @Override public void onReceivedError(WebView w, WebResourceRequest r, WebResourceError e) { if (r.isForMainFrame()) { errore = true; di("Manca internet. Riprovo tra poco\u2026"); h.postDelayed(new Runnable() { public void run() { if (web != null && errore) web.loadUrl(CASA); } }, 6000); } }
            @Override public void onPageFinished(WebView w, String u) { w.evaluateJavascript(AIUTO, null); if (!errore) controlla(u); }
            @Override public boolean onRenderProcessGone(WebView w, RenderProcessGoneDetail d) { base.removeView(web); web.destroy(); web = null; recreate(); return true; }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView w, int n) { w.evaluateJavascript(AIUTO, null); }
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
