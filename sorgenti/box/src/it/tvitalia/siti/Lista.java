package it.tvitalia.siti;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** La lista dei siti: due colonne, nome e link, in un foglio Google (o in un file CSV qualsiasi) che il proprietario aggiorna quando vuole.
    L'indirizzo del foglio si da' dal telefono e resta solo sul box. L'ultima copia letta resta salvata, cosi' la lista c'e' anche senza internet. */
public final class Lista {
    public interface Fatto { /** errore = "" se e' andata bene */ void fatto(boolean cambiata, String errore); }
    private Lista() { }
    @SuppressWarnings("deprecation") static SharedPreferences mem(Context c) { return c.getSharedPreferences("siti", Context.MODE_MULTI_PROCESS); /* il browser interno gira in un processo suo e scrive nello stesso file */ }
    public static String fonte(Context c) { return mem(c).getString("fonte", ""); }
    public static void collega(Context c, String u) { if (!u.equals(fonte(c))) mem(c).edit().putString("fonte", u).remove("lista").apply(); }
    static JSONArray leggi(Context c, String k) { try { return new JSONArray(mem(c).getString(k, "[]")); } catch (JSONException e) { return new JSONArray(); } }
    /** I siti del foglio, come [{"n":nome,"u":link}]. */
    public static JSONArray siti(Context c) { return leggi(c, "lista"); }

    private static final Pattern FOGLIO = Pattern.compile("^https?://docs\\.google\\.com/(?:a/[^/]+/)?spreadsheets/(?:u/\\d+/)?d/([A-Za-z0-9_-]{20,})"), GID = Pattern.compile("[#&?]gid=(\\d+)"),
        PUBBLICATO = Pattern.compile("^(https?://docs\\.google\\.com/(?:a/[^/]+/)?spreadsheets/(?:u/\\d+/)?d/e/[A-Za-z0-9_-]{20,})/pub(?:html)?");
    /** Dal link che da' il tasto Condividi all'indirizzo dei soli dati. */
    static String dati(String u) {
        Matcher g = GID.matcher(u), m = PUBBLICATO.matcher(u); String n = g.find() ? g.group(1) : "";
        if (m.find()) return m.group(1) + "/pub?output=csv" + (n.isEmpty() ? "" : "&single=true&gid=" + n);
        m = FOGLIO.matcher(u); if (m.find()) return "https://docs.google.com/spreadsheets/d/" + m.group(1) + "/export?format=csv" + (n.isEmpty() ? "" : "&gid=" + n);
        return u;
    }

    private static final Pattern SITO = Pattern.compile("^(?:[a-z0-9_](?:[a-z0-9_-]*[a-z0-9])?\\.)+[a-z][a-z0-9-]{1,}(?::\\d{1,5})?(?:[/?#]\\S*)?$|^(?:\\d{1,3}\\.){3}\\d{1,3}(?::\\d{1,5})?(?:[/?#]\\S*)?$", Pattern.CASE_INSENSITIVE);
    /** Un indirizzo web completo, oppure null se il testo non lo e'. "raiplay.it" vale come https://raiplay.it */
    public static String indirizzo(String t) {
        if (t == null) return null; t = t.trim(); if (t.length() > 4000 || t.matches("(?s).*[\\s\\p{Cntrl}\"<>].*")) return null;
        if (t.regionMatches(true, 0, "http://", 0, 7) || t.regionMatches(true, 0, "https://", 0, 8)) { String d = t.substring(t.indexOf("//") + 2); return d.isEmpty() || d.startsWith("/") ? null : t; }
        if (!SITO.matcher(t).find()) return null;
        return (Character.isDigit(t.charAt(0)) && t.matches("^(\\d{1,3}\\.){3}\\d{1,3}.*") ? "http://" : "https://") + t;
    }
    static String host(String u) { try { String h = new URL(u).getHost(); return h.startsWith("www.") ? h.substring(4) : h; } catch (Exception e) { return u; } }

