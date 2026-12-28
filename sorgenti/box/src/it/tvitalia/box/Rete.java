package it.tvitalia.box;

import android.content.Context;
import android.os.Build;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

final class Rete {
    static final String CHI = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Mobile Safari/537.36";
    static final class Risposta { int stato = 502; InputStream dati = new ByteArrayInputStream(new byte[0]); }

    /** Si collega solo quando la pagina comincia a leggere: nei WebView vecchi la richiesta arriva sul filo che serve tutta l'interfaccia. Prima i tre caratteri dell'esito, poi i dati. */
    static final class Pigra extends InputStream {
        private final String u; private final boolean solo;
        private byte[] testa; private int n; private InputStream d; private volatile boolean chiusa;
        Pigra(String u, boolean solo) { this.u = u; this.solo = solo; }
        private void via() {
            if (testa != null) return;
            Risposta r = Rete.apri(u);
            testa = Integer.toString(r.stato).getBytes();
            d = r.dati;
            if (solo || chiusa) { try { d.close(); } catch (Exception e) { /* gia' chiusa */ } d = new ByteArrayInputStream(new byte[0]); }
        }
        @Override public int read() throws java.io.IOException { byte[] b = new byte[1]; return read(b, 0, 1) < 1 ? -1 : b[0] & 255; }
        @Override public int read(byte[] b, int o, int l) throws java.io.IOException {
            if (l < 1) return 0;
            via();
            if (n < testa.length) { int k = Math.min(l, testa.length - n); System.arraycopy(testa, n, b, o, k); n += k; return k; }
            return d.read(b, o, l);
        }
        @Override public void close() throws java.io.IOException { chiusa = true; if (d != null) d.close(); }
    }

    static Risposta apri(String u) {
        Risposta r = new Risposta();
        try {
            for (int giri = 0; giri < 8; giri++) {
                URL x = new URL(u);
                if (!x.getProtocol().equals("http") && !x.getProtocol().equals("https")) return r;
                HttpURLConnection c = (HttpURLConnection) x.openConnection();
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(9000);
                c.setReadTimeout(20000);
                c.setRequestProperty("User-Agent", CHI);
                c.setRequestProperty("Accept", "*/*");
                c.setRequestProperty("Accept-Encoding", "identity");
                int s = c.getResponseCode();
                if (s >= 300 && s < 400 && c.getHeaderField("Location") != null) { u = new URL(x, c.getHeaderField("Location")).toString(); c.disconnect(); continue; }
                r.stato = s < 300 ? 200 : s < 400 ? 502 : s;
                if (s < 300) r.dati = c.getInputStream(); else c.disconnect();
                return r;
            }
        } catch (Exception e) { r.stato = 502; }
        return r;
    }

    private static X509TrustManager gestore(KeyStore k) throws Exception {
        TrustManagerFactory f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        f.init(k);
        for (TrustManager t : f.getTrustManagers()) if (t instanceof X509TrustManager) return (X509TrustManager) t;
        throw new IllegalStateException();
    }

    /** I box con Android vecchio non conoscono le autorita' di certificazione usate oggi da molti siti: si aggiungono a quelle di sistema. */
    static void prepara(Context c) {
        if (Build.VERSION.SDK_INT >= 26) return;
        try {
            KeyStore k = KeyStore.getInstance(KeyStore.getDefaultType());
            k.load(null, null);
            CertificateFactory f = CertificateFactory.getInstance("X.509");
            for (String n : new String[]{"isrg1.pem", "isrg2.pem"}) try (InputStream i = c.getAssets().open(n)) { k.setCertificateEntry(n, f.generateCertificate(i)); }
            final X509TrustManager sis = gestore(null), mio = gestore(k);
            SSLContext s = SSLContext.getInstance("TLS");
            s.init(null, new TrustManager[]{new X509TrustManager() {
                @Override public void checkClientTrusted(X509Certificate[] a, String b) throws CertificateException { sis.checkClientTrusted(a, b); }
                @Override public void checkServerTrusted(X509Certificate[] a, String b) throws CertificateException { try { sis.checkServerTrusted(a, b); } catch (CertificateException e) { mio.checkServerTrusted(a, b); } }
                @Override public X509Certificate[] getAcceptedIssuers() { return sis.getAcceptedIssuers(); }
            }}, null);
            HttpsURLConnection.setDefaultSSLSocketFactory(s.getSocketFactory());
        } catch (Exception e) { /* resta quello di sistema */ }
    }
}
