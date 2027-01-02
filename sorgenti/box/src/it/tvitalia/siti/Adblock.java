package it.tvitalia.siti;

import android.content.Context;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;

/** Blocco della pubblicita' del browser interno: legge le stesse liste pubbliche degli adblock (EasyList, EasyPrivacy, EasyList Italy, uBlock) e ne usa le regole sugli indirizzi e quelle che nascondono i riquadri.
    Le regole che chiedono codice dentro la pagina (scriptlet) si saltano: quelle le ha solo il browser completo. */
public final class Adblock {
    static final String CDN = "https://raw.githubusercontent.com/uBlockOrigin/uAssetsCDN/main/", IT = "https://raw.githubusercontent.com/easylist/easylistitaly/master/easylistitaly/easylistitaly_";
    static final String[] LISTE = {CDN + "thirdparties/easylist.txt", CDN + "thirdparties/easyprivacy.txt", CDN + "filters/filters.min.txt", CDN + "filters/privacy.min.txt", CDN + "filters/unbreak.min.txt", CDN + "filters/quick-fixes.min.txt",
        IT + "adservers.txt", IT + "general_block.txt", IT + "general_hide.txt", IT + "specific_block.txt", IT + "specific_hide.txt", IT + "thirdparty.txt", IT + "allowlist.txt"};
    /** La finestra dei cookie di Google (Funding Choices): le liste la bloccano come tracciatore, ma senza quella risposta molti siti non vanno avanti e non si puo' scegliere. L'avviso contro gli adblock dello stesso servizio resta nascosto. */
    static final String NOSTRE = "@@||fundingchoicesmessages.google.com^\n##.fc-ab-root\n";
    /** Finche' le liste non sono arrivate, la prima volta. */
    static final String BASE = "||doubleclick.net^\n||googlesyndication.com^\n||googleadservices.com^\n||adnxs.com^\n||criteo.com^\n||criteo.net^\n||taboola.com^\n||outbrain.com^\n||amazon-adsystem.com^\n||pubmatic.com^\n||rubiconproject.com^\n||smartadserver.com^\n||adform.net^\n||teads.tv^\n||popads.net^\n||propellerads.com^\n||onclickads.net^\n||exoclick.com^\n||google-analytics.com^\n||scorecardresearch.com^\n";
    static final int SCRIPT = 1, IMG = 2, CSS = 4, XHR = 8, FRAME = 16, MEDIA = 32, FONT = 64, ALTRO = 128, POPUP = 256, TUTTI = 255;

    /** Una regola sugli indirizzi. */
    static final class Regola { String t; boolean host, inizio, fine, maiusc, forte; int tipi = TUTTI, terzi; String[] si, no; }
    private final Map<String, Object> blocca = new HashMap<String, Object>(40000), salva = new HashMap<String, Object>(4000);
    private final Map<String, Object> soloHost = new HashMap<String, Object>(80000);
    private static final String SEMPRE = "s", TERZI = "t";
    private final Map<String, Object> perClasse = new HashMap<String, Object>(16000), perSito = new HashMap<String, Object>(16000), nonNasc = new HashMap<String, Object>(2000);
    private final List<String> larghe = new ArrayList<String>(); private final java.util.Set<String> senzaGenerali = new java.util.HashSet<String>(), senzaNasc = new java.util.HashSet<String>(), liberi = new java.util.HashSet<String>();
    int regole;

