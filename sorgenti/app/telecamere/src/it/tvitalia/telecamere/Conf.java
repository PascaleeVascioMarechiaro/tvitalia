package it.tvitalia.telecamere;

import android.content.Context;
import android.content.SharedPreferences;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Impostazioni, solo in questo apparecchio. Nell'app non c'e' scritto nessun indirizzo: quello di casa lo cerca lei. */
final class Conf {
    static final int CAMERE = 8;
    private final SharedPreferences p;
    Conf(Context c) { p = c.getSharedPreferences("dvr", Context.MODE_PRIVATE); }
    String testo(String k) { return p.getString(k, k.equals("utente") ? "admin" : k.equals("video") ? "554" : k.equals("dvr") ? "34567" : ""); }
    void metti(String k, String v) { p.edit().putString(k, v.trim()).apply(); }
    private static int porta(String t, int se) { try { int n = Integer.parseInt(t.trim()); return n > 0 && n < 65536 ? n : se; } catch (NumberFormatException e) { return se; } }

    static final class Strada { String host; int video, dvr; boolean fuori; String utente, password; }
    private volatile Strada ultima;
    void dimentica() { ultima = null; }
    /** Prima il DVR di casa; quello da fuori ("nome:porta video:porta registrazioni") solo se da casa non risponde. */
    synchronized Strada strada() {
        if (ultima != null) return ultima;
        Strada s = new Strada(); s.utente = testo("utente"); s.password = testo("password");
        s.host = testo("casa"); s.video = porta(testo("video"), 554); s.dvr = porta(testo("dvr"), 34567);
        String f = testo("fuori");
        if (!f.isEmpty() && (s.host.isEmpty() || !Dvr.risponde(s.host, s.dvr, 2500) && !Dvr.risponde(s.host, s.video, 1500))) {
            String[] x = f.split(":"); s.host = x[0].trim(); s.fuori = true;
            s.video = x.length > 1 ? porta(x[1], 554) : 554; s.dvr = x.length > 2 ? porta(x[2], 34567) : 34567;
        }
        if (s.host.isEmpty()) return null;
        return ultima = s;
    }

    /** Prova tutti gli indirizzi della rete di casa e torna il primo con la porta del DVR aperta, oppure null. */
    static String cerca(final int porta) {
        final AtomicReference<String> t = new AtomicReference<String>(); ExecutorService e = Executors.newFixedThreadPool(48);
        try {
            for (NetworkInterface i : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!i.isUp() || i.isLoopback() || i.isPointToPoint()) continue;
                for (InetAddress a : Collections.list(i.getInetAddresses())) {
                    if (!(a instanceof Inet4Address) || !a.isSiteLocalAddress()) continue;
                    String mio = a.getHostAddress(), base = mio.substring(0, mio.lastIndexOf('.') + 1);
                    for (int n = 1; n < 255; n++) {
                        final String h = base + n; if (h.equals(mio)) continue;
                        e.execute(new Runnable() { public void run() { if (t.get() == null && Dvr.risponde(h, porta, 700)) t.compareAndSet(null, h); } });
                    }
                }
            }
            e.shutdown(); e.awaitTermination(15, TimeUnit.SECONDS);
        } catch (Exception x) { /* rete assente */ }
        e.shutdownNow(); return t.get();
    }
}
