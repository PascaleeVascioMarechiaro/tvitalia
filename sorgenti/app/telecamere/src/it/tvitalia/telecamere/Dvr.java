package it.tvitalia.telecamere;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Collegamento al DVR: diretta RTSP, diretta e registrazioni DVRIP (XMEye). Non usa Android: si prova anche sul PC. 
 *  Il dialogo DVRIP viene dal programma per PC delle telecamere, a sua volta adattato da Noneawe/xmeye-nvr-tools (licenza MIT). */
final class Dvr {
    /** Un'immagine completa in formato Annex B. ora = secondi del DVR (come se fosse UTC) oppure -1. */
    interface Immagine { void arriva(boolean chiave, long ora, int fps, byte[] d, int da, int n) throws IOException; }
    static final class Rec { String inizio, fine, file; long byteTot; }
    static final class Rifiuto extends IOException { Rifiuto(String s) { super(s); } }

    private volatile Socket s;
    private volatile boolean fermo;
    private InputStream in;
    private OutputStream out;
    private int sessione, seq;

    /** Da un altro filo: chiude subito tutto. */
    void ferma() { fermo = true; Socket x = s; if (x != null) try { x.close(); } catch (IOException e) { /* gia' chiuso */ } }
    boolean fermato() { return fermo; }

    // ---- ore ----
    static long ora(String t) {
        Matcher m = Pattern.compile("(\\d+)-(\\d+)-(\\d+) (\\d+):(\\d+):(\\d+)").matcher(t);
        if (!m.find()) return -1;
        return secondi(n(m, 1), n(m, 2), n(m, 3), n(m, 4), n(m, 5), n(m, 6));
    }
    private static int n(Matcher m, int i) { return Integer.parseInt(m.group(i)); }
    static long secondi(int a, int me, int g, int h, int mi, int se) {
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC")); c.clear(); c.set(a, me - 1, g, h, mi, se);
        return c.getTimeInMillis() / 1000;
    }
    static String ora(long t) {
        GregorianCalendar c = new GregorianCalendar(TimeZone.getTimeZone("UTC")); c.setTimeInMillis(t * 1000);
        return String.format(Locale.US, "%04d-%02d-%02d %02d:%02d:%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND));
    }

    // ---- impronte ----
    private static byte[] md5(String t) { try { return MessageDigest.getInstance("MD5").digest(t.getBytes("UTF-8")); } catch (Exception e) { throw new IllegalStateException(e); } }
    static String md5hex(String t) { StringBuilder b = new StringBuilder(); for (byte x : md5(t)) b.append(String.format("%02x", x)); return b.toString(); }
    static String sofia(String pw) {
        String T = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"; byte[] d = md5(pw); StringBuilder b = new StringBuilder();
        for (int i = 0; i < 8; i++) b.append(T.charAt(((d[i * 2] & 255) + (d[i * 2 + 1] & 255)) % 62));
        return b.toString();
    }

    // ---- TCP ----
    private void collega(String host, int porta) throws IOException {
        if (fermo) throw new IOException("Annullato");
        Socket x = new Socket(); s = x;
        try { x.connect(new InetSocketAddress(host, porta), 6000); }
        catch (IOException e) { try { x.close(); } catch (IOException e2) { /* niente */ } throw new IOException(fermo ? "Annullato" : "Il DVR non risponde alla porta " + porta); }
        if (fermo) { x.close(); throw new IOException("Annullato"); }
        x.setTcpNoDelay(true); x.setSoTimeout(12000);
        in = new BufferedInputStream(x.getInputStream(), 65536); out = x.getOutputStream();
    }
    static boolean risponde(String host, int porta, int ms) {
        Socket x = new Socket();
        try { x.connect(new InetSocketAddress(host, porta), ms); return true; } catch (IOException e) { return false; }
        finally { try { x.close(); } catch (IOException e) { /* niente */ } }
    }
    private void attesa(int ms) throws IOException { s.setSoTimeout(ms); }
    private void leggi(byte[] b, int da, int n) throws IOException {
        int k;
        try { while (n > 0) { k = in.read(b, da, n); if (k < 0) throw new EOFException(); da += k; n -= k; } }
        catch (SocketTimeoutException e) { throw new IOException("Il DVR non invia dati"); }
        catch (IOException e) { throw new IOException(fermo ? "Annullato" : "Il DVR ha chiuso il collegamento"); }
    }
    private int uno() throws IOException { byte[] b = new byte[1]; leggi(b, 0, 1); return b[0] & 255; }
    static int le32(byte[] b, int i) { return b[i] & 255 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255) << 16 | (b[i + 3] & 255) << 24; }

