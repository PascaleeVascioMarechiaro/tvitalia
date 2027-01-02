package it.tvitalia.siti;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Il filo fra il telefono e la TV, anche da fuori casa. Passa da due smistatori di messaggi pubblici e gratuiti (MQTT su WebSocket), usati insieme perche' uno puo' essere fermo.
    Tutto e' cifrato (AES-GCM) con la chiave che sta solo nel QR e nel telefono che l'ha inquadrato: chi smista vede byte senza senso su un canale con un nome a caso. */
public final class Posta {
    /** Sul filo principale. true se la pagina davanti se ne occupa. */
    interface Ascolto { void arriva(JSONObject m); }
    static final String PAGINA = "https://pascaleevasciomarechiaro.github.io/tvitalia/";
    static String[] SMISTA = {"wss://broker.emqx.io:8084/mqtt", "wss://test.mosquitto.org:8081/mqtt"};
    static volatile Ascolto pagina, navigatore;
    /** Quello che c'e' aperto sullo schermo, da raccontare al telefono. null: niente. */
    interface Davanti { JSONObject stato() throws JSONException; }
    static volatile Davanti davanti;
    /** Nel browser completo il nome della TV e il foglio arrivati dal telefono vanno anche a TV Italia. */
    interface Copia { void copia(String che, String cosa); }
    static volatile Copia copia;
    static String nomeTv(Context x) { return Lista.mem(x).getString("nomeTv", ""); }
    static void nomeTv(Context x, String n) { n = Lista.pulito(n); if (n.length() > 30) n = n.substring(0, 30).trim(); Lista.mem(x).edit().putString("nomeTv", n).apply(); Copia k = copia; if (k != null) k.copia("nome", n); stato(x); }
    private static Posta ora; private static final Handler H = new Handler(Looper.getMainLooper());

    private final Context c; private final String canale; private final byte[] cifra; private volatile boolean fine; private final List<Filo> fili = new ArrayList<Filo>(); private final List<String> visti = new ArrayList<String>();
    private Posta(Context x) { c = x; String k = chiave(x); canale = "tvi/" + esa(impronta("canale" + k)).substring(0, 32); cifra = impronta("cifra" + k); visti.addAll(java.util.Arrays.asList(Lista.mem(x).getString("visti", "").split(","))); for (String s : SMISTA) { Filo f = new Filo(s); fili.add(f); f.start(); } }

