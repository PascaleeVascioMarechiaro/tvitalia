package it.tvitalia.siti;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.PixelCopy;
import android.view.PointerIcon;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Il browser dentro TV Italia. Si usa col telecomando: le frecce muovono il puntatore, OK preme, OK tenuto premuto apre la barra, Indietro torna. */
public final class Navigatore extends Activity implements Posta.Ascolto {
    static volatile Navigatore ora;
    private static final String COMPLETO = "it.tvitalia.surfing";
    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout radice; private WebView web; private Punta punta; private HorizontalScrollView barra; private LinearLayout voci; private TextView detto, avviso, titolo;
    private View pieno; private WebChromeClient.CustomViewCallback pienoVia;
    private String nomeSito = "", primaPagina = "", fermato = ""; private volatile String pagina = ""; private volatile boolean adb; private final String gettone = "t" + casuale(), ponte = "p" + casuale();
    private float px, py; private int scelta, passo, rif; private boolean dentroRiquadri, caricata, primo, autoPrimo = true, giuOk, lungo, tentato, tornando; private long avvisoDa; private JSONObject avvisato;
    private String clic = ""; private long clicQuando, paginaQuando; private final Map<String, JSONObject> video = new HashMap<String, JSONObject>(); private final Map<String, Long> videoQuando = new HashMap<String, Long>(); private String videoSu = "";
    private static String casuale() { return Long.toHexString(new SecureRandom().nextLong() >>> 4); }
    private int d(float x) { return Math.round(x * getResources().getDisplayMetrics().widthPixels / 1920f); }