    // ---- DVRIP ----
    private byte[] corpo = new byte[65536]; private int lungo, tipo;
    private void manda(int msg, String t) throws IOException {
        byte[] b = t.getBytes("UTF-8"), h = new byte[22 + b.length]; int l = b.length + 2;
        h[0] = (byte) 0xff;
        for (int i = 0; i < 4; i++) { h[4 + i] = (byte) (sessione >> 8 * i); h[8 + i] = (byte) (seq >> 8 * i); h[16 + i] = (byte) (l >> 8 * i); }
        h[14] = (byte) msg; h[15] = (byte) (msg >> 8); seq++;
        System.arraycopy(b, 0, h, 20, b.length); h[20 + b.length] = 10;
        out.write(h); out.flush();
    }
    private void ricevi() throws IOException {
        byte[] h = new byte[20]; leggi(h, 0, 20); int n = le32(h, 16);
        if (h[0] != (byte) 0xff || n < 0 || n > 32 << 20) throw new IOException("Risposta del DVR non valida");
        tipo = h[14] & 255 | (h[15] & 255) << 8;
        if (corpo.length < n) corpo = new byte[n];
        leggi(corpo, 0, n); lungo = n;
    }
    private String testo() throws IOException { return new String(corpo, 0, lungo, "UTF-8"); }
    static String campo(String t, String nome) {
        Matcher m = Pattern.compile("\"" + nome + "\"\\s*:\\s*(?:\"((?:[^\"\\\\]|\\\\.)*)\"|([^,}\\]\\s]+))").matcher(t);
        return !m.find() ? null : m.group(1) != null ? m.group(1).replaceAll("\\\\(.)", "$1") : m.group(2);
    }
    private static int intero(String v) { try { return v == null ? 0 : (int) Long.decode(v.trim()).longValue(); } catch (NumberFormatException e) { return 0; } }
    static String json(String t) {
        StringBuilder b = new StringBuilder("\"");
        for (char c : t.toCharArray()) if (c == '"' || c == '\\') b.append('\\').append(c); else if (c < 32) b.append(String.format("\\u%04x", (int) c)); else b.append(c);
        return b.append('"').toString();
    }
    private static IOException rifiuto(int r, String che) {
        return new Rifiuto(che + ": " + (r == 106 || r == 203 || r == 205 ? "utente o password errati" : r == 107 ? "utente senza permesso" : r == 122 || r == 103 ? "il DVR rifiuta, forse ci sono troppi collegamenti" : r == 102 ? "funzione non supportata" : "rifiutato dal DVR") + " (codice " + r + ")");
    }
    private int esito() throws IOException {
        do ricevi(); while (tipo == 1007);
        if (lungo == 0) return 119;
        String v = campo(testo(), "Ret"); if (v == null) throw new IOException("Risposta del DVR non valida");
        return intero(v);
    }
    private String id() { return String.format("0x%08X", sessione); }

    void entra(String host, int porta, String utente, String password) throws IOException {
        collega(host, porta); attesa(20000);
        manda(1000, "{\"EncryptType\":\"MD5\",\"LoginType\":\"DVRIP-Web\",\"PassWord\":\"" + sofia(password) + "\",\"UserName\":" + json(utente) + "}");
        int r = esito(); if (r != 100) throw rifiuto(r, "Accesso");
        String v = campo(testo(), "SessionID"); if (v == null) throw new IOException("Il DVR non ha aperto la sessione");
        sessione = intero(v);
    }

