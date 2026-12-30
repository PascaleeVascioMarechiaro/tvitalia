package it.tvitalia.telecamere;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

/** Telecamere per il telecomando: griglia, telecamera intera, registrazioni, impostazioni. */
public class Principale extends Activity {
    private static final int GRIGLIA = 0, INTERA = 1, ELENCO = 2, FILM = 3, OPZIONI = 4;
    private static final int VERDE = 0xff0a2a25, AVORIO = 0xfff3ead7, OTTONE = 0xffd8b36a, TENUE = 0xffa9c3ba;
    private Conf conf; private FrameLayout base; private int dove, H, W, su; private boolean davanti;
    private final List<Riquadro> riq = new ArrayList<Riquadro>(); private final List<TextView> tasti = new ArrayList<TextView>();
    // registrazioni
    private int rCam, rGiorno, rSel; private List<Dvr.Rec> rec; private Dvr ricerca; private int rNum; private Film film; private Dvr.Rec inCorso; private TextView fOra, fMsg; private int oSel;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        conf = new Conf(this); base = new FrameLayout(this); base.setBackgroundColor(VERDE); setContentView(base);
        File[] v = getCacheDir().listFiles(); if (v != null) for (File x : v) if (x.getName().startsWith("film")) x.delete();
    }
    @Override protected void onResume() {
        super.onResume(); davanti = true; W = getResources().getDisplayMetrics().widthPixels; H = getResources().getDisplayMetrics().heightPixels;
        if (conf.testo("casa").isEmpty() && conf.testo("fuori").isEmpty()) { opzioni(); trova(); } else if (dove == OPZIONI) opzioni(); else if (dove == INTERA) intera(su); else griglia();
    }
    @Override protected void onPause() { super.onPause(); davanti = false; pulisci(); if (dove == FILM) dove = ELENCO; conf.dimentica(); }

    private int px(int n) { return n * H / 1080; }
    private void pulisci() {
        rNum++; if (ricerca != null) { ricerca.ferma(); ricerca = null; }
        for (Riquadro r : riq) r.avvisa();
        for (Riquadro r : riq) r.ferma();
        riq.clear(); tasti.clear(); if (film != null) { film.chiudi(); film = null; } base.removeAllViews();
    }
    private TextView scritta(String t, int g, int colore) { TextView x = new TextView(this); x.setText(t); x.setTextSize(0, px(g)); x.setTextColor(colore); return x; }
    private void posa(View v, int x, int y, int w, int h) { FrameLayout.LayoutParams l = new FrameLayout.LayoutParams(w < 0 ? w : px(w), h < 0 ? h : px(h)); l.leftMargin = px(x); l.topMargin = px(y); base.addView(v, l); }
    private void accendi(TextView t, boolean si) { GradientDrawable g = new GradientDrawable(); g.setCornerRadius(px(14)); g.setColor(si ? AVORIO : 0x1affffff); t.setBackground(g); t.setTextColor(si ? VERDE : AVORIO); }
    private TextView tasto(String t) { TextView x = scritta(t, 34, AVORIO); x.setGravity(Gravity.CENTER); x.setPadding(px(36), px(14), px(36), px(14)); accendi(x, false); return x; }
    private void avviso(String t) { Toast.makeText(this, t, Toast.LENGTH_LONG).show(); }

    // ---- griglia ----
    private void griglia() {
        pulisci(); dove = GRIGLIA; int w = 436, h = 372, x0 = 64, y0 = 64;
        for (int i = 0; i < Conf.CAMERE; i++) {
            final int k = i; Riquadro r = new Riquadro(this, conf, i, true, i * 200, px(28)); riq.add(r); posa(r, x0 + i % 4 * (w + 16), y0 + i / 4 * (h + 16), w, h);
            r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { intera(k); } });
        }
        String[] n = {"Registrazioni", "Impostazioni"};
        for (int i = 0; i < 2; i++) { final int k = 8 + i; TextView t = tasto(n[i]); tasti.add(t); posa(t, 64 + i * 380, 860, 360, 80); t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { su = k; okGriglia(); } }); }
        TextView a = scritta("OK: ingrandisci, ancora OK: le sue registrazioni. Gi\u00f9: impostazioni", 30, TENUE); posa(a, 64, 966, -2, -2);
        segnaGriglia();
    }
    private void segnaGriglia() { for (int i = 0; i < riq.size(); i++) riq.get(i).bordo(i == su, px(8)); for (int i = 0; i < tasti.size(); i++) accendi(tasti.get(i), su == 8 + i); }
    private void okGriglia() { if (su < 8) intera(su); else if (su == 8) elenco(); else opzioni(); }
    private void tastiGriglia(int k) {
        if (su < 8) rCam = su;
        if (k == KeyEvent.KEYCODE_DPAD_RIGHT) { if (su < 7) su++; else if (su == 8) su = 9; }
        else if (k == KeyEvent.KEYCODE_DPAD_LEFT) { if (su > 0 && su < 8) su--; else if (su == 9) su = 8; }
        else if (k == KeyEvent.KEYCODE_DPAD_DOWN) su = su < 4 ? su + 4 : su < 6 ? 8 : su < 8 ? 9 : su;
        else if (k == KeyEvent.KEYCODE_DPAD_UP) su = su == 8 ? 4 : su == 9 ? 6 : su > 3 ? su - 4 : su;
        segnaGriglia();
    }

    // ---- una telecamera intera ----
    private void intera(int c) {
        pulisci(); dove = INTERA; su = c; Riquadro r = new Riquadro(this, conf, c, false, 0, px(36)); riq.add(r); base.addView(r, new FrameLayout.LayoutParams(-1, -1));
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { griglia(); } });
    }

    // ---- registrazioni ----
    private Calendar giorno() { Calendar c = Calendar.getInstance(); c.add(Calendar.DAY_OF_MONTH, -rGiorno); return c; }
    private String nomeGiorno() { return rGiorno == 0 ? "Oggi" : rGiorno == 1 ? "Ieri" : new java.text.SimpleDateFormat("EEEE d MMMM", Locale.ITALIAN).format(giorno().getTime()); }
    private void elenco() { if (dove == INTERA || su < 8) rCam = su; rGiorno = 0; mostraElenco(true); }
    private void mostraElenco(boolean daCapo) {
        pulisci(); dove = ELENCO;
        posa(scritta("Registrazioni", 64, AVORIO), 100, 64, -2, -2);
        posa(scritta(Riquadro.nome(rCam) + "   \u00b7   " + nomeGiorno(), 44, OTTONE), 100, 160, -2, -2);
        posa(scritta("Destra e sinistra: giorno. Tasti canale o numeri 1-8: telecamera. OK: guarda", 30, TENUE), 100, 990, -2, -2);
        if (daCapo) { rec = null; rSel = 0; cerca(); posa(scritta("Cerco\u2026", 40, TENUE), 100, 280, -2, -2); } else lista();
    }
    private void lista() {
        if (rec.isEmpty()) { posa(scritta("Nessuna registrazione in questo giorno", 40, TENUE), 100, 280, -2, -2); return; }
        int p = Math.max(0, Math.min(rSel - 4, rec.size() - 9));
        for (int i = p; i < Math.min(rec.size(), p + 9); i++) {
            final int k = i; Dvr.Rec r = rec.get(i); TextView t = scritta(r.inizio.substring(11, 16) + " \u2013 " + r.fine.substring(11, 16) + "     " + Math.max(1, r.byteTot >> 20) + " MB", 38, AVORIO);
            t.setGravity(Gravity.CENTER_VERTICAL); t.setPadding(px(32), 0, px(32), 0); accendi(t, i == rSel); posa(t, 100, 250 + (i - p) * 80, 900, 70);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { rSel = k; guarda(); } });
        }
    }
    private void cerca() {
        final int num = rNum, cam = rCam; final Dvr d = new Dvr(); ricerca = d; Calendar c = giorno();
        final String g = String.format(Locale.US, "%04d-%02d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
        new Thread() { public void run() {
            List<Dvr.Rec> l = null; String e = null;
            try { Conf.Strada s = conf.strada(); if (s == null) throw new java.io.IOException("Manca l'indirizzo del DVR: apri Impostazioni"); d.entra(s.host, s.dvr, s.utente, s.password); l = d.cerca(cam, g + " 00:00:00", g + " 23:59:59"); } catch (java.io.IOException x) { e = x.getMessage(); conf.dimentica(); }
            d.ferma(); final List<Dvr.Rec> L = l; final String E = e;
            runOnUiThread(new Runnable() { public void run() {
                if (num != rNum || dove != ELENCO) return;
                if (E == null) { rec = L; rSel = Math.max(0, L.size() - 1); mostraElenco(false); } else { base.removeViewAt(base.getChildCount() - 1); posa(scritta(E, 40, OTTONE), 100, 280, 1700, -2); }
            } });
        } }.start();
    }
    private void guarda() {
        final Dvr.Rec r = rec.get(rSel); pulisci(); dove = FILM; inCorso = r;
        SurfaceView v = new SurfaceView(this); base.addView(v, new FrameLayout.LayoutParams(-1, -1));
        fOra = scritta(Riquadro.nome(rCam) + "   " + r.inizio.substring(11), 38, Color.WHITE); fOra.setBackgroundColor(0x99000000); fOra.setPadding(px(24), px(8), px(24), px(8)); posa(fOra, 64, 940, -2, -2);
        fMsg = scritta("Scarico\u2026", 44, Color.WHITE); fMsg.setBackgroundColor(0x99000000); fMsg.setPadding(px(24), px(8), px(24), px(8)); posa(fMsg, 64, 64, -2, -2);
        final int num = rNum;
        v.getHolder().addCallback(new SurfaceHolder.Callback() {
            public void surfaceCreated(SurfaceHolder h) {
                if (num != rNum || film != null) return;
                try { film = new Film(conf, rCam, r, getCacheDir(), h.getSurface(), new Film.Stato() {
                    public void di(final String t, boolean e) { runOnUiThread(new Runnable() { public void run() { if (num == rNum) msg(t); } }); }
                    public void ora(final long s, final long f) { runOnUiThread(new Runnable() { public void run() { if (num == rNum) fOra.setText(Riquadro.nome(rCam) + "   " + Dvr.ora(s).substring(11) + "   scaricato fino alle " + Dvr.ora(f).substring(11, 16)); } }); }
                    public void finito() { di("Fine. Indietro: torna all'elenco", false); }
                }); } catch (java.io.IOException e) { msg("Lo spazio sul box \u00e8 finito"); }
            }
            public void surfaceChanged(SurfaceHolder h, int f, int w, int a) { }
            public void surfaceDestroyed(SurfaceHolder h) { if (num == rNum && film != null) { film.chiudi(); film = null; } }
        });
    }
    private void msg(String t) { fMsg.setText(t); fMsg.setVisibility(t.isEmpty() ? View.GONE : View.VISIBLE); }

    // ---- impostazioni ----
    private static final String[][] VOCI = {{"cerca", "Cerca il DVR da solo", ""}, {"casa", "Indirizzo del DVR in casa", "da impostare"}, {"utente", "Utente", ""}, {"password", "Password", "vuota"}, {"video", "Porta video", ""}, {"dvr", "Porta registrazioni", ""}, {"fuori", "Indirizzo da fuori casa", "non serve se il box \u00e8 in casa"}};
    private void opzioni() {
        pulisci(); dove = OPZIONI; posa(scritta("Impostazioni", 64, AVORIO), 100, 64, -2, -2);
        for (int i = 0; i < VOCI.length; i++) {
            final int k = i; String v = i == 0 ? "" : conf.testo(VOCI[i][0]); if (VOCI[i][0].equals("password") && !v.isEmpty()) v = "\u2022\u2022\u2022\u2022\u2022\u2022";
            TextView t = scritta(VOCI[i][1] + (i == 0 ? "" : ":   " + (v.isEmpty() ? VOCI[i][2] : v)), 38, AVORIO); t.setGravity(Gravity.CENTER_VERTICAL); t.setPadding(px(32), 0, px(32), 0); tasti.add(t); posa(t, 100, 200 + i * 104, 1300, 90);
            t.setOnClickListener(new View.OnClickListener() { public void onClick(View w) { oSel = k; okOpzioni(); } });
        }
        posa(scritta("OK: cambia. Indietro: telecamere", 30, TENUE), 100, 980, -2, -2); segnaOpzioni();
    }
    private void segnaOpzioni() { for (int i = 0; i < tasti.size(); i++) accendi(tasti.get(i), i == oSel); }
    private void okOpzioni() {
        if (oSel == 0) { trova(); return; }
        final String k = VOCI[oSel][0]; final EditText e = new EditText(this); e.setText(conf.testo(k)); e.setSingleLine(true); e.setSelection(e.getText().length());
        e.setInputType(k.equals("video") || k.equals("dvr") ? InputType.TYPE_CLASS_NUMBER : k.equals("password") ? InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        AlertDialog d = new AlertDialog.Builder(this).setTitle(VOCI[oSel][1]).setView(e).setNegativeButton("Annulla", null).setPositiveButton("Salva", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int n) { conf.metti(k, e.getText().toString()); conf.dimentica(); opzioni(); } }).create();
        if (k.equals("fuori")) d.setMessage("nome:porta video:porta registrazioni");
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE); d.show();
    }
    private boolean cerco;
    private void trova() {
        if (cerco) return; cerco = true; avviso("Cerco il DVR nella rete di casa\u2026"); int p; try { p = Integer.parseInt(conf.testo("dvr")); } catch (NumberFormatException e) { p = 34567; } final int porta = p;
        new Thread() { public void run() { final String h = Conf.cerca(porta); runOnUiThread(new Runnable() { public void run() {
            cerco = false; if (h == null) { avviso("DVR non trovato. Controlla che sia acceso e sulla stessa rete del box, oppure scrivi l'indirizzo"); return; }
            conf.metti("casa", h); conf.dimentica(); avviso("DVR trovato: " + h + ". Se ha una password, scrivila qui"); if (davanti && dove == OPZIONI) { oSel = 3; opzioni(); }
        } }); } }.start();
    }

    // ---- telecomando ----
    @Override public boolean onKeyDown(int k, KeyEvent e) {
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER || k == KeyEvent.KEYCODE_BUTTON_A;
        boolean freccia = k >= KeyEvent.KEYCODE_DPAD_UP && k <= KeyEvent.KEYCODE_DPAD_RIGHT; int num = k >= KeyEvent.KEYCODE_1 && k <= KeyEvent.KEYCODE_8 ? k - KeyEvent.KEYCODE_1 : -1;
        int lato = k == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0, alto = k == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : k == KeyEvent.KEYCODE_DPAD_UP ? -1 : 0, can = k == KeyEvent.KEYCODE_CHANNEL_UP || k == KeyEvent.KEYCODE_PAGE_UP ? 1 : k == KeyEvent.KEYCODE_CHANNEL_DOWN || k == KeyEvent.KEYCODE_PAGE_DOWN ? 7 : 0;
        if (ok && e.getRepeatCount() > 0) return true;
        if (k == KeyEvent.KEYCODE_BACK) { if (dove == GRIGLIA) return super.onKeyDown(k, e); if (e.getRepeatCount() == 0) { if (dove == FILM) mostraElenco(false); else { if (dove == ELENCO) su = rCam; else if (dove == OPZIONI) su = 9; griglia(); } } return true; }
        if (k == KeyEvent.KEYCODE_MENU && (dove == GRIGLIA || dove == INTERA)) { opzioni(); return true; }
        if (dove == GRIGLIA) { if (num >= 0) intera(num); else if (ok) okGriglia(); else if (freccia) tastiGriglia(k); else return super.onKeyDown(k, e); return true; }
        if (dove == INTERA) {
            if (ok) elenco(); else if (num >= 0) intera(num); else if (lato != 0 || can != 0) { if (e.getRepeatCount() == 0) intera((su + (can != 0 ? can : lato + 8)) % 8); } else if (!freccia) return super.onKeyDown(k, e);
            return true;
        }
        if (dove == ELENCO) {
            if (ok) { if (rec != null && !rec.isEmpty()) guarda(); } else if (alto != 0) { if (rec != null && rSel + alto >= 0 && rSel + alto < rec.size()) { rSel += alto; mostraElenco(false); } }
            else if (lato != 0) { if (e.getRepeatCount() == 0 && rGiorno - lato >= 0) { rGiorno -= lato; mostraElenco(true); } } else if (num >= 0 || can != 0) { rCam = num >= 0 ? num : (rCam + can) % 8; mostraElenco(true); } else return super.onKeyDown(k, e);
            return true;
        }
        if (dove == FILM) {
            if (film == null) return freccia || ok || super.onKeyDown(k, e);
            if (ok || k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) msg(film.pausa() ? "Pausa" : ""); else if (lato != 0) film.salta(lato * 30); else if (alto != 0) film.salta(-alto * 300); else return super.onKeyDown(k, e);
            return true;
        }
        if (ok) okOpzioni(); else if (alto != 0) { oSel = Math.max(0, Math.min(VOCI.length - 1, oSel + alto)); segnaOpzioni(); } else if (!freccia) return super.onKeyDown(k, e);
        return true;
    }
}
