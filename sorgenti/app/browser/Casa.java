package it.tvitalia.siti;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** La pagina iniziale del browser completo: riquadri grandi da muovere con le frecce, prima i siti del foglio Google. E' una vista di Android, non una pagina web: c'e' subito, anche mentre il motore si accende. */
final class Casa extends FrameLayout {
    private static final int FONDO = 0xff0a2a25, RIQ = 0xff143c35, SCELTO = 0xfff3f1e7, CHIARO = 0xfff3f1e7, GRIGIO = 0xffa9c3ba, ORO = 0xffdcbf82, SCURO = 0xff0a2a25;
    private final Activity a; private final ScrollView rotolo; private final LinearLayout colonna; private final TextView tv, piede; private FrameLayout telefono;
    private final List<List<Riquadro>> righe = new ArrayList<List<Riquadro>>(); private int r, c; private boolean mosso, premuto, tolto;

    /** Un riquadro: che cosa dice, che cosa fa, e che cosa si puo' togliere tenendo premuto OK. */
    private final class Riquadro extends LinearLayout {
        final Runnable fa, via; final TextView nome, sotto; final String chiave;
        Riquadro(String n, String s, String segno, int tinta, Runnable f, Runnable v) {
            super(a); fa = f; via = v; chiave = n + "\n" + s; setGravity(Gravity.CENTER_VERTICAL); setPadding(dp(14), 0, dp(12), 0);
            TextView t = new TextView(a); t.setText(segno); t.setGravity(Gravity.CENTER); t.setTextColor(SCURO); t.setTextSize(18); t.setTypeface(Typeface.DEFAULT_BOLD); t.setIncludeFontPadding(false); GradientDrawable g = new GradientDrawable(); g.setColor(tinta); g.setCornerRadius(dp(10)); t.setBackground(g); addView(t, new LayoutParams(dp(40), dp(40)));
            LinearLayout q = new LinearLayout(a); q.setOrientation(VERTICAL); nome = riga(q, n, 17, CHIARO, true); sotto = riga(q, s, 13, GRIGIO, false); if (s.isEmpty()) sotto.setVisibility(GONE); LayoutParams p = new LayoutParams(0, -2, 1); p.leftMargin = dp(12); addView(q, p);
            setContentDescription(s.isEmpty() ? n : n + ", " + s); setOnClickListener(new OnClickListener() { public void onClick(View x) { fa.run(); } }); segna(false);
        }
        void segna(boolean si) { GradientDrawable g = new GradientDrawable(); g.setColor(si ? SCELTO : RIQ); g.setCornerRadius(dp(14)); if (si) g.setStroke(dp(3), ORO); setBackground(g); nome.setTextColor(si ? SCURO : CHIARO); sotto.setTextColor(si ? 0xff3d5f57 : GRIGIO); setScaleX(si ? 1.04f : 1); setScaleY(si ? 1.04f : 1); setTranslationZ(si ? dp(6) : 0); }
    }
    Casa(Activity x) {
        super(x); a = x; setBackgroundColor(FONDO); setClickable(true);
        rotolo = new ScrollView(a); rotolo.setVerticalScrollBarEnabled(false); rotolo.setClipToPadding(false); rotolo.setFocusable(false); addView(rotolo, new LayoutParams(-1, -1));
        colonna = new LinearLayout(a); colonna.setOrientation(LinearLayout.VERTICAL); colonna.setPadding(dp(44), dp(26), dp(44), dp(56)); colonna.setClipChildren(false); colonna.setClipToPadding(false); rotolo.setClipChildren(false); rotolo.addView(colonna, new ScrollView.LayoutParams(-1, -2));
        tv = new TextView(a); tv.setTextColor(GRIGIO); tv.setTextSize(15); tv.setSingleLine(true);
        piede = new TextView(a); piede.setTextColor(GRIGIO); piede.setTextSize(14); piede.setPadding(dp(44), dp(8), dp(44), dp(10)); piede.setBackgroundColor(0xf00a2a25); addView(piede, new LayoutParams(-1, -2, Gravity.BOTTOM));
    }
    private int dp(float v) { return Math.round(v * a.getResources().getDisplayMetrics().density); }
    private TextView riga(ViewGroup g, String t, int sp, int colore, boolean forte) { TextView v = new TextView(a); v.setText(t); v.setTextSize(sp); v.setTextColor(colore); if (forte) v.setTypeface(Typeface.DEFAULT_BOLD); v.setSingleLine(true); v.setEllipsize(TextUtils.TruncateAt.END); g.addView(v, new LinearLayout.LayoutParams(-1, -2)); return v; }
    private static final int[] TINTE = {0xffdcbf82, 0xff7fd6a4, 0xff8fc7e8, 0xffe8a98f, 0xffc9b3ea, 0xffe6d36b};
    private static String iniziale(String n) { for (int i = 0; i < n.length(); i++) if (Character.isLetterOrDigit(n.charAt(i))) return n.substring(i, i + 1).toUpperCase(java.util.Locale.ITALY); return "\u2022"; }
    private static String sito(String u) { u = u.replaceFirst("^https?://(www\\.)?", ""); return u.endsWith("/") ? u.substring(0, u.length() - 1) : u; }