    List<Rec> cerca(int canale, String da, String a) throws IOException {
        List<Rec> L = new ArrayList<Rec>(); String dal = da;
        Pattern P = Pattern.compile("\\{[^{}]*\\}");
        while (true) {
            manda(1440, "{\"Name\":\"OPFileQuery\",\"SessionID\":\"" + id() + "\",\"OPFileQuery\":{\"BeginTime\":\"" + dal + "\",\"EndTime\":\"" + a + "\",\"Channel\":" + canale
                + ",\"DriverTypeMask\":\"0x0000FFFF\",\"Event\":\"*\",\"StreamType\":\"0x00000000\",\"Type\":\"h264\"}}");
            int r = esito(); if (r == 119 || r == 109) break;
            if (r != 100) throw rifiuto(r, "Ricerca");
            String t = testo(), ultimo = ""; int voci = 0, nuove = 0, i = t.indexOf('[');
            if (i < 0) break;
            for (Matcher m = P.matcher(t.substring(i)); m.find();) {
                Rec x = new Rec(); x.inizio = campo(m.group(), "BeginTime"); x.fine = campo(m.group(), "EndTime"); x.file = campo(m.group(), "FileName");
                String l = campo(m.group(), "FileLength"); x.byteTot = (intero(l) & 0xffffffffL) * 1024;
                if (x.file == null || x.file.isEmpty() || x.inizio == null || x.fine == null) continue;
                voci++; ultimo = x.inizio; boolean gia = false;
                for (Rec y : L) if (y.file.equals(x.file) && y.inizio.equals(x.inizio)) { gia = true; break; }
                if (!gia) { L.add(x); nuove++; }
            }
            if (voci < 64 || nuove == 0 || ultimo.equals(dal)) break;
            dal = ultimo;
        }
        return L;
    }

    /** Diretta dalla porta DVR. Torna solo con un'eccezione o quando si chiama ferma(). */
    void diretta(int canale, boolean leggera, Immagine cb) throws IOException {
        for (int i = 0; i < 2; i++) {
            manda(i == 0 ? 1413 : 1410, "{\"Name\":\"OPMonitor\",\"SessionID\":\"" + id() + "\",\"OPMonitor\":{\"Action\":\"" + (i == 0 ? "Claim" : "Start") + "\",\"Parameter\":{\"Channel\":" + canale
                + ",\"CombinMode\":\"NONE\",\"StreamType\":\"" + (leggera ? "Extra1" : "Main") + "\",\"TransMode\":\"TCP\"}}}");
            if (i == 0) { int r = esito(); if (r != 100) throw rifiuto(r, "Diretta"); }
        }
        pompa(1412, true, cb);
    }
    /** Scarica una registrazione, piu' in fretta che puo'. */
    void scarica(Rec x, Immagine cb) throws IOException {
        for (int i = 0; i < 2; i++) {
            manda(i == 0 ? 1424 : 1420, "{\"Name\":\"OPPlayBack\",\"SessionID\":\"" + id() + "\",\"OPPlayBack\":{\"Action\":\"" + (i == 0 ? "Claim" : "DownloadStart") + "\",\"Parameter\":{\"PlayMode\":\"ByName\",\"FileName\":" + json(x.file)
                + ",\"StreamType\":0,\"Value\":0,\"TransMode\":\"TCP\"},\"StartTime\":\"" + x.inizio + "\",\"EndTime\":\"" + x.fine + "\"}}");
            if (i == 0) { int r = esito(); if (r != 100) throw rifiuto(r, "Riproduzione"); }
        }
        pompa(1426, false, cb);
    }
    private void pompa(int dati, boolean viva, Immagine cb) throws IOException {
        attesa(viva ? 12000 : 60000); Xm x = new Xm(cb); long tot = 0, vivo = System.nanoTime();
        while (true) {
            ricevi();
            if (tipo == 1007) continue;
            if (tipo != dati && lungo > 0 && corpo[0] == '{') { String v = campo(testo(), "Ret"); if (v != null && intero(v) != 100) throw rifiuto(intero(v), "Video"); continue; }
            if (lungo == 0) { if (viva) throw new IOException("Il video si \u00e8 interrotto"); break; }
            tot += lungo; x.metti(corpo, lungo);
            if (viva && System.nanoTime() - vivo > 15000000000L) { manda(1006, "{\"Name\":\"KeepAlive\",\"SessionID\":\"" + id() + "\"}"); vivo = System.nanoTime(); }
        }
        if (tot == 0) throw new IOException("Il DVR non ha inviato video per questo orario");
    }

