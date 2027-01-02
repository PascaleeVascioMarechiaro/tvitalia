package it.tvitalia.siti;

import android.app.Activity;
import android.content.Intent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.PanZoomController;
import org.mozilla.geckoview.WebExtension;
import org.mozilla.geckoview.WebExtensionController;

/** Nel browser completo: la pagina iniziale mostra i siti dello stesso foglio Google di TV Italia, che passa l'indirizzo quando lo apre. */
public final class Esterno {
    private Esterno() { }
    static String errore = ""; private static long letto;
    /** Il foglio arriva solo da un'apertura normale dell'app, mai insieme a un link: una pagina web non lo puo' cambiare. */
    public static void intento(Activity a, Intent i) {
        try { String u = i == null || i.getData() != null || !Intent.ACTION_MAIN.equals(i.getAction()) ? null : i.getStringExtra("lista"); if (u != null) { if (u.isEmpty()) Lista.collega(a, ""); else if ((u = Lista.indirizzo(u)) != null) Lista.collega(a, u); } } catch (RuntimeException e) { /* intento strano: resta il foglio di prima */ }
        if (i != null && i.getData() == null) uscita.eredita(a, i.getIntExtra("modo", 0)); attacca(a); rileggi(a);
    }
    static void rileggi(final Activity a) {
        letto = android.os.SystemClock.elapsedRealtime();
        Lista.aggiorna(a, new Lista.Fatto() { public void fatto(final boolean cambiata, final String e) { a.runOnUiThread(new Runnable() { public void run() { boolean altro = !e.equals(errore); errore = e; if (cambiata) senza(a); if (cambiata || altro) rifai(a); } }); } });
    }

