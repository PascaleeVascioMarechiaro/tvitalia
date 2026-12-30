package it.tvitalia.telecamere;

import android.view.Surface;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Arrays;

/** Una registrazione: si scarica in un file temporaneo e intanto si guarda, avanti e indietro. */
final class Film {
    interface Stato { void di(String t, boolean errore); void ora(long secondiDvr, long scaricatoFino); void finito(); }
    private final Conf conf; private final int canale; private final Dvr.Rec rec; private final Stato st; private final File f; private final RandomAccessFile file;
    // indice delle immagini: posto, lunghezza (negativa se chiave), ora in millisecondi
    private long[] dove = new long[4096], quando = new long[4096]; private int[] lungo = new int[4096]; private int tot; private boolean tutto;
    private int ultimaChiave = -1, fps = 12; private long oraChiave; private String errore;
    private volatile boolean via, pausa; private volatile long salta = -1; private volatile Dvr dvr;
    private volatile long adesso; private final Thread rete, vista;

    Film(Conf c, int ch, Dvr.Rec r, File cartella, final Surface s, Stato t) throws IOException {
        conf = c; canale = ch; rec = r; st = t; f = File.createTempFile("film", null, cartella); file = new RandomAccessFile(f, "rw"); adesso = Dvr.ora(r.inizio) * 1000;
        rete = new Thread("scarica") { public void run() { scarica(); } }; vista = new Thread("mostra") { public void run() { mostra(s); } };
        rete.start(); vista.start();
    }
    private void scarica() {
        String e = null;
        try {
            Conf.Strada s = conf.strada(); if (s == null) throw new IOException("Manca l'indirizzo del DVR");
            Dvr d = new Dvr(); dvr = d; if (via) return;
            d.entra(s.host, s.dvr, s.utente, s.password);
            d.scarica(rec, new Dvr.Immagine() { public void arriva(boolean k, long o, int q, byte[] b, int da, int n) throws IOException { aggiungi(k, o, q, b, da, n); } });
        } catch (IOException x) { e = x.getMessage(); }
        finally { Dvr d = dvr; if (d != null) d.ferma(); synchronized (this) { tutto = true; errore = e; notifyAll(); } }
    }
    private void aggiungi(boolean k, long o, int q, byte[] b, int da, int n) throws IOException {
        if (via) throw new IOException("Annullato");
        if (f.getParentFile().getUsableSpace() < 60L << 20) throw new IOException("Lo spazio sul box \u00e8 finito");
        synchronized (this) {
            long p = file.length(); file.seek(p); file.write(b, da, n);
            if (tot == lungo.length) { int l = tot * 2; dove = Arrays.copyOf(dove, l); quando = Arrays.copyOf(quando, l); lungo = Arrays.copyOf(lungo, l); }
            // il DVR scrive l'ora solo nelle chiavi e al secondo: le altre si mettono in mezzo
            if (k) { if (q > 0) fps = q; long min = tot == 0 ? Dvr.ora(rec.inizio) * 1000 : quando[tot - 1] + 1000 / fps, v = o * 1000; oraChiave = o < 0 || tot > 0 && (v < min || v > min + 86400000L) ? min : v; ultimaChiave = tot; }
            dove[tot] = p; lungo[tot] = k ? -n : n; quando[tot] = oraChiave + (tot - ultimaChiave) * 1000L / fps; tot++; notifyAll();
        }
    }
    private void mostra(Surface s) {
        Decoder dec = new Decoder(s, new Decoder.Misura() { public void arriva(int w, int h) { st.di("", false); } });
        int i = 0; long base = 0, da = 0, detto = 0; boolean riparti = true; byte[] b = new byte[1 << 18];
        try {
            while (!via) {
                int n; long t; boolean k;
                synchronized (this) {
                    if (salta >= 0 && tot > 0) {
                        if (salta > quando[tot - 1] && !tutto) { st.di("Aspetto che arrivi quel punto\u2026", false); wait(500); continue; }
                        int j = tot - 1; while (j > 0 && (quando[j] > salta || lungo[j] > 0)) j--;
                        i = j; salta = -1; riparti = true; dec.svuota(); st.di("", false);
                    }
                    if (i >= tot) {
                        if (!tutto) { wait(500); riparti = true; continue; }
                        if (errore != null && tot == 0) { st.di(errore, true); return; }
                        if (i > 0) { st.finito(); wait(); } else return;
                        continue;
                    }
                    if (pausa && !riparti) { wait(300); base = 0; continue; }
                    n = Math.abs(lungo[i]); k = lungo[i] < 0; t = quando[i]; if (b.length < n) b = new byte[n]; file.seek(dove[i]); file.readFully(b, 0, n);
                }
                long o = System.nanoTime() / 1000000;
                if (riparti || base == 0 || Math.abs(t - da - (o - base)) > 3000) { base = o; da = t; riparti = false; }
                long manca = t - da - (o - base); if (manca > 0) Thread.sleep(manca);
                dec.metti(k, b, 0, n); adesso = t; i++;
                if (t / 1000 != detto) { detto = t / 1000; long fin; synchronized (this) { fin = quando[tot - 1] / 1000; } st.ora(detto, fin); }
            }
        } catch (InterruptedException e) { /* si chiude */ } catch (IOException e) { st.di(e.getMessage(), true); } finally { dec.chiudi(); }
    }
    boolean pausa() { pausa = !pausa; return pausa; }
    void salta(int secondi) { synchronized (this) { salta = Math.max(Dvr.ora(rec.inizio) * 1000, Math.min((salta >= 0 ? salta : adesso) + secondi * 1000L, Dvr.ora(rec.fine) * 1000)); notifyAll(); } }
    void chiudi() {
        via = true; Dvr d = dvr; if (d != null) d.ferma(); vista.interrupt(); rete.interrupt();
        try { vista.join(2500); rete.join(1500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        try { file.close(); } catch (IOException e) { /* gia' chiuso */ } f.delete();
    }
}
