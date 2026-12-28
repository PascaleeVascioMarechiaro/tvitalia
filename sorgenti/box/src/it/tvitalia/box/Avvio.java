package it.tvitalia.box;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;

/** Apre l'app all'accensione del box e la riapre dopo che si e' aggiornata. Ricorda se il box l'ha impedito, cosi' l'app puo' proporre un'altra strada. */
public class Avvio extends BroadcastReceiver {
    static SharedPreferences memoria(Context c) { return c.getSharedPreferences("avvio", Context.MODE_PRIVATE); }
    static boolean acceso(Context c) { return memoria(c).getBoolean("si", true); }
    /** Da Android 10 un'app puo' aprirsi da sola solo con il permesso "Mostra sopra altre app". */
    static boolean permesso(Context c) { return Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(c); }
    /** Quante volte il box e' stato acceso (Android 7 e successivi), 0 se non si sa. */
    static int accensioni(Context c) { return Settings.Global.getInt(c.getContentResolver(), "boot_count", 0); }

    static Intent iniziale() { return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME); }
    /** TV Italia e' la schermata iniziale del box? */
    static boolean casa(Context c) {
        try {
            ResolveInfo r = c.getPackageManager().resolveActivity(iniziale().addCategory(Intent.CATEGORY_DEFAULT), PackageManager.MATCH_DEFAULT_ONLY);
            return r != null && r.activityInfo != null && c.getPackageName().equals(r.activityInfo.packageName);
        } catch (Exception e) { return false; }
    }
    static void impostaCasa(Context c, boolean si) {
        c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, "it.tvitalia.box.Casa"), si ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
    }

    /** 0 spenta, 1 pronta, 2 manca il permesso, 3 all'ultima accensione il box non l'ha lasciata aprire, 4 e' la schermata iniziale. */
    static int stato(Context c) {
        if (casa(c)) return 4;
        if (!acceso(c)) return 0;
        if (!permesso(c)) return 2;
        SharedPreferences m = memoria(c);
        int n = accensioni(c);
        if (!m.contains("primo")) m.edit().putInt("primo", n).commit();
        if (m.getBoolean("bloccata", false)) return 3;
        // l'avviso di accensione arriva di solito entro un minuto: se dopo tre non c'e' stato, il box non lo da' a questa app
        if (n > 0 && m.getInt("primo", n) < n && m.getInt("visto", 0) != n && SystemClock.elapsedRealtime() > 180000) return 3;
        return 1;
    }

    static void apri(Context c) {
        try { c.startActivity(new Intent(c, Principale.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { /* Android non lo consente */ }
    }

    @Override public void onReceive(final Context c, Intent i) {
        final boolean cambiato = Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction());
        final Context a = c.getApplicationContext();
        if (!cambiato) memoria(a).edit().putInt("visto", accensioni(a)).commit();
        if (!cambiato && !acceso(c)) return;
        apri(a);
        // su molti box la schermata iniziale arriva dopo e copre l'app: si riprova qualche volta
        final long[] quando = (i.getFlags() & Intent.FLAG_RECEIVER_FOREGROUND) != 0 ? new long[]{3000, 7500} : new long[]{4000, 10000, 20000, 32000};
        final PendingResult r = goAsync();
        final Handler h = new Handler(Looper.getMainLooper());
        for (int k = 0; k < quando.length; k++) {
            final boolean ultimo = k == quando.length - 1;
            h.postDelayed(new Runnable() { public void run() {
                if (!Principale.davanti) { if (!ultimo) apri(a); }
                if (!cambiato && permesso(a) && (Principale.davanti || ultimo)) memoria(a).edit().putBoolean("bloccata", !Principale.aperta).commit();
                if (ultimo) r.finish();
            } }, quando[k]);
        }
    }
}