    // ---- la pagina iniziale, sopra il motore ----
    private static Casa casa; private static Activity di; private static String daAprire; private static android.widget.TextView avviso; private static JSONObject avvisato; private static long avvisoDa; private static boolean avvOk, avvIndietro;
    private static Casa casa(Activity a) { return di == a ? casa : null; }
    private static boolean davanti(Activity a) { Casa c = casa(a); return c != null && c.getVisibility() == android.view.View.VISIBLE; }
    private static void rifai(Activity a) { if (!a.isFinishing() && davanti(a)) casa.rifai(); }
    /** Lo schermo del browser e' appena stato costruito. */
    public static void schermo(Activity a) {
        try {
            di = a; casa = new Casa(a); android.widget.FrameLayout f = (android.widget.FrameLayout) campo(a, "root"); f.addView(casa, 1, new android.widget.FrameLayout.LayoutParams(-1, -1)); casa.rifai();
            float d = a.getResources().getDisplayMetrics().density; avviso = new android.widget.TextView(a); avviso.setVisibility(android.view.View.GONE); avviso.setTextColor(0xff0a2a25); avviso.setTextSize(17); avviso.setMaxLines(5); avviso.setPadding(Math.round(18 * d), Math.round(12 * d), Math.round(18 * d), Math.round(12 * d)); android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(0xf5dcbf82); g.setCornerRadius(14 * d); avviso.setBackground(g); avviso.setMaxWidth(Math.round(320 * d)); avviso.setElevation(20 * d);
            android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(-2, -2, android.view.Gravity.TOP | android.view.Gravity.RIGHT); p.setMargins(0, Math.round(24 * d), Math.round(24 * d), 0); f.addView(avviso, p);
        } catch (Exception e) { casa = null; android.util.Log.e("Prova", "casa", e); }
    }
    /** Il browser ridisegna la barra a ogni cambio di pagina: e' il momento di far comparire o sparire la pagina iniziale. */
    public static void barra(Activity a) {
        Casa c = casa(a); if (c == null) return;
        try {
            Object k = campo(a, "cor"); boolean si = k == null || "".equals(campo(k, "url")) && !(Boolean) campo(k, "privata"), era = c.getVisibility() == android.view.View.VISIBLE;
            if (si == era) return; if (!si) { c.setVisibility(android.view.View.GONE); ((android.view.View) campo(a, "gv")).requestFocus(); return; }
            scendi(a, false); chiama(campo(a, "punt"), "nascondi", new Class<?>[0]); c.setVisibility(android.view.View.VISIBLE); c.inizio(); if (android.os.SystemClock.elapsedRealtime() - letto > 60000) rileggi(a);
        } catch (Exception e) { c.setVisibility(android.view.View.GONE); android.util.Log.e("Prova", "barra", e); }
    }
    /** Le pagine della volta scorsa restano in «Pagine aperte»: quelle vuote no. */
    public static void schede(Activity a) {
        try { android.content.SharedPreferences p = a.getSharedPreferences("p", 0); JSONArray v = new JSONArray(p.getString("schede", "[]")), o = new JSONArray(); java.util.Set<String> visti = new java.util.HashSet<String>(); for (int i = v.length() - 1; i >= 0 && o.length() < 8; i--) { JSONObject x = v.optJSONObject(i); if (x != null && !x.optString("u").isEmpty() && visti.add(x.optString("u"))) o.put(x); } JSONArray q = new JSONArray(); for (int i = o.length() - 1; i >= 0; i--) q.put(o.get(i)); p.edit().putString("schede", q.toString()).apply(); } catch (Exception e) { /* restano com'erano */ }
    }
    /** Il motore e l'adblock sono pronti. */
    public static void pronto(Activity a) { String u = daAprire; daAprire = null; if (u != null) apri(a, u); rifai(a); }
    static boolean attende(Activity a) { return daAprire != null; }
    static void apri(Activity a, String u) {
        try {
            if (!(Boolean) campo(a, "pronto")) { daAprire = u; rifai(a); return; }
            if (davanti(a)) chiama(a, "vai", new Class<?>[]{String.class}, u); else chiama(a, "apri", new Class<?>[]{String.class, boolean.class, boolean.class}, u, false, true);
        } catch (Exception e) { android.util.Log.e("Prova", "apri", e); }
    }
    static void menu(Activity a, String quale) { try { chiama(a, quale, new Class<?>[0]); } catch (Exception e) { android.util.Log.e("Prova", "menu", e); } }
    static boolean siTorna(Activity a) { try { Object k = campo(a, "cor"); return k != null && (Boolean) campo(k, "indietro"); } catch (Exception e) { return false; } }
    static void torna(Activity a) { try { ((GeckoSession) campo(campo(a, "cor"), "s")).goBack(); } catch (Exception e) { android.util.Log.e("Prova", "torna", e); } }
    static int pagine(Activity a) {
        try { int n = 0; if (!(Boolean) campo(a, "pronto")) return new JSONArray(a.getSharedPreferences("p", 0).getString("schede", "[]")).length(); for (Object k : (java.util.List<?>) campo(a, "schede")) if (!"".equals(campo(k, "url"))) n++; return n; } catch (Exception e) { return 0; }
    }
    private static JSONArray lista(Activity a, String k) { try { return (JSONArray) chiama(a, "lista", new Class<?>[]{String.class}, k); } catch (Exception e) { return new JSONArray(); } }
    /** Con il foglio collegato i preferiti messi di fabbrica non si mostrano piu'. */
    static JSONArray preferiti(Activity a, boolean senzaSemi) {
        JSONArray v = lista(a, "preferiti"); if (!senzaSemi) return v; java.util.Set<String> semi = new java.util.HashSet<String>(); try { for (String[] x : (String[][]) campo(a, "INIZIALI")) semi.add(x[1]); } catch (Exception e) { return v; }
        JSONArray o = new JSONArray(); for (int i = 0; i < v.length(); i++) if (v.optJSONObject(i) != null && !semi.contains(v.optJSONObject(i).optString("u"))) o.put(v.optJSONObject(i)); return o;
    }
    static JSONArray recenti(Activity a) { return lista(a, "cronologia"); }
    static void togli(Activity a, String lista, String u) {
        try {
            if (lista.equals("mandati")) Lista.togli(a, lista, u);
            else { java.util.List<Object> o = new java.util.ArrayList<Object>(); JSONArray v = lista(a, lista); for (int i = 0; i < v.length(); i++) if (v.optJSONObject(i) != null && !v.optJSONObject(i).optString("u").equals(u)) o.add(v.optJSONObject(i)); chiama(a, "salvaLista", new Class<?>[]{String.class, java.util.List.class}, lista, o); }
            dice(a, "Tolto"); rifai(a);
        } catch (Exception e) { android.util.Log.e("Prova", "togli", e); }
    }
    private static void dice(Activity a, String t) { android.widget.Toast.makeText(a, t, android.widget.Toast.LENGTH_LONG).show(); }