    @Override protected void onCreate(Bundle b) {
        if (!separato) { separato = true; if (Build.VERSION.SDK_INT >= 28) try { WebView.setDataDirectorySuffix("siti"); } catch (IllegalStateException e) { /* gia' in uso */ } }
        vivi++; super.onCreate(b); uscita.eredita(this, getIntent().getIntExtra("modo", 0)); setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        radice = new FrameLayout(this); radice.setBackgroundColor(Color.BLACK); setContentView(radice); tuttoSchermo();
        punta = new Punta(this); radice.addView(punta, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout sotto = new LinearLayout(this); sotto.setOrientation(LinearLayout.VERTICAL); sotto.setVisibility(View.GONE); sotto.setPadding(0, d(90), 0, d(44)); sotto.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[] {0xff0a2a25, 0xf20a2a25, 0x000a2a25}));
        titolo = testo(34, 0xffdcbf82); titolo.setPadding(d(72), 0, d(72), d(18)); titolo.setSingleLine(true); titolo.setEllipsize(TextUtils.TruncateAt.END); sotto.addView(titolo);
        barra = new HorizontalScrollView(this); barra.setHorizontalScrollBarEnabled(false); voci = new LinearLayout(this); voci.setPadding(d(48), 0, d(48), 0); barra.addView(voci); sotto.addView(barra); radice.addView(sotto, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        detto = testo(34, 0xfff3f1e7); detto.setBackground(tondo(0xf00a2a25, 24)); detto.setPadding(d(34), d(20), d(34), d(20)); detto.setVisibility(View.GONE); FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL); l.topMargin = d(50); radice.addView(detto, l);
        avviso = testo(34, 0xfff3f1e7); avviso.setBackground(tondo(0xf50a2a25, 24)); avviso.setPadding(d(34), d(24), d(34), d(24)); avviso.setMaxWidth(d(640)); avviso.setVisibility(View.GONE); l = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.RIGHT); l.topMargin = d(50); l.rightMargin = d(50); radice.addView(avviso, l);
        px = getResources().getDisplayMetrics().widthPixels / 2f; py = getResources().getDisplayMetrics().heightPixels / 2f; Adblock.ora(this); crea(); da(getIntent());
    }
    private TextView testo(int m, int c) { TextView t = new TextView(this); t.setTextColor(c); t.setTextSize(TypedValue.COMPLEX_UNIT_PX, d(m)); return t; }
    private GradientDrawable tondo(int c, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(c); g.setCornerRadius(d(r)); return g; }
    @SuppressWarnings("deprecation") private void tuttoSchermo() { getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY); }
    @Override public void onWindowFocusChanged(boolean si) { super.onWindowFocusChanged(si); if (si) tuttoSchermo(); }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); da(i); }
    private void da(Intent i) { String u = Lista.indirizzo(i.getStringExtra("u")); if (u == null) { finish(); return; } nomeSito = i.getStringExtra("n") == null ? "" : i.getStringExtra("n"); primaPagina = u; tentato = false; autoPrimo = true; if (web == null) crea(); web.clearHistory(); di("Apro " + (nomeSito.isEmpty() ? Lista.host(u) : nomeSito) + "\u2026"); parti(u, SystemClock.uptimeMillis()); }
    /** La pagina aspetta che l'adblock abbia letto le liste, al massimo sei secondi. */
    private void parti(final String u, final long da) { if (Adblock.arriva(this) && Lista.adblock(this, u) && SystemClock.uptimeMillis() - da < 6000) { h.postDelayed(new Runnable() { public void run() { if (web != null && u.equals(primaPagina)) parti(u, da); } }, 120); return; } vai(u); }
    @Override protected void onStart() { super.onStart(); ora = this; Posta.navigatore = this; Posta.avvia(this); Posta.davanti = new Posta.Davanti() { public JSONObject stato() throws JSONException { Navigatore n = ora; return n == null ? null : n.stato(); } }; }
    @Override protected void onResume() { super.onResume(); if (web != null) web.onResume(); }
    @Override protected void onStop() { super.onStop(); try { CookieManager.getInstance().flush(); } catch (RuntimeException e) { /* WebView assente */ } if (ora == this) { ora = null; Posta.navigatore = null; Posta.davanti = null; } Posta.stato(this); if (web != null) web.onPause(); if (!isFinishing()) finish(); } // con Home o un'altra app il sito si chiude: al ritorno c'e' la TV
    /** Questo browser sta in un processo a parte: se un sito finisce la memoria o si rompe cade lui solo, e la TV resta dov'era. A browser chiuso il processo si spegne e la memoria torna libera. */
    private static int vivi; private static boolean separato;
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); butta(); super.onDestroy(); vivi--; new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { if (vivi == 0) System.exit(0); } }, 2500); }
    private void butta() { if (web == null) return; WebView w = web; web = null; radice.removeView(w); w.stopLoading(); w.destroy(); }

    @SuppressWarnings({"SetJavaScriptEnabled", "deprecation"}) private void crea() {
        web = new WebView(this); web.setBackgroundColor(Color.BLACK); web.setFocusable(true); WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true); s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true); s.setLoadWithOverviewMode(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setGeolocationEnabled(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setSupportMultipleWindows(true); s.setJavaScriptCanOpenWindowsAutomatically(false); // le finestre nuove passano da onCreateWindow, dove si fermano
        s.setUserAgentString(s.getUserAgentString().replace("; wv)", ")").replaceAll("Version/[\\d.]+ ", "").replace(" Mobile ", " "));
        web.setInitialScale(Math.max(50, Math.round(getResources().getDisplayMetrics().widthPixels / 12.8f))); // la pagina vede 1280 punti di larghezza, come un portatile
        CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.addJavascriptInterface(new Ponte(), ponte); dentroRiquadri = Dentro.metti(web, script()); web.setWebViewClient(new Cliente()); web.setWebChromeClient(new Finestra()); radice.addView(web, 0, new FrameLayout.LayoutParams(-1, -1)); web.requestFocus();
    }
    private String script; private String script() { if (script == null) try { InputStream i = getAssets().open("siti/dentro.js"); try { ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; while ((n = i.read(b)) > 0) o.write(b, 0, n); script = o.toString("UTF-8").replace("@T@", gettone).replace("@P@", ponte).replace("@NO@", Formati.no()); } finally { i.close(); } } catch (java.io.IOException e) { script = ""; } return script; }
    private void vai(String u) { autorizza(u); primoVia(); web.loadUrl(u); }
    private void autorizza(String u) { clic = u; clicQuando = SystemClock.uptimeMillis(); }

    // ---- la pagina parla ----
    private final class Ponte {
        @JavascriptInterface public String stile(String u) { return adb ? Adblock.ora(Navigatore.this).stile(u) : ""; }
        @JavascriptInterface public String nomi(String u, String n) { if (!adb || n.length() > 200000) return ""; try { return Adblock.ora(Navigatore.this).stile(u, new JSONArray(n)); } catch (JSONException e) { return ""; } }
        /** Che cosa puo' scorrere sotto il puntatore. Ogni riquadro parla per se': il "niente" di uno non cancella quello che ha detto un altro. */
        @JavascriptInterface public void riquadro(final String di, final int n) { h.post(new Runnable() { public void run() { if (n != 0 || di.equals(riqDi)) { riq = n; riqDi = di; } } }); }
        @JavascriptInterface public void clic(final String u) { h.post(new Runnable() { public void run() { if (u.startsWith("http")) autorizza(u); } }); }
        @JavascriptInterface public void video(final String t) { if (t.length() < 500) h.post(new Runnable() { public void run() { try { JSONObject x = new JSONObject(t); String i = x.optString("i"); if (video.size() > 60) video.clear(); video.put(i, x); videoQuando.put(i, SystemClock.uptimeMillis()); String[] q = x.optString("q").split(" "); if (q.length == 4 && !x.optString("q").equals(misura) && (primo || pieno != null)) { misura = x.optString("q"); uscita.immagini(Navigatore.this, Double.parseDouble(q[3])); } decidi(); } catch (JSONException e) { /* niente */ } catch (NumberFormatException e) { /* niente */ } } }); }
    }
    private final Uscita uscita = new Uscita(); private String misura = "";
    /** Per capire da lontano un video che va a scatti. */
    private String comeVa(JSONObject x) { String[] q = x == null ? new String[0] : x.optString("q").split(" "); return q.length != 4 ? "" : "   Video " + q[0].replace('x', '\u00d7') + ", " + q[3] + " immagini al secondo, perse " + q[1] + "%, fermo " + q[2] + (q[2].equals("1") ? " volta" : " volte"); }
    private void comando(String c, String x) { if (web != null) web.evaluateJavascript("window['" + gettone + "']&&window['" + gettone + "']('" + c + "','" + x.replaceAll("[^a-z0-9]", "") + "')", null); }
    private static double punti(JSONObject x) { boolean v = x.optBoolean("v"); return (v ? 4 : 0) + (v && !x.optBoolean("m") ? 3 : 0) + (x.optInt("d") < 0 || x.optInt("d") > 600 ? 1.5 : 0) + (x.optBoolean("g") ? -2 : 0) + Math.min(1, x.optInt("a") / 4e5); }
    private String migliore() { String b = ""; double p = -9; long t = SystemClock.uptimeMillis(); for (Map.Entry<String, JSONObject> e : video.entrySet()) { if (t - videoQuando.get(e.getKey()) > 8000 || e.getValue().optInt("a") == 0) continue; double q = punti(e.getValue()); if (q > p) { p = q; b = e.getKey(); } } return b; }
    /** Il video vero (si sente, o e' una diretta) va in primo piano da solo, una volta per pagina. */
    private void decidi() {
        // con la domanda sui cookie aperta il video non va davanti da solo: la coprirebbe e non si potrebbe rispondere
        for (Map.Entry<String, JSONObject> e : video.entrySet()) if (!primo && e.getValue().optBoolean("c") && SystemClock.uptimeMillis() - videoQuando.get(e.getKey()) < 8000) return;
        String m = migliore(); if (m.isEmpty()) return; JSONObject x = video.get(m); boolean vero = x.optBoolean("v") && !x.optBoolean("g") && x.optInt("l") >= 300 && (!x.optBoolean("m") || x.optInt("d") < 0 || x.optInt("d") > 600);
        if (primo) { JSONObject y = video.get(videoSu); if (!m.equals(videoSu) && vero && (y == null || !y.optBoolean("v") || SystemClock.uptimeMillis() - videoQuando.get(videoSu) > 8000)) { comando("via", ""); primoPiano(m); } }
        else if (autoPrimo && vero && pieno == null) primoPiano(m);
    }
    private void primoPiano(String m) { if (m.isEmpty()) { di("In questa pagina non vedo un video"); return; } autoPrimo = false; primo = true; videoSu = m; punta.setVisibility(View.GONE); comando("primo", m); if (!barraAperta()) di("Tieni premuto OK per la barra"); }
    private void primoVia() { if (primo) comando("via", ""); primo = false; videoSu = ""; vedi(); }

    // ---- che cosa si puo' caricare ----
    private static String senzaDomanda(String u) { return u.replaceAll("[?#].*$", ""); }
    private static boolean web(String u) { return u.startsWith("https://") || u.startsWith("http://"); }
    private static final class Vuota { static WebResourceResponse nuova() { WebResourceResponse r = new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0])); Map<String, String> t = new HashMap<String, String>(); t.put("Access-Control-Allow-Origin", "*"); r.setResponseHeaders(t); return r; } }
    private final class Cliente extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView w, WebResourceRequest q) {
            String u = q.getUrl().toString(); if (q.isForMainFrame() || !adb || !web(u)) return null; String a = null; if (q.getRequestHeaders() != null) a = q.getRequestHeaders().get("Accept");
            try { return Adblock.ora(Navigatore.this).blocca(u, pagina, Adblock.tipo(u, a)) ? Vuota.nuova() : null; } catch (RuntimeException e) { return null; }
        }
        @Override public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest q) {
            String u = q.getUrl().toString(); if (!web(u)) return true; if (!q.isForMainFrame()) return false; // app del telefono, market: e chi le vuole
            if (passa(u, Build.VERSION.SDK_INT >= 24 && q.isRedirect())) { if (!u.equals(pagina)) autorizza(u); return false; }
            fermato = u; di("Ho fermato un rinvio a " + Lista.host(u)); return true;
        }
        @Override public void onPageStarted(WebView w, String u, Bitmap i) { pagina = u; adb = Lista.adblock(Navigatore.this, u); caricata = false; primo = false; videoSu = ""; riq = 0; vedi(); video.clear(); videoQuando.clear(); paginaQuando = SystemClock.uptimeMillis(); autoPrimo = !tornando; tornando = false; di("Apro " + (nomeSito.isEmpty() || !Lista.host(u).equals(Lista.host(primaPagina)) ? Lista.host(u) : nomeSito) + "\u2026"); if (!dentroRiquadri) w.evaluateJavascript(script(), null); }
        @Override public void onPageFinished(WebView w, final String u) {
            if (w != web) return; if (!dentroRiquadri) w.evaluateJavascript(script(), null); if (caricata) return; caricata = true; detto.setVisibility(View.GONE); if (!Lista.mem(Navigatore.this).getBoolean("spiegato", false)) { Lista.mem(Navigatore.this).edit().putBoolean("spiegato", true).apply(); di("Le frecce muovono il puntatore. Tieni premuto OK per la barra"); }
            // il sito scelto dalla lista di solito e' una diretta: se dopo un po' non va niente, si prova a farla partire
            if (!tentato) { tentato = true; for (int k = 1; k < 4; k++) h.postDelayed(new Runnable() { public void run() { if (web == null || primo || !u.equals(web.getUrl())) return; for (JSONObject x : video.values()) if (x.optBoolean("c") || x.optBoolean("v") && x.optInt("l") >= 300) return; comando("avvia", ""); } }, k * 4000); }
        }
        @Override public void doUpdateVisitedHistory(WebView w, String u, boolean r) { if (caricata && !primo && !senzaDomanda(u).equals(senzaDomanda(pagina))) autoPrimo = !tornando; pagina = u; }
        @Override public void onReceivedError(WebView w, WebResourceRequest q, WebResourceError e) { if (q.isForMainFrame() && Build.VERSION.SDK_INT >= 23) di("Il sito non si apre: " + e.getDescription()); }
        @Override public boolean onRenderProcessGone(WebView w, RenderProcessGoneDetail x) { if (w == web) { String u = pagina; butta(); video.clear(); primo = false; if (++rif > 2) { finish(); return true; } crea(); autorizza(u); web.loadUrl(u); di("La pagina era troppo pesante: la riapro"); } return true; }
    }
    /** Verso un altro sito si va solo con un link premuto davvero, o seguendo i rinvii di quel link. */
    private boolean passa(String u, boolean rinvio) {
        String a = Adblock.base(Adblock.host(u)), b = Adblock.base(Adblock.host(pagina)); if (a.equals(b)) return true; if (adb && Adblock.ora(this).blocca(u, pagina, Adblock.POPUP)) return false;
        long t = SystemClock.uptimeMillis() - clicQuando; if (t < 15000 && a.equals(Adblock.base(Adblock.host(clic)))) return true; return rinvio && !caricata && t < 30000;
    }
    private final class Finestra extends WebChromeClient {
        @Override public void onShowCustomView(View v, CustomViewCallback c) { if (pieno != null) { c.onCustomViewHidden(); return; } pieno = v; pienoVia = c; v.setBackgroundColor(Color.BLACK); radice.addView(v, 1, new FrameLayout.LayoutParams(-1, -1)); punta.setVisibility(View.GONE); }
        @Override public void onHideCustomView() { if (pieno == null) return; radice.removeView(pieno); pieno = null; pienoVia.onCustomViewHidden(); vedi(); tuttoSchermo(); }
        /** Nessuna finestra in piu', anche con l'adblock spento. Se pero' era un link normale verso una pagina, la si apre qui. */
        @Override public boolean onCreateWindow(WebView w, boolean dialogo, boolean gesto, android.os.Message m) {
            if (gesto && !dialogo && SystemClock.uptimeMillis() - clicQuando < 1500) { final String u = clic; h.post(new Runnable() { public void run() { if (web != null && web(u) && !u.equals(pagina) && !(adb && Adblock.ora(Navigatore.this).blocca(u, pagina, Adblock.POPUP))) web.loadUrl(u); } }); return false; }
            di("Popup bloccato"); return false;
        }
        @Override public boolean onJsAlert(WebView w, String u, String t, JsResult r) { r.confirm(); return true; }
        @Override public boolean onJsConfirm(WebView w, String u, String t, JsResult r) { r.cancel(); return true; }
        @Override public boolean onJsPrompt(WebView w, String u, String t, String x, JsPromptResult r) { r.cancel(); return true; }
        @Override public boolean onJsBeforeUnload(WebView w, String u, String t, JsResult r) { r.confirm(); return true; }
        @Override public void onGeolocationPermissionsShowPrompt(String o, GeolocationPermissions.Callback c) { c.invoke(o, false, false); }
        @Override public void onPermissionRequest(PermissionRequest q) { for (String x : q.getResources()) if (x.equals(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID)) { q.grant(new String[] {x}); return; } q.deny(); }
        @Override public Bitmap getDefaultVideoPoster() { return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888); }
    }

    // ---- scritte ----
    private final Runnable zitto = new Runnable() { public void run() { detto.setVisibility(View.GONE); } };
    private void di(String t) { detto.setText(t); detto.setVisibility(View.VISIBLE); h.removeCallbacks(zitto); h.postDelayed(zitto, 5000); }
    private final Runnable avvisoVia = new Runnable() { public void run() { avviso.setVisibility(View.GONE); avvisato = null; } };
    private void mostraAvviso() { avvisato = Pagina.nuovo(this); if (avvisato == null) { avvisoVia.run(); return; } String da = avvisato.optString("da"); avviso.setText((da.isEmpty() ? "Ti mandano" : da + " ti manda") + "\n" + avvisato.optString("n") + "\nPremi OK per aprirlo"); avviso.setVisibility(View.VISIBLE); avvisoDa = SystemClock.uptimeMillis(); h.removeCallbacks(avvisoVia); h.postDelayed(avvisoVia, 120000); }

    // ---- la barra ----
    private final List<Runnable> cosa = new ArrayList<Runnable>();
    private boolean barraAperta() { return ((View) barra.getParent()).getVisibility() == View.VISIBLE; }
    private final Runnable barraVia = new Runnable() { public void run() { chiudiBarra(); } };
    private void chiudiBarra() { ((View) barra.getParent()).setVisibility(View.GONE); h.removeCallbacks(barraVia); }
    private void voce(String t, final Runnable r) { TextView v = testo(36, 0xfff3f1e7); v.setText(t); v.setPadding(d(30), d(20), d(30), d(20)); v.setOnClickListener(new View.OnClickListener() { public void onClick(View q) { r.run(); } }); voci.addView(v); cosa.add(r); }
    private void apriBarra() { scelta = 0; riempi(); ((View) barra.getParent()).setVisibility(View.VISIBLE); }
    private void riempi() {
        voci.removeAllViews(); cosa.clear(); final String u = pagina; final String m = migliore(); JSONObject x = video.get(primo ? videoSu : m); titolo.setText((nomeSito.isEmpty() || !Lista.host(u).equals(Lista.host(primaPagina)) ? Lista.host(u) : nomeSito) + comeVa(x));
        if (x != null) { final String q = primo ? videoSu : m; voce(x.optBoolean("v") ? "Pausa" : "Riprendi", new Runnable() { public void run() { comando("pausa", q); chiudiBarra(); } }); }
        if (primo) voce("Mostra tutta la pagina", new Runnable() { public void run() { primoVia(); chiudiBarra(); } }); else voce("Video in primo piano", new Runnable() { public void run() { chiudiBarra(); if (m.isEmpty()) comando("avvia", ""); primoPiano(m); } });
        if (Lista.ha(this, "aggiunti", u)) voce("\u2605 Togli dai siti", new Runnable() { public void run() { Lista.togli(Navigatore.this, "aggiunti", u); di("Tolto dai siti"); riempi(); Posta.stato(Navigatore.this); } });
        else voce("\u2606 Aggiungi ai siti", new Runnable() { public void run() { chiudiBarra(); String t = web.getTitle(); Pagina.chiedi(Navigatore.this, "Che nome gli dai?", t == null || t.isEmpty() || t.startsWith("http") ? Lista.host(u) : Lista.pulito(t), InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, new Pagina.Detto() { public void detto(String n) { try { Lista.metti(Navigatore.this, "aggiunti", Lista.sito(n, u), 100); di("Aggiunto ai siti"); Posta.stato(Navigatore.this); } catch (JSONException e) { /* niente */ } } }); } });
        voce(adb ? "Adblock acceso" : "Adblock spento", new Runnable() { public void run() { Lista.adblock(Navigatore.this, u, !adb); chiudiBarra(); di(adb ? "Adblock spento su questo sito" : "Adblock acceso su questo sito"); autoPrimo = true; tentato = false; web.reload(); } });
        voce("Ricarica", new Runnable() { public void run() { chiudiBarra(); autoPrimo = true; tentato = false; web.reload(); } });
        if (!fermato.isEmpty()) { final String f = fermato; voce("Vai a " + Lista.host(f), new Runnable() { public void run() { chiudiBarra(); fermato = ""; vai(f); } }); }
        if (getPackageManager().getLaunchIntentForPackage(COMPLETO) != null || getPackageManager().getLeanbackLaunchIntentForPackage(COMPLETO) != null) voce("Browser completo", new Runnable() { public void run() { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)).setPackage(COMPLETO).addCategory(Intent.CATEGORY_BROWSABLE).putExtra("lista", Lista.fonte(Navigatore.this))); } catch (RuntimeException e) { di("Browser TV non si apre: " + e.getClass().getSimpleName()); } } });
        voce("Torna alla TV", new Runnable() { public void run() { finish(); } }); scegli(0);
    }
    private void scegli(int k) {
        scelta = (scelta + k + voci.getChildCount()) % voci.getChildCount(); for (int i = 0; i < voci.getChildCount(); i++) { TextView v = (TextView) voci.getChildAt(i); boolean q = i == scelta; v.setBackground(q ? tondo(0xfff3f1e7, 40) : null); v.setTextColor(q ? 0xff0a2a25 : 0xfff3f1e7); }
        final View v = voci.getChildAt(scelta); barra.post(new Runnable() { public void run() { barra.smoothScrollTo(v.getLeft() - d(700), 0); } }); h.removeCallbacks(barraVia); h.postDelayed(barraVia, 20000);
    }

    // ---- telecomando ----
    private final Runnable okLungo = new Runnable() { public void run() { lungo = true; apriBarra(); } };
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode(); boolean giu = e.getAction() == KeyEvent.ACTION_DOWN;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: case KeyEvent.KEYCODE_BUTTON_A:
                if (giu && e.getRepeatCount() == 0) { giuOk = true; lungo = false; if (!barraAperta()) h.postDelayed(okLungo, 600); } else if (!giu && giuOk) { giuOk = false; h.removeCallbacks(okLungo); if (!lungo) ok(); } return true;
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_DPAD_RIGHT: if (giu) freccia(k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : k == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0, k == KeyEvent.KEYCODE_DPAD_UP ? -1 : k == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : 0, e.getRepeatCount()); return true;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE: if (giu && e.getRepeatCount() == 0) indietro(); return true;
            case KeyEvent.KEYCODE_MENU: if (giu && e.getRepeatCount() == 0) { if (barraAperta()) chiudiBarra(); else apriBarra(); } return true;
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: case KeyEvent.KEYCODE_MEDIA_PLAY: case KeyEvent.KEYCODE_MEDIA_PAUSE: if (giu && e.getRepeatCount() == 0) comando("pausa", primo ? videoSu : migliore()); return true;
            case KeyEvent.KEYCODE_PAGE_UP: case KeyEvent.KEYCODE_CHANNEL_UP: if (giu) scorri(0, 4); return true;
            case KeyEvent.KEYCODE_PAGE_DOWN: case KeyEvent.KEYCODE_CHANNEL_DOWN: if (giu) scorri(0, -4); return true;
            default: return super.dispatchKeyEvent(e);
        }
    }
    private void ok() {
        if (barraAperta()) { cosa.get(scelta).run(); return; }
        if (avvisato != null && SystemClock.uptimeMillis() - avvisoDa > 800) { JSONObject x = avvisato; avvisoVia.run(); Pagina.apri(this, x.optString("u"), x.optString("n")); return; }
        if (primo || pieno != null) { apriBarra(); return; } premi(px, py);
    }
    /** Un tocco vero, come col dito: per la pagina vale come gesto della persona. */
    private void premi(float x, float y) {
        if (web == null) return; if (SystemClock.uptimeMillis() - clicQuando > 1500) clic = ""; long t = SystemClock.uptimeMillis();
        for (int a = 0; a < 2; a++) { MotionEvent m = MotionEvent.obtain(t, t + a * 60, a == 0 ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP, x, y, 0); m.setSource(InputDevice.SOURCE_TOUCHSCREEN); (pieno != null ? pieno : web).dispatchTouchEvent(m); m.recycle(); } punta.tocco();
    }
    /** Il puntatore disegnato qui e quello del mouse del telecomando non si vedono mai insieme: vale l'ultimo usato, e l'altro riparte da li'. */
    private boolean topo; private int riq, topoX, topoY; private String riqDi = ""; private long topoFermo;
    private void vedi() { boolean si = !primo && pieno == null && !topo; punta.setVisibility(si ? View.VISIBLE : View.GONE); if (Build.VERSION.SDK_INT >= 24 && si) punta.setPointerIcon(PointerIcon.getSystemIcon(this, PointerIcon.TYPE_NULL)); }
    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_MOUSE) && (e.getActionMasked() == MotionEvent.ACTION_HOVER_MOVE || e.getActionMasked() == MotionEvent.ACTION_HOVER_ENTER)) {
            px = e.getX(); py = e.getY(); if (Math.abs(px - topoX) + Math.abs(py - topoY) > d(3)) { topoX = (int) px; topoY = (int) py; topoFermo = SystemClock.uptimeMillis(); if (!topo) { topo = true; vedi(); h.removeCallbacks(bordo); h.postDelayed(bordo, 250); } }
        }
        return super.dispatchGenericMotionEvent(e);
    }
    /** Il mouse del telecomando non ha la rotella: tenuto fermo sul bordo di un riquadro, o dello schermo, lo fa scorrere. */
    private final Runnable bordo = new Runnable() { public void run() {
        if (!topo) return; h.postDelayed(this, 250); if (web == null || primo || pieno != null || barraAperta() || SystemClock.uptimeMillis() - topoFermo < 500) return;
        if ((riq & 8) != 0 || py > radice.getHeight() - d(12)) scorri(0, -1); else if ((riq & 4) != 0 || py < d(6)) scorri(0, 1);
    } };
    /** La pagina sente il puntatore come un mouse: si aprono i menu che si aprono passandoci sopra, e dentro.js dice se sotto c'e' un riquadro che scorre. */
    private void sfiora() {
        if (web == null || pieno != null) return; MotionEvent.PointerProperties p = new MotionEvent.PointerProperties(); p.id = 0; p.toolType = MotionEvent.TOOL_TYPE_MOUSE; MotionEvent.PointerCoords c = new MotionEvent.PointerCoords(); c.x = px; c.y = py; long t = SystemClock.uptimeMillis();
        MotionEvent m = MotionEvent.obtain(t, t, MotionEvent.ACTION_HOVER_MOVE, 1, new MotionEvent.PointerProperties[] {p}, new MotionEvent.PointerCoords[] {c}, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_MOUSE, 0); web.dispatchGenericMotionEvent(m); m.recycle();
    }
    private void freccia(int x, int y, int volta) {
        if (barraAperta()) { if (x != 0) scegli(x); else if (y > 0 || volta == 0) chiudiBarra(); return; } if (primo || pieno != null) { if (volta == 0) apriBarra(); return; }
        if (topo) { topo = false; vedi(); }
        // arrivati in fondo a un riquadro che ha ancora qualcosa sotto scorre lui, e il puntatore resta li'
        if (y > 0 && (riq & 2) != 0 || y < 0 && (riq & 1) != 0) { scorri(0, -y); return; }
        int l = radice.getWidth(), a = radice.getHeight(); passo = volta == 0 ? d(28) : Math.min(d(90), passo + d(5)); px += x * passo; py += y * passo;
        // spingendo contro il bordo la pagina scorre; in cima, quando non c'e' piu' niente sopra, esce la barra
        if (py < 0) { if (volta == 0 && !web.canScrollVertically(-1)) apriBarra(); else scorri(0, 1); } else if (py > a - d(8)) scorri(0, -1); if (px < 0) scorri(-1, 0); else if (px > l - d(8)) scorri(1, 0);
        px = Math.max(0, Math.min(l - d(8), px)); py = Math.max(0, Math.min(a - d(8), py)); punta.invalidate(); sfiora();
    }
    private void scorri(float x, float y) {
        if (web == null) return; MotionEvent.PointerProperties p = new MotionEvent.PointerProperties(); p.id = 0; p.toolType = MotionEvent.TOOL_TYPE_MOUSE; MotionEvent.PointerCoords c = new MotionEvent.PointerCoords(); c.x = Math.max(4, Math.min(radice.getWidth() - 4, px)); c.y = Math.max(4, Math.min(radice.getHeight() - 4, py)); c.setAxisValue(MotionEvent.AXIS_VSCROLL, y); c.setAxisValue(MotionEvent.AXIS_HSCROLL, x);
        long t = SystemClock.uptimeMillis(); MotionEvent m = MotionEvent.obtain(t, t, MotionEvent.ACTION_SCROLL, 1, new MotionEvent.PointerProperties[] {p}, new MotionEvent.PointerCoords[] {c}, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_MOUSE, 0); web.dispatchGenericMotionEvent(m); m.recycle();
    }
    private void indietro() {
        if (barraAperta()) { chiudiBarra(); return; } if (avvisato != null) { avvisoVia.run(); Pagina.vistoTutti(this); return; } if (pieno != null) { pienoVia.onCustomViewHidden(); View v = pieno; pieno = null; radice.removeView(v); vedi(); return; }
        if (!primo && web != null && web.canGoBack()) { tornando = true; web.goBack(); return; } finish();
    }

    // ---- dal telefono ----
    JSONObject stato() throws JSONException { JSONObject x = video.get(primo ? videoSu : migliore()); return new JSONObject().put("u", pagina).put("n", nomeSito.isEmpty() || !Lista.host(pagina).equals(Lista.host(primaPagina)) ? Lista.host(pagina) : nomeSito).put("video", x != null && x.optBoolean("v")).put("primo", primo); }
    @Override public void arriva(JSONObject m) {
        String c = m.optString("c");
        if (c.equals("sito")) mostraAvviso(); else if (c.equals("primo")) { String q = migliore(); if (primo) primoVia(); else if (q.isEmpty()) comando("avvia", ""); else primoPiano(q); } else if (c.equals("foto")) { foto(); return; }
        else if (c.equals("tocca")) { px = (float) Math.max(0, Math.min(1, m.optDouble("x", 0))) * radice.getWidth(); py = (float) Math.max(0, Math.min(1, m.optDouble("y", 0))) * radice.getHeight(); punta.invalidate(); if (!barraAperta()) premi(px, py); }
        else if (c.equals("tasto")) { String k = m.optString("k"); int n = Math.max(1, Math.min(20, m.optInt("n", 1))); if (k.equals("ok")) { if (avvisato == null) ok(); } else if (k.equals("indietro")) { if (barraAperta() || pieno != null || !primo && web != null && web.canGoBack()) indietro(); } else for (int i = 0; i < n; i++) freccia(k.equals("sx") ? -1 : k.equals("dx") ? 1 : 0, k.equals("su") ? -1 : k.equals("giu") ? 1 : 0, i); }
        else return;
        h.postDelayed(new Runnable() { public void run() { Posta.stato(Navigatore.this); } }, 1500);
    }
    /** Un'immagine piccola di quello che c'e' sullo schermo, per chi aiuta da lontano. */
    private void foto() {
        final Bitmap b = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888);
        if (Build.VERSION.SDK_INT >= 26) try { PixelCopy.request(getWindow(), b, new PixelCopy.OnPixelCopyFinishedListener() { public void onPixelCopyFinished(int e) { if (e == PixelCopy.SUCCESS) spedisci(b); } }, h); return; } catch (IllegalArgumentException e) { /* finestra non ancora pronta */ }
        Canvas k = new Canvas(b); k.scale(640f / radice.getWidth(), 360f / radice.getHeight()); radice.draw(k); spedisci(b);
    }
    private static void spedisci(Bitmap b) { ByteArrayOutputStream o = new ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 45, o); try { Posta.manda(new JSONObject().put("c", "foto").put("j", Base64.encodeToString(o.toByteArray(), Base64.NO_WRAP))); } catch (JSONException e) { /* niente */ } }

    /** Il puntatore: una freccia che si vede su ogni sfondo. */
    private final class Punta extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final Path f = new Path(); private long t;
        Punta(Context c) { super(c); int[] x = {0, 0, 0, 40, 10, 31, 17, 47, 24, 44, 17, 28, 30, 28}; f.moveTo(d(x[0]), d(x[1])); for (int i = 2; i < x.length; i += 2) f.lineTo(d(x[i]), d(x[i + 1])); f.close(); }
        void tocco() { t = SystemClock.uptimeMillis(); invalidate(); }
        @Override protected void onDraw(Canvas c) { long e = SystemClock.uptimeMillis() - t; if (e < 300) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(5)); p.setColor(0xffdcbf82); c.drawCircle(px, py, d(12 + e / 8f), p); postInvalidateDelayed(16); } c.save(); c.translate(px, py); p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE); c.drawPath(f, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(d(3)); p.setColor(0xff0a2a25); c.drawPath(f, p); c.restore(); }
    }
}
