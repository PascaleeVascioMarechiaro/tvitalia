package it.tvitalia.siti;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Application;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** La pagina Siti di TV Italia vista dal lato del box: la pagina chiede, qui si risponde. Quando cambia qualcosa si chiama NATS() nella pagina. */
public final class Pagina implements Posta.Ascolto {
    private final Activity a; private final Context c; private final WebView web; private volatile String errore = "", qr = "", qrDi = "";
    private static int davanti; private static boolean ascolta;
    public Pagina(Activity x, WebView w) {
        a = x; c = x.getApplicationContext(); web = w; Posta.pagina = this;
        // il collegamento col telefono vive solo mentre TV Italia (o il suo browser) e' sullo schermo
        if (!ascolta) { ascolta = true; final Handler h = new Handler(Looper.getMainLooper()); final Runnable via = new Runnable() { public void run() { if (davanti == 0) Posta.ferma(); } };
            ((Application) c).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityStarted(Activity y) { davanti++; if (rotta) { rotta = false; y.recreate(); } h.removeCallbacks(via); Posta.avvia(y); } public void onActivityStopped(Activity y) { davanti = Math.max(0, davanti - 1); if (davanti == 0) h.postDelayed(via, 5000); }
                public void onActivityCreated(Activity y, Bundle b) { } public void onActivityResumed(Activity y) { } public void onActivityPaused(Activity y) { } public void onActivitySaveInstanceState(Activity y, Bundle b) { } public void onActivityDestroyed(Activity y) { }
            }); }
        rileggi();
        // le liste si scaricano a TV gia' avviata e tranquilla, cosi' il primo sito si apre col blocco completo
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { Adblock.anticipa(c); } }, 45000);
    }
    private void cambiato() { a.runOnUiThread(new Runnable() { public void run() { try { web.evaluateJavascript("window.NATS&&NATS()", null); } catch (RuntimeException e) { /* pagina chiusa */ } } }); }
    @Override public void arriva(JSONObject m) { cambiato(); }

    /** Rilegge il foglio Google. */
    @JavascriptInterface public void rileggi() { Lista.aggiorna(c, new Lista.Fatto() { public void fatto(boolean x, String e) { boolean y = !e.equals(errore); errore = e; if (x || y) cambiato(); } }); }
    @JavascriptInterface public String siti() {
        try { String i = Posta.indirizzo(c); if (!i.equals(qrDi)) { qr = Qr.svg(i); qrDi = i; }
            return new JSONObject().put("foglio", !Lista.fonte(c).isEmpty()).put("siti", Lista.siti(c)).put("mandati", Lista.leggi(c, "mandati")).put("aggiunti", Lista.leggi(c, "aggiunti")).put("adblock", Lista.adblock(c)).put("errore", errore).put("qr", qr).put("guasto", guasto(c)).put("nome", Posta.nomeTv(c)).put("telefoni", Lista.leggi(c, "telefoni")).put("rete", Posta.collegata()).toString();
        } catch (JSONException e) { return "{}"; }
    }
    private static boolean rotta;
    /** La pagina di TV Italia e' stata chiusa da Android per fare posto. Se c'e' un'altra app davanti si rifa' al ritorno: rifarla subito faceva ripartire il canale sotto al sito. */
    public static void rinasci(Activity a) { if (davanti > 0) a.recreate(); else rotta = true; }
    /** Perche' il browser interno o TV Italia si sono chiusi da soli negli ultimi due giorni, come lo racconta Android. */
    private static String guasto(Context c) {
        if (android.os.Build.VERSION.SDK_INT < 30) return "";
        try { for (android.app.ApplicationExitInfo x : ((android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getHistoricalProcessExitReasons(null, 0, 12)) {
            int r = x.getReason(); if (System.currentTimeMillis() - x.getTimestamp() > 2 * 864e5) continue; boolean fuori = x.getImportance() > 200;
            String p = r == 3 ? "memoria finita" : r == 4 ? "errore dell\u2019app" : r == 5 ? "errore interno" : r == 6 ? "non rispondeva" : r == 9 ? "troppa memoria" : ""; if (p.isEmpty() || fuori && r == 3) continue;
            String d = x.getDescription(); return new java.text.SimpleDateFormat("d/M HH:mm", java.util.Locale.ITALY).format(new java.util.Date(x.getTimestamp())) + ", " + (x.getProcessName().endsWith(":siti") ? "browser" : x.getProcessName().contains("sandbox") ? "pagina web" : "TV Italia") + ": " + p + (d == null || d.isEmpty() ? "" : " (" + (d.length() > 90 ? d.substring(0, 90) : d) + ")"); } } catch (RuntimeException e) { /* non si sa */ } return "";
    }
    @JavascriptInterface public void apri(String u, String n) { apri(a, u, n); }
    static void apri(Activity a, String u, String n) { String x = Lista.indirizzo(u); if (x == null) return; vistoTutti(a); a.startActivity(new Intent(a, Navigatore.class).putExtra("u", x).putExtra("n", n).putExtra("modo", Uscita.modo(a))); }
    /** L'ultimo sito mandato dal telefono e non ancora guardato, "" se non c'e'. */
    @JavascriptInterface public String avviso() { JSONObject x = nuovo(c); return x == null ? "" : x.toString(); }
    static JSONObject nuovo(Context c) { return Lista.nuovo(c); }
    @JavascriptInterface public void visto() { vistoTutti(c); }
    static void vistoTutti(Context c) { Lista.vistoTutti(c); }
    @JavascriptInterface public void adblock(boolean si) { Lista.adblock(c, si); Lista.mem(c).edit().remove("scelte").apply(); }
    @JavascriptInterface public void togli(String u) { Lista.togli(c, "aggiunti", u); Lista.togli(c, "mandati", u); }
    /** Il nome di questa TV, per riconoscerla dal telefono quando in casa ce n'e' piu' d'una. */
    @JavascriptInterface public void nomeTv() { a.runOnUiThread(new Runnable() { public void run() { chiedi(a, "Come si chiama questa TV? Per esempio: Salotto", Posta.nomeTv(c), InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, new Detto() { public void detto(String t) { Posta.nomeTv(c, t); cambiato(); } }); } }); }
    @JavascriptInterface public void nuovoCodice() { Posta.nuovoCodice(c); }
    @JavascriptInterface public void scrivi() { a.runOnUiThread(new Runnable() { public void run() { chiedi(a, "Che sito vuoi aprire?", "", InputType.TYPE_TEXT_VARIATION_URI, new Detto() { public void detto(String t) { cerca(a, t); } }); } }); }
    static void cerca(Activity a, String t) { t = t.trim(); if (t.isEmpty()) return; String u = Lista.indirizzo(t); if (u == null) try { u = "https://www.google.com/search?q=" + java.net.URLEncoder.encode(t, "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { return; } apri(a, u, ""); }

    interface Detto { void detto(String t); }
    static void chiedi(final Activity a, String domanda, String t, int tipo, final Detto d) {
        final EditText e = new EditText(a); e.setSingleLine(true); e.setText(t); e.setSelection(e.length()); e.setInputType(InputType.TYPE_CLASS_TEXT | tipo); e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        final AlertDialog x = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle(domanda).setView(e).setNegativeButton("Annulla", null).setPositiveButton("OK", new DialogInterface.OnClickListener() { public void onClick(DialogInterface y, int k) { d.detto(e.getText().toString()); } }).create();
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int k, android.view.KeyEvent z) { if (k != EditorInfo.IME_ACTION_DONE) return false; x.dismiss(); d.detto(e.getText().toString()); return true; } });
        if (x.getWindow() != null) x.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE); x.show(); e.requestFocus();
    }
}