    private List<Riquadro> ora; private LinearLayout fila;
    private void titolo(String t, String nota) { TextView v = new TextView(a); v.setText(t); v.setTextSize(17); v.setTextColor(ORO); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(20); p.bottomMargin = dp(nota.isEmpty() ? 8 : 2); colonna.addView(v, p); if (!nota.isEmpty()) { TextView n = new TextView(a); n.setText(nota); n.setTextSize(14); n.setTextColor(0xffffb09c); p = new LinearLayout.LayoutParams(-1, -2); p.bottomMargin = dp(8); colonna.addView(n, p); } ora = null; }
    private void metti(Riquadro q, int perRiga) {
        if (ora == null || ora.size() >= perRiga) { ora = new ArrayList<Riquadro>(); righe.add(ora); fila = new LinearLayout(a); fila.setClipChildren(false); fila.setWeightSum(perRiga); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(68)); p.bottomMargin = dp(12); colonna.addView(fila, p); }
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.leftMargin = p.rightMargin = dp(6); fila.addView(q, p); ora.add(q);
    }
    private void siti(String t, JSONArray l, int max, boolean foglio, final String lista, Set<String> visti) {
        boolean scritto = false; int n = 0;
        for (int i = 0; i < l.length() && n < max; i++) {
            JSONObject x = l.optJSONObject(i); if (x == null) continue; final String u = x.optString("u"); if (!u.startsWith("http") || !visti.add(sito(u))) continue;
            String nome = x.optString(foglio ? "n" : "t"); if (nome.isEmpty()) nome = Lista.host(u); String da = x.optString("da"), s = lista.equals("mandati") ? (da.isEmpty() ? sito(u) : "Da " + da) : sito(u);
            if (!scritto) { titolo(t, foglio && lista.isEmpty() ? Esterno.errore : ""); scritto = true; } n++;
            metti(new Riquadro(nome, s, iniziale(nome), TINTE[(Lista.host(u).hashCode() & 0x7fffffff) % TINTE.length], new Runnable() { public void run() { Esterno.apri(a, u); } }, lista.isEmpty() ? null : new Runnable() { public void run() { Esterno.togli(a, lista, u); } }), 4);
        }
    }
    /** Ridisegna tutto, lasciando la scelta dov'era se c'e' ancora. */
    void rifai() {
        String era = mosso && r < righe.size() && c < righe.get(r).size() ? righe.get(r).get(c).chiave : null; righe.clear(); colonna.removeAllViews(); ora = null;
        LinearLayout t = new LinearLayout(a); t.setGravity(Gravity.CENTER_VERTICAL); TextView b = new TextView(a); b.setText("Browser TV"); b.setTextSize(28); b.setTextColor(CHIARO); b.setTypeface(Typeface.DEFAULT_BOLD); t.addView(b, new LinearLayout.LayoutParams(0, -2, 1)); if (tv.getParent() != null) ((ViewGroup) tv.getParent()).removeView(tv); String n = Posta.nomeTv(a); tv.setText(n.isEmpty() ? "" : "TV: " + n); t.addView(tv); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.bottomMargin = dp(14); colonna.addView(t, p);
        boolean torna = Esterno.siTorna(a); int pagine = Esterno.pagine(a), q = 4 + (torna ? 1 : 0);
        if (torna) metti(new Riquadro("Torna", "Alla pagina", "\u2190", ORO, new Runnable() { public void run() { Esterno.torna(a); } }, null), q);
        metti(new Riquadro("Cerca", "Parole o sito", "\u2315", ORO, new Runnable() { public void run() { scrivi(); } }, null), q);
        metti(new Riquadro("Pagine", pagine == 0 ? "Nessuna aperta" : pagine == 1 ? "1 aperta" : pagine + " aperte", "\u25a4", ORO, new Runnable() { public void run() { Esterno.menu(a, "menuSchede"); } }, null), q);
        metti(new Riquadro("Telefono", "Abbinalo qui", "\u2706", ORO, new Runnable() { public void run() { telefono(); } }, null), q);
        metti(new Riquadro("Menu", "Adblock, altro", "\u22ee", ORO, new Runnable() { public void run() { Esterno.menu(a, "apriMenu"); } }, null), q);
        Set<String> visti = new HashSet<String>(); JSONArray foglio = Lista.siti(a); int prima = righe.size(); boolean semi = foglio.length() > 0;
        siti("Mandati dal telefono", Lista.leggi(a, "mandati"), 4, true, "mandati", new HashSet<String>());
        siti("I tuoi siti", foglio, 300, true, "", visti);
        if (!semi) { titolo("I tuoi siti", Esterno.errore); metti(new Riquadro(Lista.fonte(a).isEmpty() ? "Collega il foglio Google" : "Foglio collegato, ancora senza siti", Lista.fonte(a).isEmpty() ? "Premi OK, inquadra il QR e incolla il link del foglio" : "Lo rileggo da solo", "+", ORO, new Runnable() { public void run() { if (Lista.fonte(a).isEmpty()) telefono(); else Esterno.rileggi(a); } }, null), 2); }
        siti("Preferiti", Esterno.preferiti(a, semi), 60, false, "preferiti", visti); siti("Visti di recente", Esterno.recenti(a), 4, false, "cronologia", visti);
        r = Math.min(prima, righe.size() - 1); c = 0; if (era == null) mosso = false; else for (int i = 0; i < righe.size(); i++) for (int j = 0; j < righe.get(i).size(); j++) if (righe.get(i).get(j).chiave.equals(era)) { r = i; c = j; }
        segna();
    }
    private void segna() {
        for (int i = 0; i < righe.size(); i++) for (int j = 0; j < righe.get(i).size(); j++) righe.get(i).get(j).segna(i == r && j == c);
        final Riquadro q = righe.get(r).get(c); final View f = (View) q.getParent(); piede.setText(Esterno.attende(a) ? "Accendo l\u2019adblock, poi il sito si apre da solo" : q.via != null ? "OK: apri.  OK tenuto premuto: togli da qui" : "In ogni pagina tieni premuto Indietro per i tasti del browser");
        if (isLaidOut()) scorri(f); else post(new Runnable() { public void run() { scorri(f); } }); if (q.isAttachedToWindow() && mosso) q.announceForAccessibility(q.getContentDescription());
    }
    private void scorri(View f) { rotolo.smoothScrollTo(0, r == 0 ? 0 : Math.max(0, f.getTop() - rotolo.getHeight() / 2 + f.getHeight())); }
    /** I tasti del telecomando quando la pagina iniziale e' davanti. */
    boolean tasto(KeyEvent e) {
        int k = e.getKeyCode(); boolean giu = e.getAction() == KeyEvent.ACTION_DOWN; boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_NUMPAD_ENTER;
        if (telefono != null) { if ((ok || k == KeyEvent.KEYCODE_BACK) && !giu) chiudiTelefono(); return ok || k == KeyEvent.KEYCODE_BACK || k >= 19 && k <= 22; }
        if (ok) {
            Riquadro q = righe.get(r).get(c);
            if (giu) { if (e.getRepeatCount() == 0) { premuto = true; tolto = false; } else if (premuto && !tolto && q.via != null && e.getEventTime() - e.getDownTime() > 700) { tolto = true; q.via.run(); } }
            else if (premuto) { premuto = false; if (!tolto) q.fa.run(); }
            return true;
        }
        if (k < 19 || k > 22) return false; if (!giu) return true; int r0 = r, c0 = c;
        if (k == KeyEvent.KEYCODE_DPAD_UP) r--; else if (k == KeyEvent.KEYCODE_DPAD_DOWN) r++; else c += k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1;
        if (k == KeyEvent.KEYCODE_DPAD_RIGHT && c >= righe.get(r).size() && r + 1 < righe.size()) { r++; c = 0; } else if (k == KeyEvent.KEYCODE_DPAD_LEFT && c < 0 && r > 0) { r--; c = righe.get(r).size() - 1; }
        r = Math.max(0, Math.min(r, righe.size() - 1)); c = Math.max(0, Math.min(c, righe.get(r).size() - 1)); if (r != r0 || c != c0) { mosso = true; segna(); } return true;
    }
    /** Si torna qui da una pagina: si riparte dai siti. */
    void inizio() { mosso = false; premuto = false; rifai(); rotolo.scrollTo(0, 0); }

    private void scrivi() {
        final EditText e = new EditText(a); e.setSingleLine(true); e.setHint("Parole da cercare o indirizzo"); e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI); e.setImeOptions(EditorInfo.IME_ACTION_GO);
        final Runnable vai = new Runnable() { public void run() { String t = e.getText().toString().trim(); if (!t.isEmpty()) Esterno.apri(a, t); } };
        final AlertDialog d = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert).setTitle("Cosa vuoi aprire?").setView(e).setNegativeButton("Annulla", null).setPositiveButton("Apri", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int k) { vai.run(); } }).create();
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int k, KeyEvent z) { if (k != EditorInfo.IME_ACTION_GO && k != EditorInfo.IME_ACTION_DONE && k != EditorInfo.IME_NULL || z != null && z.getAction() != KeyEvent.ACTION_DOWN) return false; d.dismiss(); vai.run(); return true; } });
        if (d.getWindow() != null) d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE); d.show(); e.requestFocus();
    }
    // ---- il QR per abbinare il telefono a questa TV ----
    private void chiudiTelefono() { removeView(telefono); telefono = null; rifai(); }
    void telefonoArrivato() { if (telefono != null) chiudiTelefono(); }
    private void telefono() {
        if (telefono != null) return; telefono = new FrameLayout(a); telefono.setBackgroundColor(FONDO); telefono.setClickable(true); LinearLayout q = new LinearLayout(a); q.setGravity(Gravity.CENTER_VERTICAL); q.setPadding(dp(70), 0, dp(60), 0); telefono.addView(q, new LayoutParams(-1, -1));
        ImageView i = new ImageView(a); i.setImageBitmap(qr(Posta.indirizzo(a), dp(300))); q.addView(i, new LinearLayout.LayoutParams(dp(300), dp(300)));
        LinearLayout t = new LinearLayout(a); t.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.leftMargin = dp(44); q.addView(t, p); String n = Posta.nomeTv(a);
        riga(t, n.isEmpty() ? "Abbina il telefono a questa TV" : "Abbina il telefono a \u00ab" + n + "\u00bb", 24, CHIARO, true).setSingleLine(false);
        for (String s : new String[] {"1. Inquadra il codice con la fotocamera del telefono.", "2. Dai un nome a questa TV, per esempio Salotto.", "3. Quello che mandi da l\u00ec arriva solo a questa TV, mai alle altre.", Lista.fonte(a).isEmpty() ? "Nelle Impostazioni della pagina incolli anche il link del foglio Google." : "Il foglio Google \u00e8 gi\u00e0 collegato."}) { TextView v = riga(t, s, 17, 0xffc3d5ce, false); v.setSingleLine(false); v.setPadding(0, dp(10), 0, 0); }
        TextView v = riga(t, "Indietro per chiudere", 15, ORO, false); v.setPadding(0, dp(22), 0, 0); addView(telefono, new LayoutParams(-1, -1)); telefono.setTranslationZ(dp(12)); telefono.setOnClickListener(new OnClickListener() { public void onClick(View x) { chiudiTelefono(); } });
    }
    static Bitmap qr(String t, int lato) {
        io.nayuki.qrcodegen.QrCode q = io.nayuki.qrcodegen.QrCode.encodeText(t, io.nayuki.qrcodegen.QrCode.Ecc.MEDIUM); int m = 4, l = q.size + m * 2, s = Math.max(1, lato / l), w = l * s; int[] x = new int[w * w];
        for (int y = 0; y < w; y++) for (int z = 0; z < w; z++) x[y * w + z] = q.getModule(z / s - m, y / s - m) ? Color.BLACK : Color.WHITE; return Bitmap.createBitmap(x, w, w, Bitmap.Config.ARGB_8888);
    }
}
