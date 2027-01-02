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
    /** Il foglio arriva solo da un'apertura normale dell'app, mai insieme a un link: una pagina web non lo puo' cambiare. */
    public static void intento(Activity a, Intent i) {
        try { String u = i == null || i.getData() != null || !Intent.ACTION_MAIN.equals(i.getAction()) ? null : i.getStringExtra("lista"); if (u != null) { if (u.isEmpty()) Lista.collega(a, ""); else if ((u = Lista.indirizzo(u)) != null) Lista.collega(a, u); } } catch (RuntimeException e) { /* intento strano: resta il foglio di prima */ }
        rileggi(a);
    }
    private static void rileggi(final Activity a) {
        Lista.aggiorna(a, new Lista.Fatto() { public void fatto(boolean cambiata, String e) { if (cambiata) a.runOnUiThread(new Runnable() { public void run() { rifai(a); } }); } });
    }
    /** Se si sta ancora guardando la pagina iniziale la si ridisegna con la lista nuova. */
    private static void rifai(Activity a) {
        try { if (a.isFinishing()) return; Field p = a.getClass().getDeclaredField("pronto"); p.setAccessible(true); if (!p.getBoolean(a)) return; Field c = a.getClass().getDeclaredField("cor"); c.setAccessible(true); Object s = c.get(a); if (s == null) return; Field u = s.getClass().getDeclaredField("url"); u.setAccessible(true); if (!"".equals(u.get(s))) return; Method m = a.getClass().getDeclaredMethod("casa"); m.setAccessible(true); m.invoke(a); }
        catch (Exception e) { /* si vedra' alla prossima apertura */ }
    }
    private static String html(String t) { return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;"); }
    /** Le pagine della volta scorsa restano in «Pagine aperte»: quelle vuote no. */
    public static void schede(Activity a) {
        try { android.content.SharedPreferences p = a.getSharedPreferences("p", 0); JSONArray v = new JSONArray(p.getString("schede", "[]")), o = new JSONArray(); java.util.Set<String> visti = new java.util.HashSet<String>(); for (int i = v.length() - 1; i >= 0 && o.length() < 8; i--) { JSONObject x = v.optJSONObject(i); if (x != null && !x.optString("u").isEmpty() && visti.add(x.optString("u"))) o.put(x); } JSONArray q = new JSONArray(); for (int i = o.length() - 1; i >= 0; i--) q.put(o.get(i)); p.edit().putString("schede", q.toString()).apply(); } catch (Exception e) { /* restano com'erano */ }
    }
    /** Perche' il browser si e' chiuso da solo negli ultimi due giorni, come lo racconta Android: e' l'unico modo di saperlo senza attaccare il box a un computer. */
    private static String guasto(Activity a) {
        if (android.os.Build.VERSION.SDK_INT < 30) return "";
        try { for (android.app.ApplicationExitInfo x : ((android.app.ActivityManager) a.getSystemService(android.content.Context.ACTIVITY_SERVICE)).getHistoricalProcessExitReasons(null, 0, 20)) {
            int r = x.getReason(); if (System.currentTimeMillis() - x.getTimestamp() > 2 * 864e5) continue; String n = x.getProcessName(); boolean pagina = n.contains(":"); if (x.getImportance() > 200 && r == 3) continue;
            String p = r == 3 ? "memoria finita" : r == 4 ? "errore dell\u2019app" : r == 5 ? "errore del motore" : r == 6 ? "non rispondeva" : r == 7 ? "non partito" : r == 9 ? "troppa memoria" : r == 2 && !pagina ? "chiuso dal sistema" : ""; if (p.isEmpty()) continue; String d = x.getDescription();
            return "<p>Ultima chiusura da sola: " + html(new java.text.SimpleDateFormat("d/M HH:mm", java.util.Locale.ITALY).format(new java.util.Date(x.getTimestamp())) + ", " + (pagina ? n.substring(n.indexOf(':') + 1) : "browser") + ", " + p + ", segnale " + x.getStatus() + ", " + x.getPss() / 1024 + " MB" + (d == null || d.isEmpty() ? "" : " (" + (d.length() > 120 ? d.substring(0, 120) : d) + ")")) + "</p>"; } } catch (RuntimeException e) { /* non si sa */ }
        return "";
    }
    public static String casa(Activity a) { return guasto(a) + siti(a); }
    private static String siti(Activity a) {
        try {
            JSONArray l = Lista.siti(a); if (l.length() == 0) return AIUTO; StringBuilder s = new StringBuilder("<h2>I tuoi siti</h2><div class=g>");
            for (int i = 0; i < l.length(); i++) { JSONObject x = l.optJSONObject(i); if (x != null) s.append("<a href=\"").append(html(x.optString("u"))).append("\">").append(html(x.optString("n"))).append("<small>").append(html(Lista.host(x.optString("u")))).append("</small></a>"); }
            return s.append("</div>").append(AIUTO).toString();
        } catch (RuntimeException e) { return AIUTO; }
    }

    // ---- uBlock interno, ritoccato da ubo.py ----
    private static final String UBO = "uBlock0@raymondhill.net", VERSIONE = "1.78.2.3", QUI = "resource://android/assets/ubo/";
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
    private static final String AIUTO = "<p style=\"opacity:.75\">Per i tasti del browser: tieni premuto Indietro, poi frecce e OK.</p>";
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
    private static boolean fuori, premuto, detto;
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
        try { if (!(Boolean) campo(a, "tv")) return; for (String p : new String[]{"ui.primaryPointerCapabilities", "ui.allPointerCapabilities"}) org.mozilla.geckoview.GeckoPreferenceController.setGeckoPref(p, Integer.valueOf(6), 0); } catch (Exception e) { android.util.Log.e("Prova", "puntatore", e); }
    }
}
