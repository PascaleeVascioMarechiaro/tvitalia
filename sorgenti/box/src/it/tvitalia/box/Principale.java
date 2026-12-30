package it.tvitalia.box;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Display;
import android.view.KeyEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.Timeline;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.Tracks;
import androidx.media3.common.text.Cue;
import androidx.media3.common.text.CueGroup;
import androidx.media3.datasource.DefaultHttpDataSource;
import androidx.media3.datasource.HttpDataSource;
import androidx.media3.exoplayer.DecoderCounters;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.extractor.Extractor;
import androidx.media3.extractor.ExtractorsFactory;
import androidx.media3.extractor.mp3.Mp3Extractor;
import androidx.media3.extractor.ts.AdtsExtractor;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Sotto il lettore nativo (decodifica hardware), sopra l'interfaccia da telecomando, trasparente. */
public class Principale extends Activity implements Player.Listener {
    static final String CASA = "https://tvitalia.local/";
    private final Handler h = new Handler(Looper.getMainLooper());
    private FrameLayout base;
    private SurfaceView schermo;
    private WebView web;
    private ExoPlayer p;
    private boolean pronta, attivo;
    private final List<Tracks.Group> audio = new ArrayList<>(), testi = new ArrayList<>();
    private final List<Object[]> video = new ArrayList<>();
    private long t, ultimo;
    private int resi, persi, resiPrima, hz, modoFps;
    private double fps;
    private long fpsDa;
    private int fpsResi;
    private String testo = "";
    private Wifi wifi;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        Rete.prepara(this);
        wifi = new Wifi(this, new Wifi.Avviso() { @Override public void di(final String x) { h.post(new Runnable() { public void run() { js("window.NATW&&NATW('" + x + "')"); } }); } });
        ascoltaSchermo();
        base = new FrameLayout(this);
        base.setBackgroundColor(0xff000000);
        setContentView(base);
        schermo = new SurfaceView(this);
        base.addView(schermo, new FrameLayout.LayoutParams(-1, -1));
        try { creaWeb(); } catch (RuntimeException e) {
            TextView x = new TextView(this);
            x.setText("Su questo box manca il componente Android System WebView. Installalo o attivalo e riapri TV Italia.");
            x.setTextSize(24); x.setTextColor(0xffffffff); x.setPadding(96, 96, 96, 96);
            base.addView(x);
        }
        uscita(50);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    private void creaWeb() {
        if ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) WebView.setWebContentsDebuggingEnabled(true);
        web = new WebView(this);
        web.setBackgroundColor(0);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.addJavascriptInterface(new Ponte(), "NAT");
        web.addJavascriptInterface(new Negozio(this, web), "NEG");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView w, WebResourceRequest r) { return servi(r.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView w, String u) { return !u.startsWith(CASA); }
            @Override public void onPageFinished(WebView w, String u) { pronta = true; }
            @Override public boolean onRenderProcessGone(WebView w, RenderProcessGoneDetail d) { recreate(); return true; }
        });
        base.addView(web, new FrameLayout.LayoutParams(-1, -1));
        web.loadUrl(CASA);
        web.requestFocus();
    }

    /** La pagina e tutto cio' che chiede passano di qui: file dell'app oppure rete, senza limiti tra siti. */
    private WebResourceResponse servi(Uri u) {
        Map<String, String> t = new HashMap<>();
        t.put("Cache-Control", "no-store");
        if (!"tvitalia.local".equals(u.getHost())) return new WebResourceResponse("text/plain", "utf-8", 404, "No", t, new ByteArrayInputStream(new byte[0]));
        String f = u.getPath();
        if ("/get".equals(f)) {
            return new WebResourceResponse("text/plain", "utf-8", 200, "OK", t, new Rete.Pigra(u.getQueryParameter("u"), u.getQueryParameter("s") != null));
        }
        if (f == null || f.equals("/")) f = "/index.html";
        String m = f.endsWith(".js") ? "text/javascript" : f.endsWith(".css") ? "text/css" : "text/html";
        try { return new WebResourceResponse(m, "utf-8", 200, "OK", t, getAssets().open("tv" + f)); }
        catch (java.io.IOException e) { return new WebResourceResponse("text/plain", "utf-8", 404, "No", t, new ByteArrayInputStream(new byte[0])); }
    }

    private void js(String s) { if (web != null && pronta) web.evaluateJavascript(s, null); }

    /** Scarica una versione nuova dell'app e la passa ad Android, che la accetta solo se ha la stessa firma di questa. */
    private void installa(final String u) {
        new Thread(new Runnable() { public void run() {
            android.content.pm.PackageInstaller.Session s = null;
            try {
                if (!u.startsWith("https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/")) return;
                Rete.Risposta r = Rete.apri(u);
                if (r.stato != 200) throw new java.io.IOException("rete");
                android.content.pm.PackageInstaller pi = getPackageManager().getPackageInstaller();
                android.content.pm.PackageInstaller.SessionParams sp = new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                sp.setAppPackageName(getPackageName());
                if (Build.VERSION.SDK_INT >= 31) sp.setRequireUserAction(android.content.pm.PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
                s = pi.openSession(pi.createSession(sp));
                try (java.io.InputStream d = r.dati; java.io.OutputStream o = s.openWrite("app", 0, -1)) {
                    byte[] b = new byte[65536]; int n; while ((n = d.read(b)) > 0) o.write(b, 0, n);
                    s.fsync(o);
                }
                android.content.Intent i = new android.content.Intent(Principale.this, Principale.class).setAction("installa");
                s.commit(android.app.PendingIntent.getActivity(Principale.this, 7, i, android.app.PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? android.app.PendingIntent.FLAG_MUTABLE : 0)).getIntentSender());
            } catch (final Exception e) {
                if (s != null) try { s.abandon(); } catch (Exception x) { /* gia' chiusa */ }
                h.post(new Runnable() { public void run() { js("window.NATI&&NATI(-1,'')"); } });
            }
        } }).start();
    }
    // ---- browser: e' un'altra app, separata da questa ----
    static final String BROWSER = "it.provaadblock.app", PACCHI = "https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/";
    private volatile boolean scaricaB;
    private void browserDice(final int n) { h.post(new Runnable() { public void run() { js("window.NATB&&NATB(" + n + ")"); } }); }
    /** Il file e' diviso in parti: base + abi + ".1", ".2"... sha = "abi:impronta:byte:parti,...". Alla pagina: 0-100 scaricato, 101 in mano ad Android, -1 rete, -2 poco spazio, -3 box non adatto, -4 file rovinato. */
    private void browserInstalla(final String base, final String sha) {
        if (scaricaB) return;
        scaricaB = true;
        new Thread(new Runnable() { public void run() {
            android.content.pm.PackageInstaller.Session s = null; int esito = -1;
            try {
                if (!base.startsWith(PACCHI) || base.contains("..")) return;
                String abi = null, attesa = null;
                if (Build.VERSION.SDK_INT >= 26) for (String a : Build.SUPPORTED_ABIS) { for (String x : sha.split(",")) if (x.startsWith(a + ":")) { abi = a; attesa = x.substring(a.length() + 1); break; } if (abi != null) break; }
                if (abi == null) { esito = -3; return; }
                if (getFilesDir().getUsableSpace() < 700L << 20) { esito = -2; return; }
                android.content.pm.PackageInstaller pi = getPackageManager().getPackageInstaller();
                android.content.pm.PackageInstaller.SessionParams sp = new android.content.pm.PackageInstaller.SessionParams(android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                sp.setAppPackageName(BROWSER);
                String[] q3 = attesa.split(":"); attesa = q3[0]; long lungo = Long.parseLong(q3[1]), tot = 0; int parti = Integer.parseInt(q3[2]), prima = -1;
                s = pi.openSession(pi.createSession(sp));
                java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
                try (java.io.OutputStream o = s.openWrite("browser", 0, lungo)) {
                    byte[] b = new byte[65536]; int n;
                    for (int k = 1; k <= parti; k++) {
                        Rete.Risposta r = Rete.apri(base + abi + "." + k);
                        if (r.stato != 200) return;
                        try (java.io.InputStream d = r.dati) { while ((n = d.read(b)) > 0) { if (tot + n > lungo) { esito = -4; return; } o.write(b, 0, n); md.update(b, 0, n); tot += n; int q = (int) (tot * 100 / lungo); if (q != prima) browserDice(prima = q); } }
                    }
                    if (tot != lungo) return;
                    s.fsync(o);
                }
                StringBuilder t = new StringBuilder(); for (byte b : md.digest()) t.append(String.format("%02x", b));
                if (!t.toString().equals(attesa)) { esito = -4; return; }
                android.content.Intent i = new android.content.Intent(Principale.this, Principale.class).setAction("browser");
                s.commit(android.app.PendingIntent.getActivity(Principale.this, 8, i, android.app.PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? android.app.PendingIntent.FLAG_MUTABLE : 0)).getIntentSender());
                s = null; esito = 101;
            } catch (Exception e) { /* resta -1 */ }
            finally { if (s != null) try { s.abandon(); } catch (Exception x) { /* gia' chiusa */ } scaricaB = false; browserDice(esito); }
        } }).start();
    }
    @Override protected void onNewIntent(android.content.Intent i) {
        super.onNewIntent(i);
        if ("browser".equals(i.getAction())) {
            int e = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -1);
            android.content.Intent c = i.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
            if (e == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION && c != null) try { startActivity(c); return; } catch (Exception x) { e = 1; }
            js("window.NATB&&NATB(" + (e == 0 ? 200 : 300 + e) + ")"); return;
        }
        if (!"installa".equals(i.getAction())) return;
        int e = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, -1);
        if (e == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
            android.content.Intent c = i.getParcelableExtra(android.content.Intent.EXTRA_INTENT);
            if (c != null) try { startActivity(c); } catch (Exception x) { e = -1; }
        }
        js("window.NATI&&NATI(" + e + ",'')");
    }

    @Override public void onRequestPermissionsResult(int n, String[] p, int[] r) { super.onRequestPermissionsResult(n, p, r); if (n == Wifi.PERMESSO) js("window.NATW&&NATW('permesso')"); }
    @Override protected void onActivityResult(int n, int e, android.content.Intent d) { super.onActivityResult(n, e, d); if (n == Wifi.FINESTRA) wifi.risposta(e, d); }

    /** Vero quando l'app e' sullo schermo. */
    static volatile boolean davanti, aperta;
    private static boolean ascolta;
    /** Se il box esce dallo standby mentre l'app e' ancora in memoria, torna davanti. */
    private void ascoltaSchermo() {
        if (ascolta) return;
        ascolta = true;
        final android.content.Context a = getApplicationContext();
        a.registerReceiver(new android.content.BroadcastReceiver() {
            @Override public void onReceive(android.content.Context c, android.content.Intent i) { if (!davanti && Avvio.acceso(a)) Avvio.apri(a); }
        }, new android.content.IntentFilter(android.content.Intent.ACTION_SCREEN_ON));
    }

    /** Comandi che arrivano dalla pagina. */
    private class Ponte {
        @JavascriptInterface public int versione() { try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; } catch (Exception e) { return 0; } }
        @JavascriptInterface public void sposta(final double s) { h.post(new Runnable() { public void run() { if (p != null) { if (s < 0) p.seekToDefaultPosition(); else p.seekTo((long) (s * 1000)); } } }); }
        @JavascriptInterface public void installa(String u) { Principale.this.installa(u); }
        /** Versione del browser installato, 0 se non c'e'. */
        @JavascriptInterface public int browser() { try { return getPackageManager().getPackageInfo(BROWSER, 0).versionCode; } catch (Exception e) { return 0; } }
        @JavascriptInterface public void browserInstalla(String base, String sha) { Principale.this.browserInstalla(base, sha); }
        @JavascriptInterface public boolean browserApri() {
            android.content.Intent i = getPackageManager().getLaunchIntentForPackage(BROWSER);
            if (i == null) i = getPackageManager().getLeanbackLaunchIntentForPackage(BROWSER);
            if (i == null) return false;
            try { startActivity(i); return true; } catch (Exception e) { return false; }
        }
        @JavascriptInterface public void apri(final String u) { h.post(new Runnable() { public void run() { Principale.this.apri(u); } }); }
        @JavascriptInterface public void ferma() { h.post(new Runnable() { public void run() { Principale.this.ferma(); } }); }
        @JavascriptInterface public void traccia(final String tipo, final int i) { h.post(new Runnable() { public void run() { scegli(tipo, i); } }); }
        @JavascriptInterface public void esci() { h.post(new Runnable() { public void run() { finish(); } }); }
        /** "cavo", "wifi 0-4", "altro" oppure "niente". */
        @JavascriptInterface public String rete() {
            try {
                android.net.NetworkInfo n = ((android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
                if (n == null || !n.isConnected()) return "niente";
                if (n.getType() == android.net.ConnectivityManager.TYPE_ETHERNET) return "cavo";
                if (n.getType() != android.net.ConnectivityManager.TYPE_WIFI) return "altro";
                int l = 4;
                try { l = android.net.wifi.WifiManager.calculateSignalLevel(((android.net.wifi.WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE)).getConnectionInfo().getRssi(), 5); } catch (Exception e) { /* solo il tipo */ }
                return "wifi " + l;
            } catch (Exception e) { return ""; }
        }
        // ---- Wi-Fi scelto dall'app ----
        @JavascriptInterface public String wifi() { return wifi.stato(); }
        @JavascriptInterface public void wifiPermesso() { wifi.chiedi(); }
        @JavascriptInterface public void wifiCerca() { wifi.cerca(); }
        @JavascriptInterface public boolean wifiAccendi() { return wifi.accendi(); }
        @JavascriptInterface public void wifiCollega(String nome, String password, String tipo) { wifi.collega(nome, password, tipo); }
        @JavascriptInterface public void wifiFatto() { wifi.rimetti(false); }
        @JavascriptInterface public boolean wifiImpostazioni() { return wifi.impostazioni(); }
        /** 0 spento, 1 acceso, 2 acceso ma manca il permesso. */
        @JavascriptInterface public int avvio() { return Avvio.stato(Principale.this); }
        /** Mette o toglie TV Italia tra le schermate iniziali e apre la scelta di Android. */
        @JavascriptInterface public boolean casa(boolean si) {
            Avvio.impostaCasa(Principale.this, si);
            if (!si) return true;
            try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_HOME_SETTINGS)); return true; } catch (Exception e) { /* si passa dal tasto Home */ }
            try { startActivity(Avvio.iniziale().addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (Exception e) { return false; }
        }
        /** Con TV Italia come schermata iniziale, apre quella del box con tutte le altre app. */
        @JavascriptInterface public boolean altreApp() {
            for (android.content.pm.ResolveInfo r : getPackageManager().queryIntentActivities(Avvio.iniziale(), 0)) {
                if (r.activityInfo == null || r.activityInfo.packageName.equals(getPackageName()) || r.activityInfo.packageName.equals("com.android.settings") || r.activityInfo.packageName.equals("com.android.tv.settings")) continue;
                try { startActivity(new android.content.Intent(android.content.Intent.ACTION_MAIN).setClassName(r.activityInfo.packageName, r.activityInfo.name).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (Exception e) { /* si prova la prossima */ }
            }
            try { startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS)); return true; } catch (Exception e) { return false; }
        }
        @JavascriptInterface public void impostaAvvio(boolean si) { Avvio.memoria(Principale.this).edit().putBoolean("si", si).putBoolean("bloccata", false).remove("primo").commit(); }
        @JavascriptInterface public boolean chiediPermesso() {
            android.net.Uri u = android.net.Uri.parse("package:" + getPackageName());
            String[] az = {android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS};
            for (String x : az) for (int k = 0; k < 2; k++) try { startActivity(k == 0 ? new android.content.Intent(x, u) : new android.content.Intent(x)); return true; } catch (Exception e) { /* questa schermata sul box non c'e' */ }
            return false;
        }
        @JavascriptInterface public String box() {
            Display.Mode m = Build.VERSION.SDK_INT >= 23 ? getWindowManager().getDefaultDisplay().getMode() : null;
            return Build.MODEL + ", Android " + Build.VERSION.RELEASE + (m == null ? "" : ", uscita " + m.getPhysicalWidth() + "\u00d7" + m.getPhysicalHeight() + " a " + Math.round(m.getRefreshRate()) + " Hz") + ", fotogrammi persi " + persi;
        }
    }

    // ---- lettore ----
    private void crea() {
        if (p != null) return;
        rete = new DefaultHttpDataSource.Factory().setUserAgent(Rete.CHI).setAllowCrossProtocolRedirects(true).setConnectTimeoutMs(9000).setReadTimeoutMs(9000);
        p = new ExoPlayer.Builder(this, new DefaultRenderersFactory(this).setEnableDecoderFallback(true))
            .setMediaSourceFactory(new HlsMediaSource.Factory(rete))
            .setLoadControl(new DefaultLoadControl.Builder().setBufferDurationsMs(15000, 30000, 1500, 3000).setTargetBufferBytes(40 << 20).setPrioritizeTimeOverSizeThresholds(false).build())
            .setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            .build();
        p.setVideoSurfaceView(schermo);
        p.addListener(this);
    }

    /** La qualita' automatica arriva fino al Full HD anche se il box disegna i menu' in 720p; oltre, solo se l'uscita e' 4K. */
    private int larga() {
        Display.Mode m = Build.VERSION.SDK_INT >= 23 ? getWindowManager().getDefaultDisplay().getMode() : null;
        return Math.max(1920, m == null ? 0 : Math.max(m.getPhysicalWidth(), m.getPhysicalHeight()));
    }

    private DefaultHttpDataSource.Factory rete;
    private void apri(String u) {
        if (!attivo) return;
        crea();
        audio.clear(); video.clear(); testi.clear(); testo = "";
        t = 0; resi = persi = resiPrima = fpsResi = 0; fps = 0; fpsDa = 0; modoFps = 0; ultimo = SystemClock.elapsedRealtime();
        p.setTrackSelectionParameters(p.getTrackSelectionParameters().buildUpon().clearOverrides().clearViewportSizeConstraints().setMaxVideoSize(larga(), Integer.MAX_VALUE).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).setPreferredAudioLanguage("it").build());
        // le radio mp3 e aac arrivano con #radio in fondo: il formato lo riconosce il lettore
        boolean radio = u.endsWith("#radio");
        if (radio) p.setMediaSource(new ProgressiveMediaSource.Factory(rete, new ExtractorsFactory() { @Override public Extractor[] createExtractors() { return new Extractor[]{new Mp3Extractor(), new AdtsExtractor()}; } }).createMediaSource(MediaItem.fromUri(u.substring(0, u.length() - 6))));
        else p.setMediaItem(new MediaItem.Builder().setUri(u).setMimeType(MimeTypes.APPLICATION_M3U8).build());
        p.setPlayWhenReady(true);
        p.prepare();
        h.removeCallbacks(giro);
        h.post(giro);
    }

    private void ferma() {
        h.removeCallbacks(giro);
        if (p != null) { p.stop(); p.clearMediaItems(); }
    }

    private final Runnable giro = new Runnable() { public void run() { stato(); h.postDelayed(this, 400); } };

    private void stato() {
        if (p == null) return;
        long ora = SystemClock.elapsedRealtime();
        DecoderCounters c = p.getVideoDecoderCounters();
        if (c != null) { c.ensureUpdated(); resi = c.renderedOutputBufferCount; persi = c.droppedBufferCount; }
        boolean haVideo = p.getVideoFormat() != null, va = p.isPlaying() && (!haVideo || resi != resiPrima);
        // il tempo avanza solo se arrivano davvero immagini nuove
        if (va) t += ora - ultimo;
        ultimo = ora; resiPrima = resi;
        if (!va || resi < fpsResi) { fpsDa = 0; }
        else if (fpsDa == 0) { fpsDa = ora; fpsResi = resi; }
        else if (ora - fpsDa >= 4000) { fps = (resi - fpsResi) * 1000.0 / (ora - fpsDa); fpsDa = ora; fpsResi = resi; }
        Format f = p.getVideoFormat();
        double df = f != null && f.frameRate > 1 ? f.frameRate : fps;
        if (df > 1 && modoFps == 0) { modoFps = Math.abs(df - 30) < 1.2 || Math.abs(df - 60) < 2 || Math.abs(df - 24) < .3 ? 60 : 50; uscita(modoFps); }
        try {
            JSONObject o = new JSONObject();
            o.put("t", t / 1000.0).put("b", p.getTotalBufferedDuration() / 1000.0).put("r", p.getPlaybackState() == Player.STATE_READY ? 4 : 0);
            o.put("w", p.getVideoSize().width).put("h", p.getVideoSize().height).put("f", df > 1 ? df : 0).put("l", livello(f));
            Timeline tl = p.getCurrentTimeline();
            if (!tl.isEmpty() && p.isCurrentMediaItemLive()) {
                Timeline.Window w = tl.getWindow(p.getCurrentMediaItemIndex(), new Timeline.Window());
                if (w.durationUs != C.TIME_UNSET) o.put("d", w.getDurationMs() / 1000.0).put("z", w.getDefaultPositionMs() / 1000.0).put("p", p.getCurrentPosition() / 1000.0);
            }
            js("NATS(" + o + ")");
        } catch (JSONException e) { /* numeri sempre validi */ }
    }

    private int livello(Format f) {
        if (f != null) for (int i = 0; i < video.size(); i++) { Format x = ((Tracks.Group) video.get(i)[0]).getTrackFormat((Integer) video.get(i)[1]); if (x.width == f.width && x.height == f.height && (x.bitrate == f.bitrate || x.id != null && x.id.equals(f.id))) return i; }
        return -1;
    }

    @Override public void onTracksChanged(Tracks tr) {
        audio.clear(); video.clear(); testi.clear();
        JSONArray a = new JSONArray(), v = new JSONArray(), s = new JSONArray();
        try {
            for (Tracks.Group g : tr.getGroups()) {
                if (g.getType() == C.TRACK_TYPE_VIDEO) {
                    for (int i = 0; i < g.length; i++) if (g.isTrackSupported(i)) { Format f = g.getTrackFormat(i); video.add(new Object[]{g, i}); v.put(new JSONObject().put("height", Math.max(0, f.height)).put("bitrate", Math.max(0, f.bitrate))); }
                } else if (g.getType() == C.TRACK_TYPE_AUDIO && g.isSupported()) { audio.add(g); a.put(voce(g)); }
                else if (g.getType() == C.TRACK_TYPE_TEXT && g.isSupported()) { testi.add(g); s.put(voce(g)); }
            }
            if (video.size() + audio.size() > 0) js("NATT(" + v + "," + a + "," + s + ")");
        } catch (JSONException e) { /* testi sempre validi */ }
    }
    private static JSONObject voce(Tracks.Group g) throws JSONException {
        Format f = g.getTrackFormat(0);
        return new JSONObject().put("name", f.label == null ? "" : f.label).put("lang", f.language == null ? "" : f.language).put("on", g.isSelected()).put("cc", f.sampleMimeType != null && f.sampleMimeType.contains("cea"));
    }

    private void scegli(String tipo, int i) {
        if (p == null) return;
        androidx.media3.common.TrackSelectionParameters.Builder b = p.getTrackSelectionParameters().buildUpon();
        if (tipo.equals("v")) {
            b.clearOverridesOfType(C.TRACK_TYPE_VIDEO);
            if (i >= 0 && i < video.size()) b.addOverride(new TrackSelectionOverride(((Tracks.Group) video.get(i)[0]).getMediaTrackGroup(), (Integer) video.get(i)[1]));
        } else if (tipo.equals("a")) {
            if (i >= 0 && i < audio.size()) b.setOverrideForType(new TrackSelectionOverride(audio.get(i).getMediaTrackGroup(), 0));
        } else {
            b.clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT, i < 0 || i >= testi.size());
            if (i >= 0 && i < testi.size()) b.setOverrideForType(new TrackSelectionOverride(testi.get(i).getMediaTrackGroup(), 0));
            else js("NATC('')");
        }
        p.setTrackSelectionParameters(b.build());
    }

    @Override public void onCues(CueGroup g) {
        StringBuilder s = new StringBuilder();
        for (Cue c : g.cues) if (c.text != null) { if (s.length() > 0) s.append('\n'); s.append(c.text); }
        if (!s.toString().equals(testo)) { testo = s.toString(); js("NATC(" + JSONObject.quote(testo) + ")"); }
    }

    @Override public void onPlayerError(PlaybackException e) {
        if (e.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW && p != null) { p.seekToDefaultPosition(); p.prepare(); return; }
        int http = 0;
        for (Throwable x = e; x != null; x = x.getCause()) if (x instanceof HttpDataSource.InvalidResponseCodeException) { http = ((HttpDataSource.InvalidResponseCodeException) x).responseCode; break; }
        js("NATE(" + JSONObject.quote(e.getErrorCodeName()) + "," + http + ")");
    }

    /** La TV italiana e' a 25/50 immagini: con l'uscita a 60 Hz alcune restano piu' a lungo delle altre e si vedono scatti. */
    private void uscita(int voluti) {
        if (Build.VERSION.SDK_INT < 23 || voluti == hz) return;
        Display d = getWindowManager().getDefaultDisplay();
        Display.Mode ora = d.getMode(), scelto = null;
        for (Display.Mode m : d.getSupportedModes())
            if (m.getPhysicalWidth() == ora.getPhysicalWidth() && m.getPhysicalHeight() == ora.getPhysicalHeight() && Math.abs(m.getRefreshRate() - voluti) < .6f
                && (scelto == null || Math.abs(m.getRefreshRate() - voluti) < Math.abs(scelto.getRefreshRate() - voluti))) scelto = m;
        if (scelto == null) return;
        hz = voluti;
        WindowManager.LayoutParams l = getWindow().getAttributes();
        l.preferredDisplayModeId = scelto.getModeId();
        getWindow().setAttributes(l);
    }

    // ---- telecomando ----
    private static int codice(int k) {
        if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) return 48 + k - KeyEvent.KEYCODE_0;
        if (k >= KeyEvent.KEYCODE_NUMPAD_0 && k <= KeyEvent.KEYCODE_NUMPAD_9) return 48 + k - KeyEvent.KEYCODE_NUMPAD_0;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_UP: return 38;
            case KeyEvent.KEYCODE_DPAD_DOWN: return 40;
            case KeyEvent.KEYCODE_DPAD_LEFT: return 37;
            case KeyEvent.KEYCODE_DPAD_RIGHT: return 39;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: case KeyEvent.KEYCODE_BUTTON_A: return 13;
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_ESCAPE: case KeyEvent.KEYCODE_BUTTON_B: return 10009;
            case KeyEvent.KEYCODE_CHANNEL_UP: case KeyEvent.KEYCODE_PAGE_UP: case KeyEvent.KEYCODE_MEDIA_NEXT: return 427;
            case KeyEvent.KEYCODE_CHANNEL_DOWN: case KeyEvent.KEYCODE_PAGE_DOWN: case KeyEvent.KEYCODE_MEDIA_PREVIOUS: return 428;
            case KeyEvent.KEYCODE_MENU: case KeyEvent.KEYCODE_PROG_GREEN: case KeyEvent.KEYCODE_CAPTIONS: return 404;
            case KeyEvent.KEYCODE_PROG_RED: case KeyEvent.KEYCODE_BOOKMARK: return 403;
            case KeyEvent.KEYCODE_GUIDE: return 458;
            case KeyEvent.KEYCODE_INFO: return 457;
        }
        return 0;
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = codice(e.getKeyCode());
        if (k == 0 || web == null) return super.dispatchKeyEvent(e);
        if (!pronta) { if (k == 10009 && e.getAction() == KeyEvent.ACTION_UP) finish(); return true; }
        if (k == 10009 && e.getRepeatCount() > 0) return true;
        js("TASTO('" + (e.getAction() == KeyEvent.ACTION_DOWN ? "keydown" : "keyup") + "'," + k + ")");
        return true;
    }

    // ---- vita dell'app ----
    private void intero() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onWindowFocusChanged(boolean si) { super.onWindowFocusChanged(si); if (si) intero(); }
    @Override protected void onStart() {
        super.onStart();
        davanti = aperta = true;
        attivo = true; intero(); wifi.via();
        if (web != null) { web.onResume(); js("NATV(1)"); }
    }
    @Override protected void onStop() {
        davanti = false;
        attivo = false;
        wifi.basta();
        js("NATV(0)");
        ferma();
        if (p != null) { p.release(); p = null; }
        if (web != null) web.onPause();
        super.onStop();
    }
    @Override protected void onDestroy() { if (web != null) { base.removeView(web); web.destroy(); web = null; } super.onDestroy(); }
}
