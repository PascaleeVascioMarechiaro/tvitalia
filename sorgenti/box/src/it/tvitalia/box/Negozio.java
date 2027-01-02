package it.tvitalia.box;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.Build;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;

/**
 * Le altre app del box (browser, telecamere, YouTube): si scaricano e si installano da Impostazioni, App per il box.
 * Alla pagina: NATA(pacchetto, n) con n 0-100 scaricato, 101 in mano ad Android, 102 manca il permesso, 200 installata,
 * -1 rete, -2 spazio, -3 box non adatto, -4 file rovinato, 300+ errore di Android.
 */
class Negozio extends BroadcastReceiver {
    private static final String PACCHI = "https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/", FATTO = "it.tvitalia.box.APP";
    private static final List<String> APP = Arrays.asList("it.tvitalia.surfing", "it.tvitalia.telecamere", "it.tvitalia.youtube");
    private final Activity a; private final WebView web; private volatile String corso; private static Negozio ora;

    Negozio(Activity x, WebView w) {
        a = x; web = w; w.addJavascriptInterface(new it.tvitalia.siti.Pagina(x, w), "SITI"); IntentFilter f = new IntentFilter(FATTO); Context c = a.getApplicationContext();
        // uno solo alla volta: se l'app si ricrea, quello di prima smette di ascoltare
        if (ora != null) try { c.unregisterReceiver(ora); } catch (RuntimeException e) { /* gia' tolto */ }
        ora = this; if (Build.VERSION.SDK_INT >= 33) c.registerReceiver(this, f, 4 /* RECEIVER_NOT_EXPORTED */); else c.registerReceiver(this, f);
    }
    private void di(final String p, final int n) { a.runOnUiThread(new Runnable() { public void run() { try { web.evaluateJavascript("window.NATA&&NATA('" + p + "'," + n + ")", null); } catch (RuntimeException e) { /* pagina gia' chiusa */ } } }); }