    // ---- lettura delle liste ----
    @SuppressWarnings("unchecked") private static void metti(Map<String, Object> m, String k, Object v) {
        Object o = m.get(k); if (o == null) m.put(k, v); else if (o instanceof ArrayList) ((ArrayList<Object>) o).add(v); else { ArrayList<Object> l = new ArrayList<Object>(3); l.add(o); l.add(v); m.put(k, l); }
    }
    @SuppressWarnings("unchecked") private static List<Object> prendi(Map<String, Object> m, String k) { Object o = m.get(k); return o == null ? java.util.Collections.emptyList() : o instanceof ArrayList ? (List<Object>) o : java.util.Collections.singletonList(o); }
    void leggi(java.io.Reader x) throws IOException {
        BufferedReader r = new BufferedReader(x, 65536); int salta = 0;
        for (String l; (l = r.readLine()) != null; ) {
            l = l.trim(); if (l.isEmpty()) continue;
            if (l.startsWith("!")) { // uBlock: pezzi che valgono solo in certi browser
                if (l.startsWith("!#if")) { if (salta > 0) salta++; else { String c = l.substring(4).trim(); boolean v = c.equals("env_chromium") || c.equals("env_mobile") || c.equals("true") || c.startsWith("!") && !c.contains("&") && !c.contains("|") && !c.equals("!env_chromium") && !c.equals("!env_mobile"); if (!v) salta = 1; else salta = 0; } }
                else if (l.startsWith("!#else")) { /* raro: si tiene quello che c'era */ } else if (l.startsWith("!#endif")) { if (salta > 0) salta--; }
                continue;
            }
            if (salta > 0 || l.startsWith("[")) continue;
            try { riga(l); } catch (RuntimeException e) { /* regola scritta in un modo che qui non si conosce */ }
        }
    }
    private static int cancelletto(String l) { for (int i = l.indexOf('#'); i >= 0 && i + 1 < l.length(); i = l.indexOf('#', i + 1)) { char c = l.charAt(i + 1); if (c == '#' || l.startsWith("#@#", i) || l.startsWith("#?#", i) || l.startsWith("#$#", i) || l.startsWith("#%#", i) || l.startsWith("#@?#", i) || l.startsWith("#@$#", i)) return i; } return -1; }
    private void riga(String l) {
        int c = cancelletto(l); if (c >= 0) { nascondi(l, c); return; }
        if (l.startsWith("#")) return;
        boolean e = l.startsWith("@@"); String t = e ? l.substring(2) : l, op = ""; if (t.startsWith("/") && t.lastIndexOf('/') > 0 && (t.endsWith("/") || t.indexOf("/$") > 0) && t.matches("^/.*[\\\\\\[\\](){}+?|].*/(\\$.*)?$")) return;
        int d = t.lastIndexOf('$'); if (d >= 0 && t.substring(d + 1).matches("[~a-z0-9_-]+(=[^$]*)?(,.*)?")) { op = t.substring(d + 1); t = t.substring(0, d); }
        Regola r = new Regola(); int tipi = 0, non = 0; boolean generali = false, nasc = false, doc = false;
        if (!op.isEmpty()) for (String o : op.split(",")) {
            boolean n = o.startsWith("~"); if (n) o = o.substring(1); int k = 0;
            if (o.equals("third-party") || o.equals("3p")) r.terzi = n ? -1 : 1; else if (o.equals("first-party") || o.equals("1p")) r.terzi = n ? 1 : -1;
            else if (o.startsWith("domain=") || o.startsWith("from=")) { List<String> si = new ArrayList<String>(), no = new ArrayList<String>(); for (String x : o.substring(o.indexOf('=') + 1).split("\\|")) { if (x.contains("*") || x.startsWith("/")) { if (!x.startsWith("~")) si.add("*.nessuno"); continue; } if (x.startsWith("~")) no.add(x.substring(1)); else si.add(x); } if (!si.isEmpty()) r.si = si.toArray(new String[0]); if (!no.isEmpty()) r.no = no.toArray(new String[0]); }
            else if (o.equals("script")) k = SCRIPT; else if (o.equals("image")) k = IMG; else if (o.equals("stylesheet") || o.equals("css")) k = CSS; else if (o.equals("xmlhttprequest") || o.equals("xhr")) k = XHR; else if (o.equals("subdocument") || o.equals("frame")) k = FRAME;
            else if (o.equals("media")) k = MEDIA; else if (o.equals("font")) k = FONT; else if (o.equals("other") || o.equals("object") || o.equals("ping") || o.equals("websocket") || o.equals("beacon")) k = ALTRO; else if (o.equals("popup") || o.equals("popunder")) k = POPUP;
            else if (o.equals("document") || o.equals("doc")) { if (e && !n) doc = true; else if (!n) k = POPUP; } else if (o.equals("all")) k = TUTTI | POPUP; else if (o.equals("match-case")) r.maiusc = true; else if (o.equals("important")) r.forte = true;
            else if (o.equals("generichide") || o.equals("ghide")) generali = true; else if (o.equals("elemhide") || o.equals("ehide")) nasc = true;
            else if (o.equals("empty") || o.equals("mp4") || o.matches("_+")) { /* non cambia che cosa si blocca */ } else return;
            if (n) non |= k; else tipi |= k;
        }
        if (e && (generali || nasc || doc)) { String h = t.startsWith("||") ? t.substring(2).replaceAll("[\\^/|*].*$", "") : ""; if (!h.isEmpty() && t.substring(2).matches("[^/^|]+[\\^/|]*")) { if (doc) liberi.add(h); else if (nasc) senzaNasc.add(h); else senzaGenerali.add(h); } if (tipi == 0) return; }
        r.tipi = tipi != 0 ? tipi & ~non : TUTTI & ~non;
        if (t.startsWith("||")) { r.host = true; t = t.substring(2); } else if (t.startsWith("|")) { r.inizio = true; t = t.substring(1); }
        if (t.endsWith("|")) { r.fine = true; t = t.substring(0, t.length() - 1); }
        while (t.startsWith("*")) { t = t.substring(1); r.inizio = false; } while (t.endsWith("*")) { t = t.substring(0, t.length() - 1); r.fine = false; }
        if (!r.maiusc) t = t.toLowerCase(Locale.ROOT);
        if (t.length() < 3 && !r.host && r.si == null) return; // troppo corta: bloccherebbe tutto
        regole++;
        if (!e && r.host && !r.fine && !r.forte && r.si == null && r.no == null && r.tipi == TUTTI && r.terzi >= 0 && t.endsWith("^") && t.indexOf('^') == t.length() - 1 && t.indexOf('/') < 0 && t.indexOf('*') < 0) { String h = t.substring(0, t.length() - 1); if (r.terzi == 0 || !soloHost.containsKey(h)) soloHost.put(h, r.terzi == 0 ? SEMPRE : TERZI); return; }
        r.t = t; metti(e ? salva : blocca, gettone(r), r);
    }
    private static boolean lettera(char c) { return c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '%' || c >= 'A' && c <= 'Z'; }
    private static final java.util.Set<String> COMUNI = new java.util.HashSet<String>(Arrays.asList("http", "https", "www", "com", "net", "org", "js", "css", "html", "php", "png", "gif", "jpg", "images", "cdn", "static", "api", "ads", "script", "assets"));
    /** La parola piu' lunga della regola che nell'indirizzo deve comparire intera: serve a guardare solo le poche regole che possono valere. */
    private static String gettone(Regola r) {
        String t = r.t, m = "", mc = "";
        for (int i = 0; i < t.length(); ) { if (!lettera(t.charAt(i))) { i++; continue; } int j = i; while (j < t.length() && lettera(t.charAt(j))) j++;
            boolean a = i > 0 ? t.charAt(i - 1) != '*' : r.host || r.inizio, b = j < t.length() ? t.charAt(j) != '*' : r.fine;
            if (a && b && j - i > 1) { String x = t.substring(i, j).toLowerCase(Locale.ROOT); if (COMUNI.contains(x)) { if (x.length() > mc.length()) mc = x; } else if (x.length() > m.length()) m = x; } i = j; }
        return m.isEmpty() ? mc : m;
    }
    private void nascondi(String l, int c) {
        boolean e = l.startsWith("#@#", c); if (!e && !l.startsWith("##", c)) return; String dove = l.substring(0, c), s = l.substring(c + (e ? 3 : 2)).trim();
        if (s.isEmpty() || s.startsWith("+js") || s.startsWith("^") || s.contains("{") || s.contains("}") || s.contains("<") || s.contains("/*") || s.contains(":has-text") || s.contains(":matches-") || s.contains(":xpath") || s.contains(":upward") || s.contains(":remove") || s.contains(":style") || s.contains(":min-text") || s.contains(":others") || s.contains(":watch-attr") || s.contains(":-abp") || s.contains(":contains") || s.contains(":nth-ancestor") || s.contains(":if") || s.contains("[-ext") || s.contains(":shadow")) return;
        regole++;
        if (dove.isEmpty() || dove.equals("*")) {
            if (e) { metti(nonNasc, "", s); return; }
            java.util.regex.Matcher m = CLASSE.matcher(s); if (m.find()) metti(perClasse, m.group(), s); else larghe.add(s); return;
        }
        boolean solo = false; for (String d : dove.split(",")) { d = d.trim(); if (d.startsWith("~")) metti(nonNasc, d.substring(1), s); else { solo = true; if (d.isEmpty() || d.contains("*") || d.startsWith("/")) continue; metti(e ? nonNasc : perSito, d, s); } }
        if (!solo && !e) { java.util.regex.Matcher m = CLASSE.matcher(s); if (m.find()) metti(perClasse, m.group(), s); else larghe.add(s); }
    }
    private static final java.util.regex.Pattern CLASSE = java.util.regex.Pattern.compile("^[.#][A-Za-z0-9_-]+");

