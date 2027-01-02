package it.tvitalia.siti;

import android.app.Activity;
import android.os.Build;
import android.view.Display;
import android.view.WindowManager;

/** Le dirette italiane sono a 25 o 50 immagini al secondo. Con la TV a 60 Hz alcune restano piu' a lungo delle altre e si vedono scatti: mentre c'e' un video cosi' l'uscita passa a 50 Hz, come fanno gia' i canali. */
final class Uscita {
    private int volta, prima;
    /** Con due misure uguali di fila si cambia. Vale finche' la pagina del browser resta aperta. */
    void immagini(Activity a, double fps) {
        int v = Math.abs(fps - 25) < .7 || Math.abs(fps - 50) < 1.2 ? 50 : Math.abs(fps - 30) < .7 || Math.abs(fps - 60) < 1.2 ? 60 : 0; if (v == 0) { prima = 0; return; }
        if (v != prima) { prima = v; return; } if (v == volta) return; volta = v; metti(a, v);
    }
    /** La frequenza che la TV ha gia' adesso: chi si apre sopra la tiene, senno' lo schermo diventa nero un momento a ogni passaggio. */
    static int modo(Activity a) { return Build.VERSION.SDK_INT < 23 ? 0 : a.getWindow().getAttributes().preferredDisplayModeId; }
    void eredita(Activity a, int modo) {
        if (modo <= 0 || Build.VERSION.SDK_INT < 23) return; for (Display.Mode m : a.getWindowManager().getDefaultDisplay().getSupportedModes()) if (m.getModeId() == modo) { WindowManager.LayoutParams l = a.getWindow().getAttributes(); l.preferredDisplayModeId = modo; a.getWindow().setAttributes(l); volta = Math.round(m.getRefreshRate()); }
    }
    private static void metti(Activity a, int voluti) {
        if (Build.VERSION.SDK_INT < 23) return; Display d = a.getWindowManager().getDefaultDisplay(); Display.Mode ora = d.getMode(), scelto = null; 
        for (Display.Mode m : d.getSupportedModes()) if (m.getPhysicalWidth() == ora.getPhysicalWidth() && m.getPhysicalHeight() == ora.getPhysicalHeight() && Math.abs(m.getRefreshRate() - voluti) < .6f && (scelto == null || Math.abs(m.getRefreshRate() - voluti) < Math.abs(scelto.getRefreshRate() - voluti))) scelto = m;
        if (scelto == null) return; WindowManager.LayoutParams l = a.getWindow().getAttributes(); l.preferredDisplayModeId = scelto.getModeId(); a.getWindow().setAttributes(l);
    }
}
