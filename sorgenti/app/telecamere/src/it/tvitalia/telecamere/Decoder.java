package it.tvitalia.telecamere;

import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.view.Surface;
import java.nio.ByteBuffer;
import java.util.Arrays;

/** H.264 sullo schermo. Prima il decoder del box; se non ne concede altri, quello software. Si usa da un filo solo. */
final class Decoder {
    interface Misura { void arriva(int w, int h); }
    private final Surface dove; private final Misura avviso;
    private MediaCodec c; private byte[] sps; private boolean soft; private int errori; private long pts;
    private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    Decoder(Surface s, Misura m) { dove = s; avviso = m; }

    private void apri(byte[][] p) throws Exception {
        chiudi(); int[] m = Dvr.misura(p[0]);
        for (int giro = 0; ; giro++) {
            MediaFormat f = MediaFormat.createVideoFormat("video/avc", m[0], m[1]);
            f.setByteBuffer("csd-0", ByteBuffer.wrap(p[0])); f.setByteBuffer("csd-1", ByteBuffer.wrap(p[1]));
            f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, Math.max(1 << 19, m[0] * m[1]));
            MediaCodec x = null;
            try {
                x = soft ? MediaCodec.createByCodecName(software()) : MediaCodec.createDecoderByType("video/avc");
                x.configure(f, dove, null, 0); x.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT); x.start(); c = x; break;
            } catch (Exception e) {
                if (x != null) try { x.release(); } catch (Exception e2) { /* gia' andato */ }
                if (soft || giro > 0) throw e; soft = true;
            }
        }
        sps = p[0]; avviso.arriva(m[0], m[1]);
    }
    private static String software() {
        for (MediaCodecInfo i : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
            String n = i.getName().toLowerCase(java.util.Locale.US);
            if (!i.isEncoder() && (n.startsWith("omx.google.") || n.startsWith("c2.android.")) && Arrays.asList(i.getSupportedTypes()).contains("video/avc")) return i.getName();
        }
        return "OMX.google.h264.decoder";
    }
    /** Mostra l'immagine appena decodificata. Dopo un errore aspetta la prossima chiave. */
    void metti(boolean chiave, byte[] d, int da, int n) throws java.io.IOException {
        try {
            if (chiave) { byte[][] p = Dvr.parametri(d, da, n); if (p != null && (c == null || !Arrays.equals(p[0], sps))) apri(p); }
            if (c == null) return;
            int i; long fine = System.nanoTime() + 2000000000L;
            while ((i = c.dequeueInputBuffer(10000)) < 0) { esci(); if (System.nanoTime() > fine) throw new IllegalStateException("fermo"); }
            ByteBuffer b = c.getInputBuffer(i); b.clear(); boolean sta = n <= b.capacity(); if (sta) b.put(d, da, n);
            c.queueInputBuffer(i, 0, sta ? n : 0, pts += 40000, 0); esci(); if (chiave) errori = 0;
        } catch (Exception e) {
            chiudi(); if (++errori > 4) throw new java.io.IOException("Questo box non riesce a mostrare altri video insieme");
            if (errori > 1) soft = true;
        }
    }
    private void esci() { int o; while ((o = c.dequeueOutputBuffer(info, 0)) != MediaCodec.INFO_TRY_AGAIN_LATER) if (o >= 0) c.releaseOutputBuffer(o, true); }
    void svuota() { if (c != null) try { c.flush(); } catch (Exception e) { chiudi(); } }
    void chiudi() { MediaCodec x = c; c = null; sps = null; if (x != null) { try { x.stop(); } catch (Exception e) { /* gia' fermo */ } try { x.release(); } catch (Exception e) { /* gia' andato */ } } }
}
