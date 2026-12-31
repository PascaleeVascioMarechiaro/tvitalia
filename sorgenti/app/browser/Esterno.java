package it.tvitalia.siti;

import android.app.Activity;
import android.content.Intent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.geckoview.GeckoResult;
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
    public static String casa(Activity a) {
        try {
            JSONArray l = Lista.siti(a); if (l.length() == 0) return ""; StringBuilder s = new StringBuilder("<h2>I tuoi siti</h2><div class=g>");
            for (int i = 0; i < l.length(); i++) { JSONObject x = l.optJSONObject(i); if (x != null) s.append("<a href=\"").append(html(x.optString("u"))).append("\">").append(html(x.optString("n"))).append("<small>").append(html(Lista.host(x.optString("u")))).append("</small></a>"); }
            return s.append("</div>").toString();
        } catch (RuntimeException e) { return ""; }
    }

    // ---- uBlock interno, ritoccato da ubo.py ----
    private static final String UBO = "uBlock0@raymondhill.net", VERSIONE = "1.78.2.1", QUI = "resource://android/assets/ubo/";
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
}