    /** Contenitore Xiongmai: 00 00 01 FC/FE immagine chiave, FD altre, FA/F9 audio e dati. */
    static final class Xm {
        private final Immagine cb; private byte[] b = new byte[262144]; private int n; private boolean pronto;
        Xm(Immagine c) { cb = c; }
        void metti(byte[] d, int l) throws IOException {
            if (n + l > b.length) b = java.util.Arrays.copyOf(b, Math.max(b.length * 2, n + l));
            System.arraycopy(d, 0, b, n, l); n += l; int i = 0;
            while (i + 16 <= n) {
                int t = b[i + 3] & 255;
                if (b[i] != 0 || b[i + 1] != 0 || b[i + 2] != 1 || t < 0xf9) { i++; continue; }
                int testa = 8; long c;
                if (t == 0xfc || t == 0xfe) { testa = 16; c = le32(b, i + 12) & 0xffffffffL; }
                else if (t == 0xfd) c = le32(b, i + 4) & 0xffffffffL;
                else if (t == 0xfa || t == 0xf9) c = b[i + 6] & 255 | (b[i + 7] & 255) << 8;
                else { i += 3; continue; }
                if (c > 8 << 20) { i += 3; continue; }
                if (i + testa + c > n) break;
                if (testa == 16) {
                    int v = le32(b, i + 8), se = v & 63, mi = v >> 6 & 63, h = v >> 12 & 31, g = v >> 17 & 31, me = v >> 22 & 15, a = 2000 + (v >>> 26), f = b[i + 5] & 255;
                    boolean ok = me >= 1 && me <= 12 && g >= 1 && h < 24 && mi < 60 && se < 60;
                    pronto = true; cb.arriva(true, ok ? secondi(a, me, g, h, mi, se) : -1, f >= 1 && f <= 60 ? f : 0, b, i + 16, (int) c);
                } else if (t == 0xfd && pronto) cb.arriva(false, -1, 0, b, i + 8, (int) c);
                i += testa + (int) c;
            }
            if (i > 0) { System.arraycopy(b, i, b, 0, n - i); n -= i; }
        }
    }

