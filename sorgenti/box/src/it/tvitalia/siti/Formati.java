package it.tvitalia.siti;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.os.Build;

/** I formati video che il box sa leggere solo col processore, senza il pezzo dedicato: in alta qualita' vanno a scatti. */
final class Formati {
    private Formati() { }
    private static boolean programma(MediaCodecInfo i) { if (Build.VERSION.SDK_INT >= 29) return !i.isHardwareAccelerated(); String n = i.getName().toLowerCase(java.util.Locale.ROOT); return n.startsWith("omx.google.") || n.startsWith("c2.android.") || n.contains("ffmpeg") || n.contains(".sw."); }
    /** true se il box ha un lettore dedicato almeno fino a 1080p. */
    static boolean dedicato(String tipo) {
        try { for (MediaCodecInfo i : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) { if (i.isEncoder() || programma(i)) continue; for (String t : i.getSupportedTypes()) if (t.equalsIgnoreCase(tipo)) { MediaCodecInfo.VideoCapabilities v = i.getCapabilitiesForType(t).getVideoCapabilities(); if (v != null && v.isSizeSupported(1920, 1080)) return true; } } } catch (RuntimeException e) { return true; } return false;
    }
    static String no() {
        if (!dedicato("video/avc")) return ""; // senza nemmeno H.264 dedicato non c'e' di meglio da chiedere
        return ((dedicato("video/av01") ? "" : "av01 av1 ") + (dedicato("video/x-vnd.on2.vp9") ? "" : "vp0?9 ")).trim();
    }
}
