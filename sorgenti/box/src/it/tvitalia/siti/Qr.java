package it.tvitalia.siti;

import io.nayuki.qrcodegen.QrCode;

/** Il QR come disegno SVG, con il margine bianco che serve alle fotocamere. */
public final class Qr {
    private Qr() { }
    public static String svg(String t) {
        QrCode q = QrCode.encodeText(t, QrCode.Ecc.MEDIUM); int m = 4, l = q.size + m * 2; StringBuilder d = new StringBuilder();
        for (int y = 0; y < q.size; y++) for (int x = 0; x < q.size; ) { if (!q.getModule(x, y)) { x++; continue; } int n = 1; while (x + n < q.size && q.getModule(x + n, y)) n++; d.append('M').append(x + m).append(' ').append(y + m).append('h').append(n).append("v1h-").append(n).append('z'); x += n; }
        return "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 " + l + " " + l + "' shape-rendering='crispEdges'><rect width='" + l + "' height='" + l + "' fill='#fff'/><path d='" + d + "'/></svg>";
    }
}