    // ---- RTSP su TCP ----
    private int cseq, prova; private String regno = "", nonce = "", ses = "", testa = "", sotto = ""; private boolean qop; private String ut, pw;
    static String riga(String h, String nome) { Matcher m = Pattern.compile("(?im)^" + Pattern.quote(nome) + ":[ ]*([^\\r\\n]*)").matcher(h); return m.find() ? m.group(1) : null; }
    private void chiedi(String metodo, String url, String altro) throws IOException {
        String a = ""; int cs = ++cseq;
        if (prova == 1) a = "Authorization: Basic " + base64((ut + ":" + pw).getBytes("UTF-8")) + "\r\n";
        else if (prova == 2) {
            String h1 = md5hex(ut + ":" + regno + ":" + pw), h2 = md5hex(metodo + ":" + url), nc = String.format("%08x", cs);
            a = "Authorization: Digest username=\"" + ut + "\", realm=\"" + regno + "\", nonce=\"" + nonce + "\", uri=\"" + url + "\", response=\""
                + md5hex(qop ? h1 + ":" + nonce + ":" + nc + ":c1a2b3d4:auth:" + h2 : h1 + ":" + nonce + ":" + h2) + "\"" + (qop ? ", qop=auth, nc=" + nc + ", cnonce=\"c1a2b3d4\"" : "") + "\r\n";
        }
        out.write((metodo + " " + url + " RTSP/1.0\r\nCSeq: " + cs + "\r\nUser-Agent: Telecamere\r\n" + a + (ses.isEmpty() ? "" : "Session: " + ses + "\r\n") + altro + "\r\n").getBytes("UTF-8")); out.flush();
    }
    static String base64(byte[] d) {
        String B = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"; StringBuilder e = new StringBuilder();
        for (int i = 0; i < d.length; i += 3) {
            int v = (d[i] & 255) << 16 | (i + 1 < d.length ? (d[i + 1] & 255) << 8 : 0) | (i + 2 < d.length ? d[i + 2] & 255 : 0);
            e.append(B.charAt(v >> 18)).append(B.charAt(v >> 12 & 63)).append(i + 1 < d.length ? B.charAt(v >> 6 & 63) : '=').append(i + 2 < d.length ? B.charAt(v & 63) : '=');
        }
        return e.toString();
    }
    private final byte[] pac = new byte[65536];
    /** Legge un pezzo: un pacchetto video (0) oppure una risposta (il suo codice). */
    private int pezzo(Rtp r) throws IOException {
        int c = uno();
        if (c == '$') { leggi(pac, 0, 3); int ch = pac[0] & 255, n = (pac[1] & 255) << 8 | pac[2] & 255; leggi(pac, 0, n); if (ch == 0) { r.metti(pac, n); return 0; } return -1; }
        if (c == '\r' || c == '\n') return -1;
        ByteArrayOutputStream h = new ByteArrayOutputStream(); h.write(c); int z = 0;
        while (z < 4) { c = uno(); h.write(c); z = c == (z % 2 == 0 ? '\r' : '\n') ? z + 1 : c == '\r' ? 1 : 0; if (h.size() > 16384) throw new IOException("Risposta RTSP non valida"); }
        testa = h.toString("UTF-8"); int n = intero(riga(testa, "Content-Length")); if (n < 0 || n > 1 << 20) throw new IOException("Risposta RTSP non valida");
        byte[] b = new byte[n]; leggi(b, 0, n); sotto = new String(b, "UTF-8");
        return testa.startsWith("RTSP/") && testa.length() > 12 ? intero(testa.substring(9, 12)) : -1;
    }
    private void chiama(String metodo, String url, String altro, Rtp r) throws IOException {
        for (int k = 0; k < 2; k++) {
            chiedi(metodo, url, altro); int c; do c = pezzo(r); while (c <= 0);
            if (c == 401 && prova == 0) {
                Matcher m = Pattern.compile("(?im)^WWW-Authenticate:[ ]*Digest ([^\\r\\n]*)").matcher(testa);
                if (m.find()) { String d = m.group(1); regno = attr(d, "realm"); nonce = attr(d, "nonce"); qop = d.toLowerCase(Locale.US).contains("qop="); prova = 2; } else prova = 1;
                continue;
            }
            if (c == 401 || c == 403) throw new Rifiuto("Utente o password errati");
            if (c != 200) throw new IOException("Il DVR rifiuta il video (RTSP " + c + ")");
            return;
        }
        throw new Rifiuto("Utente o password errati");
    }
    private static String attr(String d, String k) { Matcher m = Pattern.compile("(?i)" + k + "=\"?([^\",]*)").matcher(d); return m.find() ? m.group(1) : ""; }