    // ---- domande ----
    static String host(String u) { int i = u.indexOf("://"); if (i < 0) return ""; i += 3; int j = i; while (j < u.length() && "/?#".indexOf(u.charAt(j)) < 0) j++; String h = u.substring(i, j); int k = h.lastIndexOf('@'); if (k >= 0) h = h.substring(k + 1); k = h.lastIndexOf(':'); if (k > 0 && h.indexOf(']', k) < 0) h = h.substring(0, k); return h.toLowerCase(Locale.ROOT); }
    private static final java.util.Set<String> DOPPI = new java.util.HashSet<String>(Arrays.asList("co", "com", "org", "net", "gov", "edu", "ac"));
    /** Il dominio registrato, a spanne: per dire se una richiesta va a un sito diverso da quello aperto. */
    static String base(String h) { if (h.matches("[\\d.]+")) return h; String[] p = h.split("\\."); int n = p.length; if (n <= 2) return h; int k = p[n - 1].length() == 2 && DOPPI.contains(p[n - 2]) ? 3 : 2; StringBuilder s = new StringBuilder(); for (int i = n - k; i < n; i++) s.append(i > n - k ? "." : "").append(p[i]); return s.toString(); }
    static boolean sotto(String h, String d) { return h.equals(d) || h.length() > d.length() && h.endsWith(d) && h.charAt(h.length() - d.length() - 1) == '.'; }
    private static boolean inSet(java.util.Set<String> s, String h) { for (String x = h; ; ) { if (s.contains(x)) return true; int i = x.indexOf('.'); if (i < 0) return false; x = x.substring(i + 1); } }
    public boolean blocca(String u, String pagina, int tipo) {
        String hp = host(pagina), h = host(u); if (h.isEmpty() || inSet(liberi, hp)) return false; boolean terzi = !base(h).equals(base(hp)); String b = u.toLowerCase(Locale.ROOT);
        Regola r = cerca(blocca, u, b, h, hp, terzi, tipo); boolean si = r != null;
        if (!si) for (String x = h; ; ) { Object o = soloHost.get(x); if (o == SEMPRE || o == TERZI && terzi) { si = (tipo & POPUP) == 0 || terzi; break; } int i = x.indexOf('.'); if (i < 0) break; x = x.substring(i + 1); }
        if (!si) return false; if (r != null && r.forte) return true;
        return cerca(salva, u, b, h, hp, terzi, tipo) == null;
    }
    private Regola cerca(Map<String, Object> m, String u, String b, String h, String hp, boolean terzi, int tipo) {
        Regola t = null;
        for (int i = 0; i <= b.length(); ) { String g = ""; if (i < b.length()) { if (!lettera(b.charAt(i))) { i++; continue; } int j = i; while (j < b.length() && lettera(b.charAt(j))) j++; g = b.substring(i, j); i = j; } else i++;
            Object o = m.get(g); if (o == null) continue; if (o instanceof ArrayList) { List<?> l = (List<?>) o; for (int k = 0; k < l.size(); k++) { Regola r = (Regola) l.get(k); if (vale(r, u, b, h, hp, terzi, tipo)) { if (r.forte) return r; t = r; if (m == salva) return r; } } } else if (vale((Regola) o, u, b, h, hp, terzi, tipo)) { t = (Regola) o; if (t.forte || m == salva) return t; } }
        return t;
    }
    private static boolean vale(Regola r, String u, String b, String h, String hp, boolean terzi, int tipo) {
        if ((r.tipi & tipo) == 0 || r.terzi == 1 && !terzi || r.terzi == -1 && terzi) return false;
        if (r.si != null) { boolean s = false; for (String d : r.si) if (sotto(hp, d)) { s = true; break; } if (!s) return false; }
        if (r.no != null) for (String d : r.no) if (sotto(hp, d)) return false;
        String x = r.maiusc ? u : b;
        if (r.inizio) return passa(r.t, 0, x, 0, r.fine);
        if (r.host) { int s = x.indexOf("://") + 3, f = s + h.length(); if (r.t.isEmpty()) return true; for (int i = s; i < f && i < x.length(); i++) if ((i == s || x.charAt(i - 1) == '.') && passa(r.t, 0, x, i, r.fine)) return true; return false; }
        if (r.t.isEmpty()) return true;
        char c = r.t.charAt(0); if (c == '^') { for (int i = 0; i <= x.length(); i++) if (passa(r.t, 0, x, i, r.fine)) return true; return false; }
        for (int i = x.indexOf(c); i >= 0; i = x.indexOf(c, i + 1)) if (passa(r.t, 0, x, i, r.fine)) return true; return false;
    }
    /** "^" vale un separatore o la fine, "*" qualsiasi cosa. */
    private static boolean passa(String t, int i, String x, int j, boolean fine) {
        while (i < t.length()) { char c = t.charAt(i);
            if (c == '*') { while (i < t.length() && t.charAt(i) == '*') i++; if (i == t.length()) return true; for (int k = j; k <= x.length(); k++) if (passa(t, i, x, k, fine)) return true; return false; }
            if (j >= x.length()) return c == '^' && i == t.length() - 1;
            char d = x.charAt(j); if (c == '^') { if (lettera(d) && d != '%' || d == '_' || d == '-' || d == '.' || d == '%') return false; } else if (c != d) return false; i++; j++; }
        return !fine || j == x.length();
    }
    /** Le regole che nascondono i riquadri di questo sito e quelle generali che non partono da una classe. */
    public String stile(String pagina) {
        String h = host(pagina); if (h.isEmpty() || inSet(liberi, h) || inSet(senzaNasc, h)) return ""; java.util.Set<String> no = eccezioni(h); StringBuilder s = new StringBuilder();
        for (String x = h; ; ) { for (Object o : prendi(perSito, x)) if (!no.contains(o)) regola(s, (String) o); int i = x.indexOf('.'); if (i < 0) break; x = x.substring(i + 1); }
        if (!inSet(senzaGenerali, h)) for (String o : larghe) if (!no.contains(o)) regola(s, o);
        return s.toString();
    }
    /** Le regole generali per le classi e gli id che la pagina ha davvero: provarle tutte sarebbe lento. */
    public String stile(String pagina, JSONArray nomi) {
        String h = host(pagina); if (h.isEmpty() || inSet(liberi, h) || inSet(senzaNasc, h) || inSet(senzaGenerali, h)) return ""; java.util.Set<String> no = eccezioni(h); StringBuilder s = new StringBuilder();
        for (int i = 0; i < nomi.length(); i++) for (Object o : prendi(perClasse, nomi.optString(i))) if (!no.contains(o)) regola(s, (String) o); return s.toString();
    }
    private java.util.Set<String> eccezioni(String h) { java.util.Set<String> n = new java.util.HashSet<String>(); for (Object o : prendi(nonNasc, "")) n.add((String) o); for (String x = h; ; ) { for (Object o : prendi(nonNasc, x)) n.add((String) o); int i = x.indexOf('.'); if (i < 0) return n; x = x.substring(i + 1); } }
    private static void regola(StringBuilder s, String o) { s.append(o).append("{display:none!important}\n"); }