    /** Il CSV, con virgolette e a capo dentro le caselle. Il separatore e' virgola, punto e virgola o tabulazione. */
    static List<List<String>> caselle(String t) {
        List<List<String>> righe = new ArrayList<List<String>>(); List<String> r = new ArrayList<String>(); StringBuilder s = new StringBuilder(); boolean q = false;
        if (t.startsWith("\ufeff")) t = t.substring(1);
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (q) { if (c != '"') s.append(c); else if (i + 1 < t.length() && t.charAt(i + 1) == '"') { s.append('"'); i++; } else q = false; }
            else if (c == '"' && s.toString().trim().isEmpty()) { q = true; s.setLength(0); }
            else if (c == ',' || c == ';' || c == '\t') { r.add(s.toString()); s.setLength(0); }
            else if (c == '\n' || c == '\r') { r.add(s.toString()); s.setLength(0); righe.add(r); r = new ArrayList<String>(); }
            else s.append(c);
        }
        r.add(s.toString()); righe.add(r); return righe;
    }
    private static boolean no(String x) { return x.trim().matches("(?i)no|n|0|falso|false|spento"); }
    /** Con i titoli Nome, Link, Adblock e Mostra le colonne possono stare in qualsiasi ordine. Senza titoli: il link e' la prima casella che e' un indirizzo, il nome la prima delle altre che non e' vuota. */
    static JSONArray siti(String csv) throws JSONException {
        JSONArray o = new JSONArray(); java.util.Set<String> visti = new java.util.HashSet<String>(); int cn = -1, cl = -1, ca = -1, cm = -1;
        for (List<String> r : caselle(csv)) {
            if (cl < 0) { int n = -1, l = -1, a = -1, m = -1; for (int i = 0; i < r.size(); i++) { String x = r.get(i).trim().toLowerCase(java.util.Locale.ROOT); if (x.equals("nome") || x.equals("sito") || x.equals("titolo")) n = i; else if (x.equals("link") || x.equals("indirizzo") || x.equals("url")) l = i; else if (x.startsWith("adblock") || x.startsWith("pubblicit")) a = i; else if (x.startsWith("mostra")) m = i; }
                if (l >= 0) { cn = n; cl = l; ca = a; cm = m; continue; } }
            String u = null, n = ""; int d = -1;
            if (cl >= 0 && cl < r.size()) { u = indirizzo(r.get(cl)); d = cl; if (cn >= 0 && cn < r.size()) n = pulito(r.get(cn)); }
            else if (cl < 0) for (int giro = 0; giro < 2 && u == null; giro++) for (int i = 0; i < r.size(); i++) { String x = r.get(i).trim(), y = indirizzo(x); if (y != null && (giro == 1 || x.contains("://"))) { u = y; d = i; break; } }
            if (u == null || cm >= 0 && cm < r.size() && no(r.get(cm)) || !visti.add(u)) continue;
            if (cl < 0) for (int i = 0; i < r.size() && n.isEmpty(); i++) if (i != d) n = pulito(r.get(i));
            JSONObject x = sito(n, u); if (ca >= 0 && ca < r.size() && no(r.get(ca))) x.put("a", false); o.put(x); if (o.length() >= 300) break;
        }
        return o;
    }
    static String pulito(String n) { n = n.trim().replaceAll("\\s+", " "); return n.length() > 80 ? n.substring(0, 80) : n; }
    static JSONObject sito(String n, String u) throws JSONException { n = pulito(n); return new JSONObject().put("n", n.isEmpty() ? host(u) : n).put("u", u); }

    // ---- i siti che non vengono dal foglio ----
    static synchronized void metti(Context c, String k, JSONObject x, int max) {
        JSONArray o = new JSONArray(), v = leggi(c, k); o.put(x); for (int i = 0; i < v.length() && o.length() < max; i++) { JSONObject y = v.optJSONObject(i); if (y != null && !y.optString("u").equals(x.optString("u"))) o.put(y); } mem(c).edit().putString(k, o.toString()).apply();
    }
    static synchronized void togli(Context c, String k, String u) { JSONArray o = new JSONArray(), v = leggi(c, k); for (int i = 0; i < v.length(); i++) { JSONObject y = v.optJSONObject(i); if (y != null && !y.optString("u").equals(u)) o.put(y); } mem(c).edit().putString(k, o.toString()).apply(); }
    static boolean ha(Context c, String k, String u) { JSONArray v = leggi(c, k); for (int i = 0; i < v.length(); i++) if (v.optJSONObject(i) != null && v.optJSONObject(i).optString("u").equals(u)) return true; return false; }

    // ---- adblock acceso o spento: conta la scelta fatta su quel sito, poi il foglio, poi l'interruttore generale ----
    static boolean adblock(Context c) { return mem(c).getBoolean("adblock", true); }
    static void adblock(Context c, boolean si) { mem(c).edit().putBoolean("adblock", si).apply(); }
    static boolean adblock(Context c, String u) {
        String h = host(u); try { JSONObject s = new JSONObject(mem(c).getString("scelte", "{}")); if (s.has(h)) return s.getBoolean(h); } catch (JSONException e) { /* nessuna scelta */ }
        if (!adblock(c)) return false; JSONArray v = siti(c); for (int i = 0; i < v.length(); i++) { JSONObject y = v.optJSONObject(i); if (y != null && !y.optBoolean("a", true) && host(y.optString("u")).equals(h)) return false; } return true;
    }
    static void adblock(Context c, String u, boolean si) { try { JSONObject s = new JSONObject(mem(c).getString("scelte", "{}")); if (s.length() > 200) s = new JSONObject(); s.put(host(u), si); mem(c).edit().putString("scelte", s.toString()).apply(); } catch (JSONException e) { /* si riprova */ } }

    /** Rilegge il foglio in sottofondo. La risposta arriva su un altro filo. */
    public static void aggiorna(final Context x, final Fatto f) {
        final Context c = x.getApplicationContext(); final String u = fonte(c); if (u.isEmpty()) { f.fatto(false, ""); return; }
        new Thread() { public void run() {
            boolean cambiata = false; String e = "";
            try {
                String t = scarica(dati(u), 2000000); JSONArray l;
                if (t.trim().startsWith("<")) e = "Il foglio non \u00e8 condiviso: in Condividi scegli \u00abChiunque abbia il link\u00bb";
                else if ((l = siti(t)).length() == 0) e = "Nel foglio non trovo link: scrivi il nome in una colonna e il link in quella accanto";
                else if (u.equals(fonte(c))) { cambiata = !l.toString().equals(mem(c).getString("lista", "")); if (cambiata) mem(c).edit().putString("lista", l.toString()).apply(); }
            } catch (Rifiuto r) { e = r.stato == 401 || r.stato == 403 ? "Il foglio non \u00e8 condiviso: in Condividi scegli \u00abChiunque abbia il link\u00bb" : r.stato == 404 ? "Il foglio non c\u2019\u00e8 pi\u00f9, oppure il link \u00e8 sbagliato" : "Il foglio non risponde (" + r.stato + ")"; }
            catch (Exception r) { e = "Non riesco a leggere il foglio. Uso l\u2019ultima copia."; }
            f.fatto(cambiata, e);
        } }.start();
    }
    static final class Rifiuto extends java.io.IOException { final int stato; Rifiuto(int s) { super("" + s); stato = s; } }
    static String scarica(String u, int max) throws java.io.IOException {
        for (int giri = 0; giri < 8; giri++) {
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            try {
                c.setInstanceFollowRedirects(false); c.setConnectTimeout(10000); c.setReadTimeout(20000); c.setUseCaches(false); c.setRequestProperty("Cache-Control", "no-cache");
                int s = c.getResponseCode(); String l = c.getHeaderField("Location");
                if (s >= 300 && s < 400 && l != null) { u = new URL(new URL(u), l).toString(); if (new URL(u).getHost().equals("accounts.google.com")) throw new Rifiuto(401); continue; }
                if (s != 200) throw new Rifiuto(s);
                ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n; InputStream i = c.getInputStream();
                while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > max) throw new java.io.IOException("troppo lungo"); }
                return o.toString("UTF-8");
            } finally { c.disconnect(); }
        }
        throw new java.io.IOException("troppi rinvii");
    }

    /** L'ultimo sito mandato dal telefono e non ancora guardato. */
    static JSONObject nuovo(Context c) { JSONObject x = leggi(c, "mandati").optJSONObject(0); return x != null && x.optBoolean("nuovo") && System.currentTimeMillis() - x.optLong("d") < 6 * 36e5 ? x : null; }
    static void vistoTutti(Context c) { JSONArray v = leggi(c, "mandati"); for (int i = 0; i < v.length(); i++) if (v.optJSONObject(i) != null) v.optJSONObject(i).remove("nuovo"); mem(c).edit().putString("mandati", v.toString()).apply(); }
}