    static synchronized void avvia(Context x) { if (ora == null) ora = new Posta(x.getApplicationContext()); }
    static synchronized void ferma() { if (ora != null) { ora.fine = true; for (Filo f : ora.fili) f.chiudi(); ora = null; } }
    static String chiave(Context x) { String k = Lista.mem(x).getString("chiave", ""); if (k.isEmpty()) { byte[] b = new byte[16]; new SecureRandom().nextBytes(b); k = Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP); Lista.mem(x).edit().putString("chiave", k).apply(); } return k; }
    static String indirizzo(Context x) { return PAGINA + "#" + chiave(x); }
    /** Codice nuovo: i telefoni collegati prima non possono piu' mandare niente. */
    static void nuovoCodice(Context x) { ferma(); Lista.mem(x).edit().remove("chiave").remove("visti").remove("telefoni").apply(); avvia(x); }
    static boolean collegata() { Posta p = ora; if (p != null) for (Filo f : p.fili) if (f.dentro) return true; return false; }

    static byte[] impronta(String t) { try { return MessageDigest.getInstance("SHA-256").digest(t.getBytes("UTF-8")); } catch (Exception e) { throw new IllegalStateException(e); } }
    static String esa(byte[] b) { StringBuilder s = new StringBuilder(); for (byte x : b) s.append(Character.forDigit(x >> 4 & 15, 16)).append(Character.forDigit(x & 15, 16)); return s.toString(); }
    /** verso = "tv" o "telefono": un messaggio rispedito indietro non si apre. */
    static byte[] chiudi(byte[] k, String verso, String t) throws Exception { byte[] iv = new byte[12]; new SecureRandom().nextBytes(iv); Cipher z = Cipher.getInstance("AES/GCM/NoPadding"); z.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(k, "AES"), new GCMParameterSpec(128, iv)); z.updateAAD(verso.getBytes("UTF-8")); byte[] d = z.doFinal(t.getBytes("UTF-8")), o = new byte[12 + d.length]; System.arraycopy(iv, 0, o, 0, 12); System.arraycopy(d, 0, o, 12, d.length); return o; }
    static String apri(byte[] k, String verso, byte[] b) throws Exception { Cipher z = Cipher.getInstance("AES/GCM/NoPadding"); z.init(Cipher.DECRYPT_MODE, new SecretKeySpec(k, "AES"), new GCMParameterSpec(128, b, 0, 12)); z.updateAAD(verso.getBytes("UTF-8")); return new String(z.doFinal(b, 12, b.length - 12), "UTF-8"); }

    static void manda(final JSONObject m) {
        final Posta p; synchronized (Posta.class) { p = ora; } if (p == null) return;
        new Thread() { public void run() { try { byte[] b = chiudi(p.cifra, "telefono", m.put("i", Long.toHexString(new SecureRandom().nextLong())).put("d", System.currentTimeMillis()).toString()); for (Filo f : p.fili) f.pubblica(p.canale + "/f", b, false); } catch (Exception e) { /* il telefono richiede */ } } }.start();
    }
    /** Le cose che il telefono mostra: i siti di questa TV e che cosa c'e' aperto. */
    static void stato(Context c) {
        try { JSONObject m = new JSONObject().put("c", "stato").put("foglio", !Lista.fonte(c).isEmpty()).put("siti", Lista.siti(c)).put("aggiunti", Lista.leggi(c, "aggiunti")); String n = nomeTv(c); if (!n.isEmpty()) m.put("tv", n); Davanti d = davanti; JSONObject q = d == null ? null : d.stato(); if (q != null) m.put("nav", q); manda(m); } catch (JSONException e) { /* niente */ }
    }
    private void arrivato(byte[] b) {
        final JSONObject m; try { m = new JSONObject(apri(cifra, "tv", b)); } catch (Exception e) { return; }
        String i = m.optString("i"), cosa = m.optString("c"); long eta = Math.abs(System.currentTimeMillis() - m.optLong("d")); boolean sito = cosa.equals("sito");
        // un comando vecchio non deve muovere la TV piu' tardi; un sito invece aspetta che la TV si accenda
        if (i.isEmpty() || i.length() > 40 || i.contains(",") || eta > (sito ? 3 * 864e5 : 9e5)) return;
        synchronized (visti) { if (visti.contains(i)) return; visti.add(i); while (visti.size() > 200) visti.remove(0); if (sito || cosa.equals("lista")) { StringBuilder s = new StringBuilder(); for (String x : visti.subList(Math.max(0, visti.size() - 60), visti.size())) if (!x.isEmpty()) s.append(x).append(','); Lista.mem(c).edit().putString("visti", s.toString()).apply(); } }
        String t = m.optString("t"); if (t.matches("[0-9a-f]{12}")) telefono(t, m.optString("da"));
        try {
            if (sito) {
                String u = Lista.indirizzo(m.optString("u")); if (u == null) return; JSONObject x = Lista.sito(m.optString("n"), u).put("da", Lista.pulito(m.optString("da"))).put("i", i).put("d", System.currentTimeMillis()).put("nuovo", eta < 6 * 36e5);
                Lista.metti(c, "mandati", x, 12); manda(new JSONObject().put("c", "arrivato").put("id", i));
            } else if (cosa.equals("ciao")) { stato(c); return; }
            else if (cosa.equals("nome")) { nomeTv(c, m.optString("n")); avvisa(new JSONObject()); return; }
            else if (cosa.equals("lista")) { String u = m.optString("u"); if (!u.isEmpty() && (u = Lista.indirizzo(u)) == null) return; Lista.collega(c, u); Copia k = copia; if (k != null) k.copia("lista", u); Lista.aggiorna(c, new Lista.Fatto() { public void fatto(boolean x, String e) { try { manda(new JSONObject().put("c", "lista").put("errore", e).put("quanti", Lista.siti(c).length())); } catch (JSONException y) { /* niente */ } stato(c); avvisa(new JSONObject()); } }); return; }
        } catch (JSONException e) { return; }
        avvisa(m);
    }
    /** I telefoni abbinati a questa TV: il nome che si sono dati e l'ultima volta che si sono fatti vivi. */
    private void telefono(String t, String n) {
        JSONArray v = Lista.leggi(c, "telefoni"), o = new JSONArray(); JSONObject x = null; n = Lista.pulito(n); long ora = System.currentTimeMillis();
        for (int i = 0; i < v.length(); i++) { JSONObject y = v.optJSONObject(i); if (y == null) continue; if (y.optString("t").equals(t)) x = y; else if (o.length() < 11) o.put(y); }
        boolean nuovo = x == null; if (!nuovo && ora - x.optLong("d") < 36e5 && (n.isEmpty() || n.equals(x.optString("n")))) return;
        try { JSONArray q = new JSONArray().put(new JSONObject().put("t", t).put("n", n.isEmpty() && x != null ? x.optString("n") : n).put("d", ora)); for (int i = 0; i < o.length(); i++) q.put(o.get(i)); Lista.mem(c).edit().putString("telefoni", q.toString()).apply(); avvisa(new JSONObject().put("c", "telefono").put("n", n).put("nuovo", nuovo)); } catch (JSONException e) { /* niente */ }
    }
    private static void avvisa(final JSONObject m) { H.post(new Runnable() { public void run() { Ascolto a = navigatore != null ? navigatore : pagina; if (a != null) a.arriva(m); } }); }

    /** Il primo filo collegato: basta che uno dica al telefono che la TV e' accesa. */
    private static Filo ora(List<Filo> l) { for (Filo f : l) if (f.dentro) return f; return null; }

    // ---- un collegamento: WebSocket e, dentro, MQTT 3.1.1 ----
    private final class Filo extends Thread {
        private final URI u; private Socket s; private OutputStream o; private InputStream i; private int resto; volatile boolean dentro;
        Filo(String x) { super("posta"); u = URI.create(x); setDaemon(true); }
        void chiudi() { interrupt(); final Socket x = s; if (x != null) new Thread() { public void run() { try { x.close(); } catch (IOException e) { /* gia' chiuso */ } } }.start(); }
        @Override public void run() {
            long pausa = 3000;
            while (!fine) {
                long t = System.currentTimeMillis();
                try { parla(); } catch (Exception e) { /* si riprova */ } finally { dentro = false; chiudiSolo(); }
                if (System.currentTimeMillis() - t > 60000) pausa = 3000; try { if (!fine) Thread.sleep(pausa); } catch (InterruptedException e) { /* si chiude */ } pausa = Math.min(pausa * 2, 120000);
            }
        }
        private void chiudiSolo() { try { if (s != null) s.close(); } catch (IOException e) { /* gia' chiuso */ } }
        private void parla() throws Exception {
            boolean tls = u.getScheme().equals("wss"); String h = u.getHost(); int p = u.getPort(); s = new Socket(); s.connect(new InetSocketAddress(h, p), 12000); s.setSoTimeout(20000); s.setTcpNoDelay(true);
            if (tls) { SSLSocket z = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault()).createSocket(s, h, p, true); s = z; z.startHandshake(); if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(h, z.getSession())) throw new IOException("certificato"); }
            if (fine) return; byte[] k = new byte[16]; new SecureRandom().nextBytes(k); o = s.getOutputStream(); i = new BufferedInputStream(s.getInputStream()); resto = 0;
            o.write(("GET " + u.getPath() + " HTTP/1.1\r\nHost: " + h + ":" + p + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Key: " + Base64.encodeToString(k, Base64.NO_WRAP) + "\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Protocol: mqtt\r\n\r\n").getBytes("US-ASCII")); o.flush();
            StringBuilder t = new StringBuilder(); while (t.indexOf("\r\n\r\n") < 0) { int x = i.read(); if (x < 0 || t.length() > 8000) throw new EOFException(); t.append((char) x); } if (!t.toString().startsWith("HTTP/1.1 101")) throw new IOException("rifiutato");
            ByteArrayOutputStream q = new ByteArrayOutputStream(); testo(q, "MQTT"); q.write(4); q.write(2); q.write(0); q.write(60); testo(q, "tvi" + Long.toHexString(new SecureRandom().nextLong())); pacco(0x10, q.toByteArray());
            if (tipo() >> 4 != 2) throw new IOException("mqtt"); byte[] r = corpo(); if (r.length < 2 || r[1] != 0) throw new IOException("mqtt");
            q.reset(); q.write(0); q.write(1); testo(q, canale + "/t"); q.write(1); testo(q, canale + "/u"); q.write(1); pacco(0x82, q.toByteArray()); dentro = true; if (this == ora(fili)) stato(c); s.setSoTimeout(30000); int muti = 0;
            while (!fine) {
                int x; try { x = tipo(); muti = 0; } catch (java.net.SocketTimeoutException e) { if (++muti > 3) return; pacco(0xC0, new byte[0]); continue; }
                byte[] b = corpo(); if (x >> 4 != 3 || b.length < 2) continue;
                int n = (b[0] & 255) << 8 | b[1] & 255, d = 2 + n; String dove = new String(b, 2, n, "UTF-8"); if ((x >> 1 & 3) > 0) { pacco(0x40, new byte[] {b[d], b[d + 1]}); d += 2; }
                if (b.length - d < 29) continue; byte[] m = new byte[b.length - d]; System.arraycopy(b, d, m, 0, m.length); arrivato(m);
                if (dove.endsWith("/u")) pubblica(dove, new byte[0], true); // letto: non deve tornare alla prossima accensione
            }
        }
        private void testo(ByteArrayOutputStream q, String t) throws IOException { byte[] b = t.getBytes("UTF-8"); q.write(b.length >> 8); q.write(b.length); q.write(b); }
        void pubblica(String dove, byte[] b, boolean resta) { if (!dentro) return; try { ByteArrayOutputStream q = new ByteArrayOutputStream(); testo(q, dove); q.write(b); pacco(0x30 | (resta ? 1 : 0), q.toByteArray()); } catch (IOException e) { chiudiSolo(); } }
        private void pacco(int tipo, byte[] b) throws IOException { ByteArrayOutputStream q = new ByteArrayOutputStream(); q.write(tipo); int n = b.length; do { int x = n & 127; n >>= 7; q.write(n > 0 ? x | 128 : x); } while (n > 0); q.write(b); quadro(2, q.toByteArray()); }
        private synchronized void quadro(int op, byte[] b) throws IOException {
            ByteArrayOutputStream q = new ByteArrayOutputStream(); q.write(0x80 | op); if (b.length < 126) q.write(0x80 | b.length); else if (b.length < 65536) { q.write(0x80 | 126); q.write(b.length >> 8); q.write(b.length); } else { q.write(0x80 | 127); for (int k = 7; k >= 0; k--) q.write((int) ((long) b.length >> k * 8)); }
            byte[] m = new byte[4]; new SecureRandom().nextBytes(m); q.write(m); for (int k = 0; k < b.length; k++) q.write(b[k] ^ m[k & 3]); o.write(q.toByteArray()); o.flush();
        }
        private int uno() throws IOException { int x = i.read(); if (x < 0) throw new EOFException(); return x; }
        /** Il prossimo byte di dati: i quadri del WebSocket si aprono da soli. */
        private int dato() throws IOException {
            while (resto == 0) {
                int a = uno(); int due = s.getSoTimeout(); s.setSoTimeout(20000);
                try { int b = uno(); long n = b & 127; if (n == 126) n = uno() << 8 | uno(); else if (n == 127) { n = 0; for (int k = 0; k < 8; k++) n = n << 8 | uno(); } if ((b & 128) != 0 || n > 4000000) throw new IOException("quadro"); int op = a & 15; if (op < 8) resto = (int) n; else { byte[] c = new byte[(int) n]; for (int k = 0; k < n; k++) c[k] = (byte) uno(); if (op == 8) throw new EOFException(); if (op == 9) quadro(10, c); } }
                catch (java.net.SocketTimeoutException e) { throw new IOException("a meta'"); } finally { s.setSoTimeout(due); }
            }
            resto--; return uno();
        }
        private int tipo() throws IOException { return dato(); }
        private byte[] corpo() throws IOException { try { int n = 0, k = 0, x; do { x = dato(); n |= (x & 127) << k; k += 7; } while ((x & 128) != 0 && k < 28); if (n > 1000000) throw new IOException("lungo"); byte[] b = new byte[n]; for (k = 0; k < n; k++) b[k] = (byte) dato(); return b; } catch (java.net.SocketTimeoutException e) { throw new IOException("a meta'"); } }
    }
}