    /** Diretta RTSP: canale da 1. Torna solo con un'eccezione. */
    void rtsp(String host, int porta, String utente, String password, int canale, boolean leggera, Immagine cb) throws IOException {
        collega(host, porta); ut = utente; pw = password; Rtp r = new Rtp(cb);
        String u = "rtsp://" + host + ":" + porta + "/user=" + utente + "&password=" + password + "&channel=" + canale + "&stream=" + (leggera ? 1 : 0) + ".sdp?";
        chiama("DESCRIBE", u, "Accept: application/sdp\r\n", r);
        String base = riga(testa, "Content-Base"), ctl = ""; if (base == null || base.isEmpty()) base = u;
        boolean video = false, h264 = false;
        for (String l : sotto.split("\\r?\\n")) {
            if (l.startsWith("m=")) { if (video) break; video = l.startsWith("m=video"); }
            else if (video && l.startsWith("a=control:")) ctl = l.substring(10).trim();
            else if (video && l.startsWith("a=rtpmap:")) h264 = l.toUpperCase(Locale.US).contains("H264");
        }
        if (!video) throw new IOException("Nessun video su questo canale");
        if (!h264) throw new IOException("Formato video non supportato (serve H.264)");
        chiama("SETUP", ctl.toLowerCase(Locale.US).startsWith("rtsp://") ? ctl : ctl.isEmpty() || ctl.equals("*") ? base : base + (base.endsWith("/") ? "" : "/") + ctl, "Transport: RTP/AVP/TCP;unicast;interleaved=0-1\r\n", r);
        long ogni = 25; String v = riga(testa, "Session");
        if (v != null) { Matcher m = Pattern.compile("timeout=(\\d+)").matcher(v); if (m.find() && intero(m.group(1)) >= 10) ogni = intero(m.group(1)) / 2; ses = v.split("[; ]")[0]; }
        chiama("PLAY", base, "Range: npt=0.000-\r\n", r);
        long vivo = System.nanoTime(), visto = vivo;
        while (true) {
            if (pezzo(r) == 0) visto = System.nanoTime();
            long o = System.nanoTime();
            if (o - visto > 12000000000L) throw new IOException("Il DVR non invia video");
            if (o - vivo > ogni * 1000000000L) { chiedi("OPTIONS", base, ""); vivo = o; }
        }
    }

    /** Pacchetti RTP H.264 -> immagini intere. */
    static final class Rtp {
        private final Immagine cb; private byte[] a = new byte[262144]; private int n; private boolean vcl, chiave, haOra, viva, fu; private int ora;
        Rtp(Immagine c) { cb = c; }
        private void agg(byte[] d, int da, int l) { if (n + l > a.length) a = java.util.Arrays.copyOf(a, Math.max(a.length * 2, n + l)); System.arraycopy(d, da, a, n, l); n += l; }
        private void uno(int v) { agg(new byte[]{(byte) v}, 0, 1); }
        private void nal(int t) { if (t >= 1 && t <= 5) vcl = true; if (t == 5) chiave = true; uno(0); uno(0); uno(0); uno(1); }
        private void fine() throws IOException { if (n > 0 && vcl) { if (chiave) viva = true; if (viva) cb.arriva(chiave, -1, 0, a, 0, n); n = 0; vcl = chiave = fu = false; } }
        void metti(byte[] p, int l) throws IOException {
            if (l < 12 || (p[0] & 255) >> 6 != 2) return;
            int o = 12 + 4 * (p[0] & 15), ts = (p[4] & 255) << 24 | (p[5] & 255) << 16 | (p[6] & 255) << 8 | p[7] & 255; boolean segno = p[1] < 0;
            if ((p[0] & 16) != 0) { if (o + 4 > l) return; o += 4 + 4 * ((p[o + 2] & 255) << 8 | p[o + 3] & 255); }
            if ((p[0] & 32) != 0) l -= p[l - 1] & 255;
            if (o >= l) return;
            if (haOra && ts != ora) fine();
            ora = ts; haOra = true; int t = p[o] & 31;
            if (t >= 1 && t <= 23) { nal(t); agg(p, o, l - o); }
            else if (t == 24) for (int i = o + 1; i + 2 <= l;) { int k = (p[i] & 255) << 8 | p[i + 1] & 255; i += 2; if (k == 0 || i + k > l) break; nal(p[i] & 31); agg(p, i, k); i += k; }
            else if (t == 28 && l - o > 2) {
                if (p[o + 1] < 0) { nal(p[o + 1] & 31); uno(p[o] & 0xe0 | p[o + 1] & 31); fu = true; }
                if (fu) agg(p, o + 2, l - o - 2);
                if ((p[o + 1] & 0x40) != 0) fu = false;
            }
            if (segno) fine();
        }
    }