    // ---- le liste sul box ----
    private static volatile Adblock ora; private static boolean lavoro;
    static Adblock base() { Adblock a = new Adblock(); try { a.leggi(new java.io.StringReader(BASE + NOSTRE)); } catch (IOException e) { /* e' una stringa */ } return a; }
    /** Il blocco pronto all'uso: all'inizio quello minimo, poi quello completo appena letto. Le liste si riscaricano ogni 4 giorni. */
    public static Adblock ora(Context x) {
        Adblock q = ora; if (q == null) ora = q = base(); final Context c = x.getApplicationContext();
        synchronized (Adblock.class) { if (lavoro || q.regole > 1000 && System.currentTimeMillis() - Lista.mem(c).getLong("liste", 0) < 4 * 864e5) return q; lavoro = true; }
        Thread t = new Thread("liste") { public void run() {
            try { File d = new File(c.getFilesDir(), "liste"); d.mkdirs(); Adblock g = ora; if (g == null || g.regole < 1000) prepara(d); if (System.currentTimeMillis() - Lista.mem(c).getLong("liste", 0) >= 4 * 864e5 && prendi(d)) { Lista.mem(c).edit().putLong("liste", System.currentTimeMillis()).apply(); prepara(d); } }
            catch (Throwable e) { /* resta quello che c'era */ } finally { synchronized (Adblock.class) { lavoro = false; } }
        } };
        t.setPriority(Thread.NORM_PRIORITY - 1); t.start(); return q;
    }
    /** Scarica le liste se mancano o sono vecchie, senza leggerle: non occupa memoria mentre si guarda la TV. */
    static void anticipa(final Context c) {
        synchronized (Adblock.class) { if (lavoro || System.currentTimeMillis() - Lista.mem(c).getLong("liste", 0) < 4 * 864e5) return; lavoro = true; }
        Thread t = new Thread("liste") { public void run() { try { File d = new File(c.getFilesDir(), "liste"); d.mkdirs(); if (prendi(d)) Lista.mem(c).edit().putLong("liste", System.currentTimeMillis()).apply(); } catch (Throwable e) { /* si riprova quando si apre un sito */ } finally { synchronized (Adblock.class) { lavoro = false; } } Adblock g = ora; if (g != null && g.regole < 1000) ora(c); /* intanto si e' aperto un sito */ } };
        t.setPriority(Thread.MIN_PRIORITY); t.start();
    }
    /** Le regole occupano memoria: a browser chiuso da un po' si lasciano, tanto sul box ci sono i file. */
    static void libera() { ora = null; }
    /** Le liste ci sono gia' sul box ma si stanno ancora leggendo: conviene aspettare un attimo prima di aprire il sito. */
    static boolean arriva(Context c) { Adblock q = ora; return (q == null || q.regole < 1000) && new File(new File(c.getFilesDir(), "liste"), "0.txt").exists(); }
    private static void prepara(File d) throws IOException {
        Adblock a = base(); for (int i = 0; i < LISTE.length; i++) { File f = new File(d, i + ".txt"); if (!f.exists()) continue; InputStreamReader r = new InputStreamReader(new FileInputStream(f), "UTF-8"); try { a.leggi(r); } finally { r.close(); } }
        if (a.regole > 1000) ora = a;
    }
    private static boolean prendi(File d) {
        int n = 0; for (int i = 0; i < LISTE.length; i++) try { String t = Lista.scarica(LISTE[i], 12000000); if (t.length() < 200 || t.trim().startsWith("<")) continue; File p = new File(d, i + "." + android.os.Process.myPid() + ".tmp"); FileOutputStream o = new FileOutputStream(p); try { o.write(t.getBytes("UTF-8")); } finally { o.close(); } if (p.renameTo(new File(d, i + ".txt")) && i < 2) n++; } catch (IOException e) { /* si riprova la prossima volta */ }
        return n == 2;
    }
    /** Che cosa sta chiedendo la pagina, da quel poco che dice la richiesta. */
    static int tipo(String u, String accetta) {
        String a = accetta == null ? "" : accetta.toLowerCase(Locale.ROOT); if (a.startsWith("text/css")) return CSS; if (a.startsWith("image/")) return IMG; if (a.startsWith("text/html")) return FRAME;
        int q = u.indexOf('?'), k = u.indexOf('#'); String p = u.substring(0, q >= 0 ? q : k >= 0 ? k : u.length()).toLowerCase(Locale.ROOT); int d = p.lastIndexOf('.'); String e = d > p.lastIndexOf('/') ? p.substring(d + 1) : "";
        if (e.equals("js") || e.equals("mjs")) return SCRIPT; if (e.equals("css")) return CSS; if (e.matches("png|jpe?g|gif|webp|svg|avif|ico")) return IMG; if (e.matches("woff2?|ttf|otf")) return FONT; if (e.matches("mp4|m3u8|ts|webm|mp3|m4s|mpd|aac")) return MEDIA | XHR; if (e.equals("json")) return XHR;
        return SCRIPT | XHR | ALTRO;
    }
}
