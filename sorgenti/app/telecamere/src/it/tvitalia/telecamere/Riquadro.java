package it.tvitalia.telecamere;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.FrameLayout;
import android.widget.TextView;

/** Una telecamera in diretta: si collega da sola e riprova finche' resta sullo schermo. */
final class Riquadro extends FrameLayout implements SurfaceHolder.Callback {
    private final Conf conf; final int canale; private final boolean leggera; private final int ritardo;
    private final SurfaceView video; private final TextView stato; final TextView nome;
    private Giro giro;

    Riquadro(Context c, Conf k, int ch, boolean piccola, int attesa, int testo) {
        super(c); conf = k; canale = ch; leggera = piccola; ritardo = attesa;
        video = new SurfaceView(c); video.getHolder().addCallback(this); addView(video, new LayoutParams(-1, -1, Gravity.CENTER));
        stato = new TextView(c); stato.setTextColor(0xffa9c3ba); stato.setTextSize(0, testo); stato.setGravity(Gravity.CENTER); stato.setPadding(testo, 0, testo, 0); stato.setBackgroundColor(0xff0f1f1c); stato.setText("Collego\u2026");
        addView(stato, new LayoutParams(-1, -1));
        nome = new TextView(c); nome.setText(nome(ch)); nome.setTextColor(Color.WHITE); nome.setTextSize(0, testo); nome.setPadding(testo / 2, testo / 6, testo / 2, testo / 6); nome.setBackgroundColor(0x99000000);
        addView(nome, new LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT));
        setBackgroundColor(Color.BLACK);
    }
    static String nome(int ch) { return "Telecamera " + (ch + 1); }
    void bordo(boolean si, int s) {
        if (!si) { setForeground(null); return; }
        GradientDrawable g = new GradientDrawable(); g.setColor(0); g.setStroke(s, 0xffd8b36a); setForeground(g);
    }
    @Override public void surfaceCreated(SurfaceHolder h) { ferma(); giro = new Giro(h); giro.start(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int a) { }
    @Override public void surfaceDestroyed(SurfaceHolder h) { ferma(); }
    /** Primo passo: chiede a tutti di smettere, cosi' chiuderne otto dura quanto chiuderne uno. */
    void avvisa() { Giro g = giro; if (g != null) g.chiudi(); }
    /** Aspetta che il decoder abbia lasciato lo schermo: dopo, Android lo toglie. */
    void ferma() { Giro g = giro; giro = null; if (g != null) { g.chiudi(); try { g.join(2500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } } }

    private final class Giro extends Thread implements Dvr.Immagine, Decoder.Misura {
        private final Decoder dec; private volatile boolean via; private volatile Dvr dvr; private boolean visto;
        Giro(SurfaceHolder h) { super("cam" + canale); dec = new Decoder(h.getSurface(), this); }
        void chiudi() { via = true; interrupt(); Dvr d = dvr; if (d != null) d.ferma(); }
        @Override public void run() {
            boolean daDvr = false; int male = 0;
            try {
                if (ritardo > 0) Thread.sleep(ritardo);
                while (!via) {
                    String err = "Il DVR non risponde"; visto = false;
                    try {
                        Conf.Strada s = conf.strada(); if (s == null) { di("Manca l'indirizzo del DVR: apri Impostazioni"); Thread.sleep(3000); continue; }
                        Dvr d = new Dvr(); dvr = d; if (via) break;
                        if (daDvr) { d.entra(s.host, s.dvr, s.utente, s.password); d.diretta(canale, leggera, this); }
                        else d.rtsp(s.host, s.video, s.utente, s.password, canale + 1, leggera, this);
                    } catch (java.io.IOException e) { err = e.getMessage(); }
                    Dvr d = dvr; if (d != null) d.ferma(); dec.chiudi();
                    if (via) break;
                    di(err);
                    // se una porta non passa, la volta dopo si prova l'altra
                    if (visto) male = 0; else { daDvr = !daDvr; if (++male % 4 == 0) conf.dimentica(); }
                    Thread.sleep(Math.min(20000, 1500 + male * 1500));
                }
            } catch (InterruptedException e) { /* si chiude */ } finally { dec.chiudi(); }
        }
        @Override public void arriva(boolean chiave, long ora, int fps, byte[] b, int da, int n) throws java.io.IOException { if (via) throw new java.io.IOException("Annullato"); dec.metti(chiave, b, da, n); }
        @Override public void arriva(final int w, final int h) { visto = true; post(new Runnable() { public void run() { if (!via) { stato.setVisibility(GONE); } } }); }
        private void di(final String t) { post(new Runnable() { public void run() { if (!via) { stato.setText(t); stato.setVisibility(VISIBLE); } } }); }
    }
}