    // ---- H.264: SPS e PPS per il decoder ----
    /** {sps, pps} con il prefisso 00 00 00 01, oppure null. */
    static byte[][] parametri(byte[] d, int da, int n) {
        byte[] sps = null, pps = null; int f = da + n, i = da;
        while (i + 3 < f) {
            if (d[i] != 0 || d[i + 1] != 0 || d[i + 2] != 1) { i++; continue; }
            int q = i + 3, t = d[q] & 31, z = q; if (t >= 1 && t <= 5) break;
            while (z < f && !(z + 2 < f && d[z] == 0 && d[z + 1] == 0 && (d[z + 2] == 1 || d[z + 2] == 0))) z++;
            byte[] x = new byte[4 + z - q]; x[3] = 1; System.arraycopy(d, q, x, 4, z - q);
            if (t == 7) sps = x; else if (t == 8) pps = x; i = z;
        }
        return sps == null || pps == null ? null : new byte[][]{sps, pps};
    }
    static int[] misura(byte[] s) {
        byte[] r = new byte[s.length]; int m = 0;
        for (int i = 5; i < s.length; i++) { if (i > 6 && s[i] == 3 && s[i - 1] == 0 && s[i - 2] == 0) continue; r[m++] = s[i]; }
        Bit b = new Bit(r, m * 8); int prof = b.n(8), cr = 1, sep = 0; b.n(16); b.ue();
        if (prof == 100 || prof == 110 || prof == 122 || prof == 244 || prof == 44 || prof == 83 || prof == 86 || prof == 118 || prof == 128) {
            if ((cr = b.ue()) == 3) sep = b.n(1);
            b.ue(); b.ue(); b.n(1);
            if (b.n(1) == 1) for (int i = 0; i < (cr == 3 ? 12 : 8); i++) if (b.n(1) == 1) { int u = 8, x = 8; for (int j = 0; j < (i < 6 ? 16 : 64); j++) { if (x != 0) x = (u + b.se() + 256) % 256; u = x != 0 ? x : u; } }
        }
        b.ue(); int poc = b.ue();
        if (poc == 0) b.ue(); else if (poc == 1) { b.n(1); b.se(); b.se(); int k = b.ue(); while (k-- > 0 && b.p < b.f) b.se(); }
        b.ue(); b.n(1); int w = b.ue() + 1, h = b.ue() + 1, fo = b.n(1); if (fo == 0) b.n(1); b.n(1);
        int l = 0, d = 0, su = 0, giu = 0; if (b.n(1) == 1) { l = b.ue(); d = b.ue(); su = b.ue(); giu = b.ue(); }
        int cx = cr == 0 || cr == 3 || sep == 1 ? 1 : 2, cy = (cr == 1 ? 2 : 1) * (2 - fo); w = w * 16 - cx * (l + d); h = (2 - fo) * h * 16 - cy * (su + giu);
        return w > 0 && h > 0 && w < 16384 && h < 16384 ? new int[]{w, h} : new int[]{704, 576};
    }
    private static final class Bit {
        final byte[] d; final int f; int p; Bit(byte[] x, int n) { d = x; f = n; }
        int n(int k) { int v = 0; while (k-- > 0) { v <<= 1; if (p < f) { v |= d[p >> 3] >> (7 - (p & 7)) & 1; p++; } } return v; }
        int ue() { int z = 0; while (p < f && z < 31 && n(1) == 0) z++; return (1 << z) - 1 + n(z); }
        int se() { int v = ue(); return (v & 1) == 1 ? v / 2 + 1 : -(v / 2); }
    }
}
