package it.tvitalia.siti;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;

/** Da' al browser completo il foglio Google, il nome della TV e il codice del telefono, cosi' si collegano una volta sola. Risponde solo ad app firmate con la stessa chiave di TV Italia. */
public final class Dati extends ContentProvider {
    @Override public boolean onCreate() { return true; }
    static boolean nostra(Context c) { int u = Binder.getCallingUid(); return u == Process.myUid() || c.getPackageManager().checkSignatures(u, Process.myUid()) == PackageManager.SIGNATURE_MATCH; }
    @Override public Bundle call(String che, String cosa, Bundle x) {
        Context c = getContext(); if (c == null || !nostra(c)) throw new SecurityException();
        if (cosa == null) cosa = "";
        if (che.equals("nome")) Lista.mem(c).edit().putString("nomeTv", Lista.pulito(cosa)).apply();
        else if (che.equals("lista")) { if (cosa.isEmpty() || (cosa = Lista.indirizzo(cosa)) != null) Lista.collega(c, cosa); }
        else if (!che.equals("leggi")) return null;
        Bundle b = new Bundle(); b.putString("lista", Lista.fonte(c)); b.putString("nome", Posta.nomeTv(c)); b.putString("chiave", Posta.chiave(c)); return b;
    }
    @Override public Cursor query(Uri u, String[] a, String b, String[] c, String d) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String a, String[] b) { return 0; }
    @Override public int update(Uri u, ContentValues v, String a, String[] b) { return 0; }
}
