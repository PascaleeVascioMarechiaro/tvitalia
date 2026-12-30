package it.tvitalia.siti;

import android.app.Activity;
import android.content.Intent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.json.JSONArray;
import org.json.JSONObject;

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
}
