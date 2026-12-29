package it.tvitalia.box;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiConfiguration;
import android.net.wifi.WifiManager;
import android.net.wifi.WifiNetworkSuggestion;
import android.os.Build;
import android.provider.Settings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Il Wi-Fi scelto da dentro l'app quando Internet manca.
 * Fino ad Android 9 l'app accende il Wi-Fi e si collega da sola; da Android 11 consegna rete e password ad Android, che chiede una conferma;
 * dove nessuna delle due strade c'e' si aprono le impostazioni del box. La password non viene conservata ne' scritta da nessuna parte.
 */
@SuppressWarnings("deprecation")
final class Wifi {
    static final int PERMESSO = 41, FINESTRA = 42;
    interface Avviso { void di(String cosa); }

    private final Activity a;
    private final Avviso avviso;
    private final WifiManager w;
    private boolean ascolta;
    private int mia = -1;
    private String nome = "";

    Wifi(Activity a, Avviso avviso) {
        this.a = a; this.avviso = avviso;
        w = (WifiManager) a.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    }

    // ---- che cosa succede ----
    private final ConnectivityManager.NetworkCallback rete = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { avviso.di("rete"); }
        @Override public void onLost(Network n) { avviso.di("rete"); }
    };
    private final BroadcastReceiver radio = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (WifiManager.SUPPLICANT_STATE_CHANGED_ACTION.equals(i.getAction())) {
                if (mia >= 0 && i.getIntExtra(WifiManager.EXTRA_SUPPLICANT_ERROR, -1) == WifiManager.ERROR_AUTHENTICATING) { rimetti(true); avviso.di("password"); }
            } else avviso.di("reti");
        }
    };
    void via() {
        if (ascolta) return;
        ascolta = true;
        IntentFilter f = new IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        f.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        f.addAction(WifiManager.SUPPLICANT_STATE_CHANGED_ACTION);
        try { a.registerReceiver(radio, f); } catch (Exception e) { /* si va avanti chiedendo lo stato */ }
        try { ((ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE)).registerNetworkCallback(new NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(), rete); } catch (Exception e) { /* come sopra */ }
    }
    void basta() {
        if (!ascolta) return;
        ascolta = false;
        try { a.unregisterReceiver(radio); } catch (Exception e) { /* non era registrato */ }
        try { ((ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE)).unregisterNetworkCallback(rete); } catch (Exception e) { /* non era registrato */ }
    }

    // ---- com'e' messo il box ----
    /** "d" si collega l'app, "f" conferma Android in una sua finestra, "s" solo dalle impostazioni del box, "n" il box non ha il Wi-Fi. */
    private String modo() {
        if (w == null || !a.getPackageManager().hasSystemFeature(PackageManager.FEATURE_WIFI)) return "n";
        if (Build.VERSION.SDK_INT < 29) return "d";
        if (Build.VERSION.SDK_INT >= 30 && new Intent(Settings.ACTION_WIFI_ADD_NETWORKS).resolveActivity(a.getPackageManager()) != null) return "f";
        return "s";
    }
    private boolean permesso() { return Build.VERSION.SDK_INT < 23 || a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED; }
    /** Android fa vedere le reti vicine solo con la posizione accesa. */
    private boolean posizione() {
        if (Build.VERSION.SDK_INT < 23) return true;
        try {
            LocationManager l = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
            if (l == null) return false;
            if (Build.VERSION.SDK_INT >= 28) return l.isLocationEnabled();
            return Settings.Secure.getInt(a.getContentResolver(), Settings.Secure.LOCATION_MODE, 0) != 0;
        } catch (Exception e) { return false; }
    }
    private static String pulito(String s) { return s == null ? "" : s.length() > 1 && s.startsWith("\"") && s.endsWith("\"") ? s.substring(1, s.length() - 1) : s; }
    private Map<String, Integer> salvate() {
        Map<String, Integer> m = new HashMap<>();
        try { List<WifiConfiguration> l = w.getConfiguredNetworks(); if (l != null) for (WifiConfiguration c : l) m.put(pulito(c.SSID), c.networkId); } catch (Exception e) { /* Android non le fa vedere */ }
        return m;
    }
    private static String chiave(String c) {
        if (c == null) return "aperta";
        if (c.contains("EAP")) return "altro";
        if (c.contains("PSK")) return "wpa";
        if (c.contains("SAE")) return "wpa3";
        if (c.contains("WEP")) return "altro";
        return "aperta";
    }

    String stato() {
        try {
            JSONObject o = new JSONObject();
            String m = modo();
            o.put("m", m).put("a", !"n".equals(m) && w.isWifiEnabled()).put("p", permesso()).put("g", posizione());
            JSONArray r = new JSONArray();
            if (!"n".equals(m) && permesso()) try {
                String c = pulito(w.getConnectionInfo() == null ? "" : w.getConnectionInfo().getSSID());
                o.put("c", c.contains("unknown ssid") ? "" : c);
                Map<String, Integer> s = salvate();
                Map<String, ScanResult> t = new HashMap<>();
                for (ScanResult x : w.getScanResults()) if (x.SSID != null && !x.SSID.isEmpty() && (!t.containsKey(x.SSID) || t.get(x.SSID).level < x.level)) t.put(x.SSID, x);
                for (ScanResult x : t.values()) r.put(new JSONObject().put("n", x.SSID).put("l", WifiManager.calculateSignalLevel(x.level, 5)).put("d", x.level).put("k", chiave(x.capabilities)).put("s", s.containsKey(x.SSID)));
            } catch (Exception e) { /* elenco vuoto */ }
            return o.put("r", r).toString();
        } catch (Exception e) { return "{}"; }
    }

    // ---- comandi ----
    void chiedi() {
        if (permesso()) { avviso.di("permesso"); return; }
        a.runOnUiThread(new Runnable() { public void run() { a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, PERMESSO); } });
    }
    void cerca() { try { w.startScan(); } catch (Exception e) { /* restano le reti gia' viste */ } }
    /** Fino ad Android 9 accende il Wi-Fi e riprova le reti gia' note; dopo Android non lo permette alle app. */
    boolean accendi() {
        if (Build.VERSION.SDK_INT >= 29 || "n".equals(modo())) return false;
        try { if (!w.isWifiEnabled()) return w.setWifiEnabled(true); return w.reconnect(); } catch (Exception e) { return false; }
    }
    boolean impostazioni() {
        for (String x : new String[]{Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_WIRELESS_SETTINGS, Settings.ACTION_SETTINGS})
            try { a.startActivity(new Intent(x)); return true; } catch (Exception e) { /* questa schermata sul box non c'e' */ }
        return false;
    }

    void collega(final String n, final String p, final String k) {
        final String m = modo();
        a.runOnUiThread(new Runnable() { public void run() {
            try {
                if (m.equals("d")) avviso.di(diretto(n, p, k) ? "provo" : "no");
                else if (m.equals("f")) a.startActivityForResult(Nuovo.richiesta(n, p, k), FINESTRA);
                else avviso.di("no");
            } catch (IllegalArgumentException e) { avviso.di("password"); }
            catch (Exception e) { avviso.di("no"); }
        } });
    }
    private boolean diretto(String n, String p, String k) {
        if (!w.isWifiEnabled()) w.setWifiEnabled(true);
        Integer nota = salvate().get(n);
        int id = -1;
        if (p.isEmpty() && nota != null) id = nota;
        else {
            WifiConfiguration c = new WifiConfiguration();
            c.SSID = "\"" + n + "\"";
            if (k.equals("aperta")) c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE);
            else c.preSharedKey = p.matches("[0-9a-fA-F]{64}") ? p : "\"" + p + "\"";
            if (nota != null) { c.networkId = nota; id = w.updateNetwork(c); c.networkId = -1; }
            if (id < 0) id = w.addNetwork(c);
        }
        if (id < 0) return false;
        w.disconnect();
        if (!w.enableNetwork(id, true)) return false;
        w.reconnect();
        w.saveConfiguration();
        mia = id; nome = n;
        return true;
    }
    /** Provare una rete mette in pausa le altre: qui si riattivano. Se la password era sbagliata la rete nuova si toglie. */
    void rimetti(boolean togli) {
        if (Build.VERSION.SDK_INT >= 29 || mia < 0) return;
        try {
            if (togli) w.removeNetwork(mia);
            for (Map.Entry<String, Integer> x : salvate().entrySet()) if (x.getValue() != mia) w.enableNetwork(x.getValue(), false);
            w.saveConfiguration();
        } catch (Exception e) { /* restano com'erano */ }
        mia = -1; nome = "";
    }

    void risposta(int esito, Intent d) {
        ArrayList<Integer> l = Build.VERSION.SDK_INT >= 30 && d != null ? d.getIntegerArrayListExtra(Settings.EXTRA_WIFI_NETWORK_RESULT_LIST) : null;
        boolean si = esito == Activity.RESULT_OK && (l == null || l.isEmpty() || l.get(0) != Settings.ADD_WIFI_RESULT_ADD_OR_UPDATE_FAILED);
        avviso.di(si ? "provo" : esito == Activity.RESULT_CANCELED ? "annullato" : "no");
    }

    /** Classi che esistono solo da Android 10 in poi: stanno a parte cosi' i box vecchi non le caricano. */
    private static final class Nuovo {
        static Intent richiesta(String n, String p, String k) {
            WifiNetworkSuggestion.Builder b = new WifiNetworkSuggestion.Builder().setSsid(n);
            if (k.equals("wpa")) b.setWpa2Passphrase(p); else if (k.equals("wpa3")) b.setWpa3Passphrase(p);
            ArrayList<WifiNetworkSuggestion> l = new ArrayList<>();
            l.add(b.build());
            return new Intent(Settings.ACTION_WIFI_ADD_NETWORKS).putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, l);
        }
    }
}
