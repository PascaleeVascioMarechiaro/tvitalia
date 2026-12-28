package it.tvitalia.box;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

/** Apre l'app all'accensione del box e la riapre dopo che si e' aggiornato il lettore. */
public class Avvio extends BroadcastReceiver {
    static SharedPreferences memoria(Context c) { return c.getSharedPreferences("avvio", Context.MODE_PRIVATE); }
    static boolean acceso(Context c) { return memoria(c).getBoolean("si", true); }
    /** Da Android 10 un'app puo' aprirsi da sola solo con il permesso "Mostra sopra altre app". */
    static boolean permesso(Context c) { return Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(c); }

    static void apri(Context c) {
        try { c.startActivity(new Intent(c, Principale.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { /* Android non lo consente */ }
    }

    @Override public void onReceive(final Context c, Intent i) {
        boolean cambiato = Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction());
        if (!cambiato && !acceso(c)) return;
        final Context a = c.getApplicationContext();
        apri(a);
        // su molti box la schermata iniziale arriva dopo e copre l'app: si riprova una volta
        final PendingResult r = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { public void run() { if (!Principale.davanti) apri(a); r.finish(); } }, 7000);
    }
}