    // ---- TV Italia: il foglio, il nome della TV e il telefono si collegano una volta sola ----
    private static final android.net.Uri TVI = android.net.Uri.parse("content://it.provaadblock.app.casa"); private static boolean attaccato; private static int aperte;
    private static android.os.Bundle tvItalia(android.content.Context c, String che, String cosa) { try { return c.getContentResolver().call(TVI, che, cosa, null); } catch (RuntimeException e) { return null; } }
    /** Con TV Italia sul box si usano il suo foglio e il suo codice: chi ha gia' abbinato il telefono alla TV non deve rifarlo. */
    private static boolean eredita(android.content.Context c) {
        android.os.Bundle b = tvItalia(c, "leggi", null); if (b == null) return false; String u = b.getString("lista", ""), k = b.getString("chiave", ""), n = b.getString("nome", ""); boolean altro = false;
        if (!u.equals(Lista.fonte(c)) && (u.isEmpty() || Lista.indirizzo(u) != null)) { Lista.collega(c, u); altro = true; }
        if (k.matches("[\\w-]{22}") && !k.equals(Lista.mem(c).getString("chiave", ""))) { Posta.ferma(); Lista.mem(c).edit().putString("chiave", k).apply(); altro = true; }
        if (!n.equals(Posta.nomeTv(c))) { Lista.mem(c).edit().putString("nomeTv", n).apply(); altro = true; } return altro;
    }
    private static void attacca(final Activity a) {
        if (attaccato) return; attaccato = true; final android.app.Application p = a.getApplication();
        Posta.copia = new Posta.Copia() { public void copia(final String che, final String cosa) { new Thread() { public void run() { tvItalia(p, che, cosa); } }.start(); } };
        Posta.navigatore = new Posta.Ascolto() { public void arriva(JSONObject m) { if (di != null) posta(di, m); } };
        Posta.davanti = new Posta.Davanti() { public JSONObject stato() { return pagina(); } };
        final Runnable via = new Runnable() { public void run() { if (aperte == 0) Posta.ferma(); } };
        p.registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            public void onActivityStarted(final Activity y) { aperte++; FILO.removeCallbacks(via); new Thread() { public void run() { final boolean altro = eredita(p); y.runOnUiThread(new Runnable() { public void run() { if (aperte == 0) return; Posta.avvia(p); if (altro) { rileggi(y); rifai(y); } } }); } }.start(); }
            public void onActivityStopped(Activity y) { aperte = Math.max(0, aperte - 1); if (aperte == 0) FILO.postDelayed(via, 3000); }
            public void onActivityDestroyed(Activity y) { if (di == y) { di = null; casa = null; avviso = null; avvisato = null; } }
            public void onActivityCreated(Activity y, android.os.Bundle b) { } public void onActivityResumed(Activity y) { } public void onActivityPaused(Activity y) { } public void onActivitySaveInstanceState(Activity y, android.os.Bundle b) { }
        });
    }
    private static JSONObject pagina() {
        try { Activity a = di; if (a == null) return null; Object k = campo(a, "cor"); if (k == null) return null; String u = (String) campo(k, "url"), t = (String) campo(k, "titolo"); return new JSONObject().put("u", u).put("n", u.isEmpty() ? "Browser TV" : t == null || t.isEmpty() ? Lista.host(u) : Lista.pulito(t)).put("video", campo(a, "suona")).put("semplice", true); } catch (Exception e) { return null; }
    }
    /** Quello che arriva dal telefono. Un sito si annuncia in un angolo e si apre solo con OK. */
    private static void posta(final Activity a, JSONObject m) {
        try {
            String c = m.optString("c");
            if (c.equals("sito")) { mostraAvviso(a); rifai(a); return; }
            if (c.equals("telefono")) { if (m.optBoolean("nuovo")) { String n = m.optString("n"); dice(a, (n.isEmpty() ? "Un telefono" : "Il telefono di " + n) + " \u00e8 abbinato a questa TV"); if (davanti(a)) casa.telefonoArrivato(); } return; }
            if (c.equals("foto")) { foto(a); return; }
            if (c.equals("tocca")) { android.view.View v = a.getWindow().getDecorView(); float x = (float) Math.max(0, Math.min(1, m.optDouble("x", 0))) * v.getWidth(), y = (float) Math.max(0, Math.min(1, m.optDouble("y", 0))) * v.getHeight(); long t = android.os.SystemClock.uptimeMillis(); for (int i = 0; i < 2; i++) { android.view.MotionEvent e = android.view.MotionEvent.obtain(t, t + i * 60, i, x, y, 0); e.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN); a.dispatchTouchEvent(e); e.recycle(); } }
            else if (c.equals("tasto")) {
                String k = m.optString("k"); final int t = k.equals("ok") ? 23 : k.equals("indietro") ? 4 : k.equals("su") ? 19 : k.equals("giu") ? 20 : k.equals("sx") ? 21 : k.equals("dx") ? 22 : 0, n = Math.max(1, Math.min(20, m.optInt("n", 1))); if (t == 0 || t == 23 && avvisato != null) return;
                if (davanti(a) || aperto(a)) for (int i = 0; i < (t >= 19 && t <= 22 ? Math.max(1, n / 3) : 1); i++) { premi(a, 0, t); premi(a, 1, t); } else { premi(a, 0, t); FILO.postDelayed(new Runnable() { public void run() { premi(a, 1, t); } }, t >= 19 && t <= 22 ? 70 * n : 60); }
            } else { rifai(a); return; }
            FILO.postDelayed(new Runnable() { public void run() { Posta.stato(a); } }, 1500);
        } catch (Exception e) { android.util.Log.e("Prova", "posta", e); }
    }
    private static void premi(Activity a, int che, int k) { long t = android.os.SystemClock.uptimeMillis(); a.dispatchKeyEvent(new android.view.KeyEvent(t, t, che, k, 0)); }
    private static final Runnable AVV_VIA = new Runnable() { public void run() { avvisato = null; if (avviso != null) avviso.setVisibility(android.view.View.GONE); } };
    private static void mostraAvviso(Activity a) {
        avvisato = Lista.nuovo(a); if (avvisato == null || avviso == null) { AVV_VIA.run(); return; } String da = avvisato.optString("da"); avviso.setText((da.isEmpty() ? "Ti mandano" : da + " ti manda") + "\n" + avvisato.optString("n") + "\nOK: apri. Indietro: dopo"); avviso.setVisibility(android.view.View.VISIBLE); avvisoDa = android.os.SystemClock.uptimeMillis(); FILO.removeCallbacks(AVV_VIA); FILO.postDelayed(AVV_VIA, 120000);
    }
    /** OK e Indietro valgono per l'avviso solo se sono stati premuti dopo che e' comparso. */
    private static boolean tastoAvviso(Activity a, int k, boolean giu, boolean primo) {
        boolean ok = k == 23 || k == 66 || k == 160, ind = k == 4; if (!ok && !ind) return false;
        if (giu) { if (!primo) return avvOk || avvIndietro; avvOk = avvIndietro = false; if (avvisato == null || android.os.SystemClock.uptimeMillis() - avvisoDa < 800) return false; if (ok) avvOk = true; else avvIndietro = true; return true; }
        if (ok && avvOk) { avvOk = false; JSONObject x = avvisato; AVV_VIA.run(); Lista.vistoTutti(a); if (x != null) { if (su) scendi(a, false); apri(a, x.optString("u")); } return true; }
        if (ind && avvIndietro) { avvIndietro = false; AVV_VIA.run(); Lista.vistoTutti(a); return true; } return false;
    }
    /** Un'immagine piccola della pagina, per chi aiuta da lontano. */
    private static void foto(final Activity a) throws Exception {
        if (davanti(a)) { android.view.View v = a.getWindow().getDecorView(); android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888); android.graphics.Canvas k = new android.graphics.Canvas(b); k.scale(640f / v.getWidth(), 360f / v.getHeight()); v.draw(k); spedisci(b); return; }
        final org.mozilla.geckoview.GeckoView g = (org.mozilla.geckoview.GeckoView) campo(a, "gv");
        g.capturePixels().accept(new GeckoResult.Consumer<android.graphics.Bitmap>() { public void accept(android.graphics.Bitmap p) { if (p == null) return; android.view.View v = a.getWindow().getDecorView(); int[] w = new int[2]; g.getLocationInWindow(w); android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(640, 360, android.graphics.Bitmap.Config.ARGB_8888); android.graphics.Canvas k = new android.graphics.Canvas(b); k.scale(640f / v.getWidth(), 360f / v.getHeight()); k.drawColor(0xff10231f); k.drawBitmap(p, null, new android.graphics.Rect(w[0], w[1], w[0] + g.getWidth(), w[1] + g.getHeight()), new android.graphics.Paint(2)); spedisci(b); } }, new GeckoResult.Consumer<Throwable>() { public void accept(Throwable e) { android.util.Log.e("Prova", "foto", e); } });
    }
    private static void spedisci(android.graphics.Bitmap b) { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 45, o); try { Posta.manda(new JSONObject().put("c", "foto").put("j", android.util.Base64.encodeToString(o.toByteArray(), android.util.Base64.NO_WRAP))); } catch (org.json.JSONException e) { /* niente */ } }

    private static final Uscita uscita = new Uscita();
    /** Messaggi della Sonda che interessano qui: a tutto schermo la TV va alla frequenza del video. */
    public static void sonda(Activity a, JSONObject m) { try { if (m.optString("t").equals("fps") && m.optBoolean("attiva") && (Boolean) campo(a, "pieno")) uscita.immagini(a, m.optDouble("fps", 0)); } catch (Exception e) { /* resta com'e' */ } }

    // ---- la colonna Adblock del foglio: dove c'e' scritto no, uBlock lascia stare quel sito ----
    private static WebExtension.Port porta;
    public static void porta(WebExtension.Port p) { porta = p; if (di != null) senza(di); }
    private static void senza(android.content.Context c) {
        WebExtension.Port p = porta; if (p == null) return; JSONArray v = Lista.siti(c), o = new JSONArray(); java.util.Set<String> h = new java.util.LinkedHashSet<String>(); for (int i = 0; i < v.length(); i++) { JSONObject x = v.optJSONObject(i); if (x != null && !x.optBoolean("a", true)) h.add(Lista.host(x.optString("u"))); } for (String x : h) o.put(x);
        try { p.postMessage(new JSONObject().put("senza", o)); } catch (Exception e) { android.util.Log.e("Prova", "senza", e); }
    }

    // ---- uBlock interno, ritoccato da ubo.py ----
    private static final String UBO = "uBlock0@raymondhill.net", VERSIONE = "1.78.2.2", QUI = "resource://android/assets/ubo/";
    private static WebExtension vecchio;
    private static boolean firmato(Activity a) { return a.getSharedPreferences("esterno", 0).getInt("uboFirmato", 0) == 6; }
    /** Le estensioni gia' installate, senza l'uBlock di prima: cosi' il browser accende quello interno. */
    public static java.util.List<WebExtension> filtra(Activity a, java.util.List<WebExtension> l) {
        if (l == null || firmato(a)) return l; java.util.List<WebExtension> o = new java.util.ArrayList<WebExtension>();
        for (WebExtension x : l) if (!UBO.equals(x.id) || x.isBuiltIn && VERSIONE.equals(x.metaData.version)) o.add(x); else if (!x.isBuiltIn) vecchio = x;
        return o;
    }
    /** Accende l'uBlock interno. Se non parte torna l'originale firmato, e ci si ricorda di non riprovare. false: ci pensa il browser come prima. */
    public static boolean ubo(final Activity a, int quale, final WebExtensionController k, final GeckoResult.Consumer<WebExtension> bene, final GeckoResult.Consumer<Throwable> male) {
        if (quale != 1 || firmato(a)) return false;
        final boolean[] detto = {false}; final android.os.Handler h = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable indietro = new Runnable() { public void run() {
            if (detto[0]) return; detto[0] = true; a.getSharedPreferences("esterno", 0).edit().putInt("uboFirmato", 6).apply();
            try {
                java.io.File f = new java.io.File(a.getCacheDir(), "ubo.xpi"); java.io.InputStream i = a.getAssets().open("xpi/ubo.xpi"); java.io.FileOutputStream o = new java.io.FileOutputStream(f);
                try { byte[] b = new byte[65536]; for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n); } finally { o.close(); i.close(); }
                k.install("file://" + f.getAbsolutePath(), "install-from-file").accept(bene, male);
            } catch (Exception e) { male.accept(e); }
        } };
        final GeckoResult.Consumer<Throwable> errore = new GeckoResult.Consumer<Throwable>() { public void accept(Throwable e) { android.util.Log.e("Prova", "uBlock interno", e); indietro.run(); } };
        final Runnable metti = new Runnable() { public void run() {
            k.ensureBuiltIn(QUI, UBO).accept(new GeckoResult.Consumer<WebExtension>() { public void accept(WebExtension x) { if (detto[0]) return; if (x == null) { indietro.run(); return; } detto[0] = true; h.removeCallbacks(indietro); vecchio = null; bene.accept(x); } }, errore);
        } };
        h.postDelayed(indietro, 40000);
        if (vecchio == null) metti.run(); else k.uninstall(vecchio).accept(new GeckoResult.Consumer<Void>() { public void accept(Void v) { metti.run(); } }, errore);
        return true;
    }

    // ---- telecomando: dalla pagina ai tasti del browser, e scorrimento ----
    private static final java.util.Map<String, Field> CAMPI = new java.util.HashMap<String, Field>();
    private static Object campo(Object o, String n) throws Exception {
        String k = o.getClass().getName() + "." + n; Field f = CAMPI.get(k); if (f == null) { f = o.getClass().getDeclaredField(n); f.setAccessible(true); CAMPI.put(k, f); } return f.get(o);
    }
    private static Object chiama(Object o, String n, Class<?>[] t, Object... v) throws Exception { Method m = o.getClass().getDeclaredMethod(n, t); m.setAccessible(true); return m.invoke(o, v); }
    private static boolean aperto(Activity a) throws Exception { return (Boolean) chiama(a, "aperto", new Class<?>[0]); }
    private static final android.os.Handler FILO = new android.os.Handler(android.os.Looper.getMainLooper());
    private static Runnable attesa; private static boolean lungo, su, sulBordo; private static int scelto; private static android.view.View segnato;
    private static java.util.List<android.view.View> tasti(Activity a) throws Exception {
        android.view.ViewGroup b = (android.view.ViewGroup) campo(a, "barra"); java.util.List<android.view.View> l = new java.util.ArrayList<android.view.View>();
        for (int i = 0; i < b.getChildCount(); i++) if (b.getChildAt(i).getVisibility() == android.view.View.VISIBLE) l.add(b.getChildAt(i)); return l;
    }
    /** La cornice sul tasto scelto si disegna sopra: il fuoco di Android sparisce quando si e' appena usato il puntatore. */
    private static void segna(Activity a, int n) throws Exception {
        java.util.List<android.view.View> l = tasti(a); if (segnato != null) segnato.setForeground(null); segnato = null; if (l.isEmpty()) return; scelto = (n + l.size()) % l.size(); segnato = l.get(scelto);
        float d = a.getResources().getDisplayMetrics().density; android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(0x553DD6A3); g.setCornerRadius(10 * d); g.setStroke(Math.round(3 * d), 0xFFFFFFFF); segnato.setForeground(g);
        if (segnato.getContentDescription() != null) segnato.announceForAccessibility(segnato.getContentDescription());
    }
    private static void sali(final Activity a) {
        try {
            if (a.isFinishing() || !(Boolean) campo(a, "pronto") || aperto(a)) return;
            if ((Boolean) campo(a, "pieno")) { Object k = campo(a, "cor"); if (k != null) ((GeckoSession) campo(k, "s")).exitFullScreen(); FILO.postDelayed(new Runnable() { public void run() { try { if (!(Boolean) campo(a, "pieno")) sali(a); } catch (Exception e) { /* resta nella pagina */ } } }, 700); return; }
            chiama(campo(a, "punt"), "nascondi", new Class<?>[0]); ((android.view.View) campo(a, "campo")).clearFocus(); su = true; segna(a, 0);
        } catch (Exception e) { su = false; android.util.Log.e("Prova", "tasti", e); }
    }
    private static void scendi(Activity a, boolean fuoco) { su = false; if (segnato != null) segnato.setForeground(null); segnato = null; if (fuoco) try { ((android.view.View) campo(a, "gv")).requestFocus(); } catch (Exception e) { /* non serve */ } }
    /** Guarda ogni tasto prima del browser. true: l'ha gia' usato. Indietro tenuto premuto porta ai tasti in alto; li' frecce, OK, e Giu' o Indietro per tornare alla pagina. */
    public static boolean tasto(final Activity a, android.view.KeyEvent e) {
        try {
            int k = e.getKeyCode(); boolean giu = e.getAction() == android.view.KeyEvent.ACTION_DOWN, primo = giu && e.getRepeatCount() == 0;
            if (tastoAvviso(a, k, giu, primo)) return true;
            if (davanti(a) && !aperto(a) && !((android.view.View) campo(a, "trova")).isShown()) {
                if (casa.tasto(e)) return true;
                if (k == android.view.KeyEvent.KEYCODE_BACK) { if (!giu && indCasa) { chiama(a, "salva", new Class<?>[0]); a.moveTaskToBack(true); } indCasa = primo || giu && indCasa; return true; }
                if (k == android.view.KeyEvent.KEYCODE_BOOKMARK) { if (primo) menu(a, "apriMenu"); return true; }
                return false;
            }
            if (k != android.view.KeyEvent.KEYCODE_BACK) indCasa = false;
            if (su && (aperto(a) || (Boolean) campo(a, "pieno"))) scendi(a, false);
            if (k == android.view.KeyEvent.KEYCODE_BACK) {
                if (primo) { lungo = false; if (attesa != null) FILO.removeCallbacks(attesa); attesa = null; if (!su && !aperto(a)) { attesa = new Runnable() { public void run() { attesa = null; lungo = true; sali(a); } }; FILO.postDelayed(attesa, 600); } return su; }
                if (giu) return su || lungo;
                if (attesa != null) { FILO.removeCallbacks(attesa); attesa = null; }
                if (lungo) { lungo = false; return true; }
                if (su) { scendi(a, true); return true; }
                return false;
            }
            if (k == android.view.KeyEvent.KEYCODE_BOOKMARK) { if (primo) { if (su) scendi(a, true); else sali(a); } return true; }
            if (!su && primo && !detto && k >= 19 && k <= 22 && (Boolean) campo(a, "pronto")) { detto = true; android.content.SharedPreferences q = a.getSharedPreferences("esterno", 0); int n = q.getInt("aiuto", 0); if (n < 4) { q.edit().putInt("aiuto", n + 1).apply(); android.widget.Toast.makeText(a, "Per i tasti del browser tieni premuto Indietro", android.widget.Toast.LENGTH_LONG).show(); } }
            if (!su) { if (primo && k == android.view.KeyEvent.KEYCODE_DPAD_UP) fuori = sulBordo; return false; }
            boolean ok = k == android.view.KeyEvent.KEYCODE_DPAD_CENTER || k == android.view.KeyEvent.KEYCODE_ENTER || k == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER;
            if (k == android.view.KeyEvent.KEYCODE_DPAD_LEFT || k == android.view.KeyEvent.KEYCODE_DPAD_RIGHT) { if (giu) segna(a, scelto + (k == android.view.KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1)); return true; }
            if (k == android.view.KeyEvent.KEYCODE_DPAD_UP) return true;
            if (k == android.view.KeyEvent.KEYCODE_DPAD_DOWN) { if (!giu) scendi(a, true); return true; }
            if (ok) { if (!giu && premuto) { premuto = false; android.view.View v = segnato, c = (android.view.View) campo(a, "campo"); scendi(a, v != c); if (v == c) chiama(a, "tastiera", new Class<?>[]{android.view.View.class}, v); else if (v != null) v.performClick(); } else if (primo) premuto = true; return true; }
            return false;
        } catch (Exception x) { su = false; android.util.Log.e("Prova", "tasto", x); return false; }
    }
    private static boolean fuori, premuto, detto, indCasa;
    /** Il puntatore sale: al bordo della pagina si ferma e la pagina scorre. Se li' si preme di nuovo Su, esce verso i tasti. true: resta nella pagina. */
    public static boolean argine(int dy, float y, float nuovo, float bordo) {
        if (dy > 0 || nuovo > bordo + 1) { sulBordo = false; fuori = false; return false; }
        if (dy == 0) return false;
        if (y < bordo - 1 || fuori) return false;
        sulBordo = true; return true;
    }
    /** Scorre quello che sta sotto il puntatore, come la rotella del mouse: Spotify e molte finestre scorrono dentro un riquadro, e muovere la pagina intera li' non fa niente. */
    public static void scorri(Activity a, float dx, float dy) {
        try {
            Object k = campo(a, "cor"); if (k == null) return; GeckoSession s = (GeckoSession) campo(k, "s"); if (!s.isOpen()) return; PanZoomController z = s.getPanZoomController();
            if (dx != 0) z.scrollBy(org.mozilla.geckoview.ScreenLength.fromPixels(dx), org.mozilla.geckoview.ScreenLength.fromPixels(0), 1);
            if (dy == 0) return;
            android.view.View g = (android.view.View) campo(a, "gv"); float x = (Float) campo(campo(a, "punt"), "x"), f = z.getScrollFactor(); if (x < 0) x = g.getWidth() / 2f; if (f <= 0) f = 64;
            android.view.MotionEvent.PointerProperties p = new android.view.MotionEvent.PointerProperties(); p.id = 0; p.toolType = android.view.MotionEvent.TOOL_TYPE_MOUSE;
            android.view.MotionEvent.PointerCoords c = new android.view.MotionEvent.PointerCoords(); c.x = x; c.y = g.getHeight() / 2f; c.setAxisValue(android.view.MotionEvent.AXIS_VSCROLL, -dy / f); long t = android.os.SystemClock.uptimeMillis();
            android.view.MotionEvent m = android.view.MotionEvent.obtain(t, t, android.view.MotionEvent.ACTION_SCROLL, 1, new android.view.MotionEvent.PointerProperties[]{p}, new android.view.MotionEvent.PointerCoords[]{c}, 0, 0, 1, 1, 0, 0, android.view.InputDevice.SOURCE_MOUSE, 0);
            z.onMotionEvent(m); m.recycle();
        } catch (Exception e) { android.util.Log.e("Prova", "scorri", e); }
    }
    /** Il browser ha un puntatore: dirlo ai siti fa comparire i tasti che si vedono solo passandoci sopra, come il play di Spotify. */
    public static void puntatore(Activity a) {
        try { String no = Formati.no(); if (no.contains("av1")) org.mozilla.geckoview.GeckoPreferenceController.setGeckoPref("media.av1.enabled", Boolean.FALSE, 0); if (no.contains("vp")) org.mozilla.geckoview.GeckoPreferenceController.setGeckoPref("media.mediasource.vp9.enabled", Boolean.FALSE, 0); } catch (Exception e) { android.util.Log.e("Prova", "formati", e); }
        try { if (!(Boolean) campo(a, "tv")) return; for (String p : new String[]{"ui.primaryPointerCapabilities", "ui.allPointerCapabilities"}) org.mozilla.geckoview.GeckoPreferenceController.setGeckoPref(p, Integer.valueOf(6), 0); } catch (Exception e) { android.util.Log.e("Prova", "puntatore", e); }
    }
}