    /** Versione installata, 0 se non c'e'. */
    @JavascriptInterface public int versione(String p) { try { return a.getPackageManager().getPackageInfo(p, 0).versionCode; } catch (Exception e) { return 0; } }
    @JavascriptInterface public boolean apri(String p) {
        if (!APP.contains(p)) return false;
        Intent i = a.getPackageManager().getLeanbackLaunchIntentForPackage(p); if (i == null) i = a.getPackageManager().getLaunchIntentForPackage(p);
        // il browser completo legge lo stesso foglio di siti
        if (i != null && p.equals(APP.get(0))) i.putExtra("lista", it.tvitalia.siti.Lista.fonte(a)).putExtra("modo", a.getWindow().getAttributes().preferredDisplayModeId);
        try { a.startActivity(i); return true; } catch (Exception e) { return false; }
    }
    /** Chiede ad Android di togliere la TV Italia vecchia. */
    @JavascriptInterface public void togli() { try { a.startActivity(new Intent(Intent.ACTION_DELETE, Uri.parse("package:it.tvitalia.box"))); } catch (Exception e) { /* si toglie dalle impostazioni del box */ } }
    /** quali = "abi:impronta:byte:parti,..." (abi "tutti" se il file e' uno solo per ogni box); file = base + abi + ".1", ".2"... */
    @JavascriptInterface public synchronized void installa(final String p, final String base, final String quali) {
        if (corso != null || !APP.contains(p) || !base.startsWith(PACCHI) || base.contains("..")) return;
        corso = p;
        new Thread() { public void run() { int n = -1; try { n = lavora(p, base, quali); } catch (Exception e) { /* resta -1: rete */ } finally { corso = null; di(p, n); } } }.start();
    }
    private int lavora(String p, String base, String quali) throws Exception {
        String abi = null; String[] q = null;
        for (String x : quali.split(",")) if (x.startsWith("tutti:")) { abi = "tutti"; q = x.split(":"); }
        if (abi == null) for (String b : Build.SUPPORTED_ABIS) { for (String x : quali.split(",")) if (x.startsWith(b + ":")) { abi = b; q = x.split(":"); break; } if (abi != null) break; }
        if (abi == null || p.equals(APP.get(0)) && Build.VERSION.SDK_INT < 26) return -3;
        long lungo = Long.parseLong(q[2]); int parti = Integer.parseInt(q[3]);
        File d = new File(a.getFilesDir(), "app"); d.mkdirs(); File f = new File(d, p + "-" + q[1].substring(0, 16) + ".apk");
        // delle versioni vecchie della stessa app non serve piu' la copia
        File[] v = d.listFiles(); if (v != null) for (File x : v) if (x.getName().startsWith(p + "-") && !x.equals(f)) x.delete();
        // Android ne fa una copia sua: serve spazio per tutte e due
        if (d.getUsableSpace() < lungo - f.length() + lungo * 2 + (50L << 20)) return -2;
        if (f.length() != lungo) scarica(p, f, base + abi, lungo, parti);
        if (!impronta(f).equals(q[1])) { f.delete(); return -4; }
        PackageInfo i = a.getPackageManager().getPackageArchiveInfo(f.getPath(), 0); if (i == null || !p.equals(i.packageName)) { f.delete(); return -4; }
        if (Build.VERSION.SDK_INT >= 26 && !a.getPackageManager().canRequestPackageInstalls()) {
            try { a.startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()))); return 102; } catch (Exception e) { /* questo box non ha la schermata: ci pensa la finestra di Android */ }
        }
        PackageInstaller pi = a.getPackageManager().getPackageInstaller(); PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL); sp.setAppPackageName(p); sp.setSize(lungo);
        PackageInstaller.Session s = pi.openSession(pi.createSession(sp)); boolean dato = false;
        try {
            try (InputStream in = new FileInputStream(f); OutputStream o = s.openWrite("app", 0, lungo)) { byte[] b = new byte[1 << 16]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); s.fsync(o); }
            Intent r = new Intent(FATTO).setPackage(a.getPackageName()).putExtra("app", p);
            s.commit(PendingIntent.getBroadcast(a, APP.indexOf(p) + 20, r, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)).getIntentSender()); dato = true;
        } finally { if (!dato) try { s.abandon(); } catch (Exception e) { /* gia' chiusa */ } }
        return 101;
    }
    /** Il file resta sul box finche' l'app non e' installata: se cade la rete si riparte da dove si era arrivati. */
    private void scarica(String p, File f, String base, long lungo, int parti) throws IOException {
        long[] l = new long[parti]; long prima = 0; int detto = -1;
        if (f.length() > lungo) f.delete();
        try (RandomAccessFile o = new RandomAccessFile(f, "rw")) {
            for (int k = 0; k < parti; k++) {
                long gia = o.length() - prima; HttpURLConnection c = (HttpURLConnection) new URL(base + "." + (k + 1)).openConnection();
                try {
                    c.setConnectTimeout(10000); c.setReadTimeout(20000); c.setRequestProperty("Accept-Encoding", "identity"); c.setRequestMethod("HEAD");
                    if (c.getResponseCode() != 200) throw new IOException("rete"); l[k] = Long.parseLong(c.getHeaderField("Content-Length"));
                } finally { c.disconnect(); }
                if (gia >= l[k]) { prima += l[k]; continue; }
                c = (HttpURLConnection) new URL(base + "." + (k + 1)).openConnection();
                try {
                    c.setConnectTimeout(10000); c.setReadTimeout(20000); c.setRequestProperty("Accept-Encoding", "identity"); if (gia > 0) c.setRequestProperty("Range", "bytes=" + gia + "-");
                    int e = c.getResponseCode(); if (e != 200 && e != 206) throw new IOException("rete"); if (e == 200) gia = 0;
                    o.setLength(prima + gia); o.seek(prima + gia); byte[] b = new byte[1 << 16]; int n; InputStream in = c.getInputStream();
                    while ((n = in.read(b)) > 0) { o.write(b, 0, n); if (o.length() > lungo) throw new IOException("lungo"); int x = (int) (o.length() * 100 / lungo); if (x != detto) di(p, detto = x); }
                } finally { c.disconnect(); }
                if (o.length() != prima + l[k]) throw new IOException("a meta'"); prima += l[k];
            }
        }
    }
    private static String impronta(File f) throws Exception {
        MessageDigest m = MessageDigest.getInstance("SHA-256"); byte[] b = new byte[1 << 16]; int n;
        try (InputStream i = new FileInputStream(f)) { while ((n = i.read(b)) > 0) m.update(b, 0, n); }
        StringBuilder t = new StringBuilder(); for (byte x : m.digest()) t.append(String.format("%02x", x)); return t.toString();
    }
    @Override public void onReceive(Context c, Intent i) {
        int e = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1); String p = i.getStringExtra("app"); if (p == null) return;
        if (e == PackageInstaller.STATUS_PENDING_USER_ACTION) { Intent x = i.getParcelableExtra(Intent.EXTRA_INTENT); try { a.startActivity(x); } catch (Exception y) { di(p, 301); } return; }
        if (e == 0) { File[] v = new File(a.getFilesDir(), "app").listFiles(); if (v != null) for (File x : v) if (x.getName().startsWith(p + "-")) x.delete(); }
        di(p, e == 0 ? 200 : 300 + e);
    }
}
