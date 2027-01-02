#!/bin/bash
# browser-siti.sh <apk di prima> <uscita> <numero versione>: aggiunge al browser completo i siti del foglio Google. Il programma del browser e' quello di prima, si toccano pochi punti, e uBlock entra come estensione interna ritoccata da browser/ubo.py.
# servono ANDROID, CHIAVE, CHIAVE_PASS e SMALI (percorso dei jar di smali e baksmali)
set -e; : "${ANDROID:?}" "${CHIAVE:?}" "${SMALI:?}"; Q=$(dirname "$(realpath "$0")"); U=$(realpath -m "$2"); P=$(realpath "$1"); T=$(mktemp -d); J="java -Xmx3g -cp $SMALI"
unzip -q -j $P classes.dex classes2.dex AndroidManifest.xml -d $T/v; D=; for d in classes classes2; do grep -qa 'Pagina iniziale' $T/v/$d.dex && D=$d; done; : "${D:?}"
$J org.jf.baksmali.Main d -a 34 $T/v/$D.dex -o $T/s
python3 - $T $3 <<'P'
import sys,struct
t=sys.argv[1]; p=t+'/s/it/provaadblock/app/Main.smali'; s=open(p).read()
def m(nome):
    i=s.index('.method '+nome); return i,s.index('.end method',i)
def metti(nome,dopo,cosa):
    global s; i,j=m(nome); c=s[i:j]; assert c.count(dopo)==1,(nome,c.count(dopo)); s=s[:i]+c.replace(dopo,dopo+cosa)+s[j:]
E='Lit/tvitalia/siti/Esterno;->'
metti('protected onCreate(','invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V\n','\n    invoke-virtual {p0}, Lit/provaadblock/app/Main;->getIntent()Landroid/content/Intent;\n\n    move-result-object p1\n\n    invoke-static {p0, p1}, '+E+'intento(Landroid/app/Activity;Landroid/content/Intent;)V\n')
metti('protected onNewIntent(','invoke-super {p0, p1}, Landroid/app/Activity;->onNewIntent(Landroid/content/Intent;)V\n','\n    invoke-static {p0, p1}, '+E+'intento(Landroid/app/Activity;Landroid/content/Intent;)V\n')
# la pagina iniziale nuova (Casa) sta sopra il motore: compare e sparisce con la barra. All'avvio si parte sempre da li', e le pagine di prima restano fra quelle aperte
i,j=m('faiSchermo()V'); c=s[i:j]; assert c.count('return-void')==1; s=s[:i]+c.replace('return-void','invoke-static/range {p0 .. p0}, '+E+'schermo(Landroid/app/Activity;)V\n\n    return-void')+s[j:]
q='    .registers 6\n'; i,j=m('barraAggiorna()V'); c=s[i:j]; assert c.count(q)==1; s=s[:i]+c.replace(q,q+'\n    invoke-static {p0}, '+E+'barra(Landroid/app/Activity;)V\n')+s[j:]
i,j=m('primo()V'); c=s[i:j]; q='    if-eqz v1, :cond_57\n'; assert c.count(q)==1; c=c.replace(q,''); q='->nuovaScheda(Z)V\n'; assert c.count(q)==1; s=s[:i]+c.replace(q,q+'\n    invoke-static {p0}, '+E+'pronto(Landroid/app/Activity;)V\n')+s[j:]
i,j=m('dietro()V'); c=s[i:j]; assert c.count('->apriMenu()V')==1; s=s[:i]+c.replace('->apriMenu()V','->casa()V')+s[j:]
i,j=m('sonda(Lorg/json/JSONObject;)V'); c=s[i:j]; q='    .registers 19\n'; assert c.count(q)==1; s=s[:i]+c.replace(q,q+'\n    invoke-static/range {p0 .. p1}, '+E+'sonda(Landroid/app/Activity;Lorg/json/JSONObject;)V\n')+s[j:]
r=t+'/s/it/provaadblock/app/Main$2.smali'; u=open(r).read(); q='.method public onConnect(Lorg/mozilla/geckoview/WebExtension$Port;)V\n    .registers 3\n'; assert u.count(q)==1; open(r,'w').write(u.replace(q,q+'\n    invoke-static {p1}, '+E+'porta(Lorg/mozilla/geckoview/WebExtension$Port;)V\n'))
# uBlock interno: la lista delle estensioni passa da Esterno, e l'accensione di uBlock pure; la pagina iniziale non aspetta piu' la prova di un minuto e mezzo
i,j=m('private synthetic lambda$onCreate$0('); c=s[i:j]; k=c.index('    if-eqz p1, :cond_2a'); c=c[:k]+'    invoke-static {p0, p1}, '+E+'filtra(Landroid/app/Activity;Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p1\n\n'+c[k:]
q='    invoke-virtual {p0, p1, v1, v0}, Lit/provaadblock/app/Main;->attiva('; assert c.count(q)==1; s=s[:i]+c.replace(q,'    const/4 v1, 0x0\n\n'+q)+s[j:]
i,j=m('accendi('); c=s[i:j]; q='    :cond_35\n'; assert c.count(q)==1
s=s[:i]+c.replace(q,q+'    invoke-static {p0, p1, p3, v2, p2}, '+E+'ubo(Landroid/app/Activity;ILorg/mozilla/geckoview/WebExtensionController;Lorg/mozilla/geckoview/GeckoResult$Consumer;Lorg/mozilla/geckoview/GeckoResult$Consumer;)Z\n\n    move-result v3\n\n    if-eqz v3, :cond_ubo\n\n    return-void\n\n    :cond_ubo\n')+s[j:]
# telecomando: i tasti passano prima da Esterno, lo scorrimento pure
q='    .registers 11\n'; i,j=m('public dispatchKeyEvent('); c=s[i:j]; assert c.count(q)==1
s=s[:i]+c.replace(q,q+'\n    invoke-static {p0, p1}, '+E+'tasto(Landroid/app/Activity;Landroid/view/KeyEvent;)Z\n\n    move-result v0\n\n    if-eqz v0, :cond_est\n\n    const/4 v0, 0x1\n\n    return v0\n\n    :cond_est\n')+s[j:]
i,j=m('scorri(FF)V'); s=s[:i]+'.method scorri(FF)V\n    .registers 3\n\n    invoke-static {p0, p1, p2}, '+E+'scorri(Landroid/app/Activity;FF)V\n\n    return-void\n'+s[j:]
i,j=m('protected onCreate('); c=s[i:j]; q='    invoke-virtual {p0}, Lit/provaadblock/app/Main;->semina()V\n'; assert c.count(q)==1
s=s[:i]+c.replace(q,'    invoke-static {p0}, '+E+'puntatore(Landroid/app/Activity;)V\n\n    invoke-static {p0}, '+E+'schede(Landroid/app/Activity;)V\n\n'+q)+s[j:]
open(p,'w').write(s)
r=t+'/s/it/provaadblock/app/Main$Puntatore$1.smali'; u=open(r).read(); i=u.index('    if-gez v2, :cond_97'); j=u.index('    :goto_98\n',i)+len('    :goto_98\n'); assert u.count(':goto_98')==2 and u.count(':cond_97')==u[i:j].count(':cond_97') and 'scorri:I' in u[i:j]
u=u[:i]+'    iget-object v3, p0, Lit/provaadblock/app/Main$Puntatore$1;->this$1:Lit/provaadblock/app/Main$Puntatore;\n\n    iget v3, v3, Lit/provaadblock/app/Main$Puntatore;->y:F\n\n    invoke-static {v2, v3, v0, v1}, '+E+'argine(IFFF)Z\n\n    move-result v2\n'+u[j:]
open(r,'w').write(u)
# numero di versione nel manifest binario: l'attributo versionCode (0x0101021b)
b=bytearray(open(t+'/v/AndroidManifest.xml','rb').read()); o=8; idx=None; fatto=0
while o<len(b):
    tipo,_,n=struct.unpack_from('<HHI',b,o)
    if tipo==0x180: idx=[struct.unpack_from('<I',b,o+8+4*x)[0] for x in range((n-8)//4)].index(0x0101021b)
    if tipo==0x102:
        a0,az,ac=struct.unpack_from('<HHH',b,o+24)
        for x in range(ac):
            q=o+16+a0+x*az
            if struct.unpack_from('<I',b,q+4)[0]==idx: struct.pack_into('<I',b,q+16,int(sys.argv[2])); fatto+=1
        break
    o+=n
assert fatto==1
# nome sotto l'icona, e il permesso di vedere TV Italia (un'altra voce in <queries>: le app con MAIN e LEANBACK_LAUNCHER)
S=8; _,_,sn,n1,_,fl,s0,_=struct.unpack_from('<HHIIIIII',b,S); assert not fl&256
pos=[S+s0+struct.unpack_from('<I',b,S+28+4*x)[0] for x in range(n1)]; testi=[b[q+2:q+2+2*struct.unpack_from('<H',b,q)[0]].decode('utf-16le') for q in pos]
q=pos[testi.index('Browser da TV')]; nuovo='Browser TV'; d=struct.pack('<H',len(nuovo))+nuovo.encode('utf-16le')+b'\0\0'; b[q:q+len(d)]=d
cambio={testi.index('android.intent.action.VIEW'):testi.index('android.intent.action.MAIN'),testi.index('android.intent.category.DEFAULT'):testi.index('android.intent.category.LEANBACK_LAUNCHER')}
o=8; dentro=False; copia=b''; fuori=None; salta=False; prende=False
while o<len(b) and fuori is None:
    tipo,_,n=struct.unpack_from('<HHI',b,o)
    if tipo in (0x102,0x103):
        nome=testi[struct.unpack_from('<I',b,o+20)[0]]; pezzo=bytearray(b[o:o+n])
        if nome=='queries': dentro=tipo==0x102
        if dentro and nome=='intent' and tipo==0x102: prende=True
        if prende and nome!='data':
            if tipo==0x102:
                a0,az,ac=struct.unpack_from('<HHH',pezzo,24)
                for x in range(ac):
                    q=16+a0+x*az; v=cambio[struct.unpack_from('<I',pezzo,q+8)[0]]; struct.pack_into('<I',pezzo,q+8,v); struct.pack_into('<I',pezzo,q+16,v)
            copia+=pezzo
        if prende and nome=='intent' and tipo==0x103: fuori=o+n
    o+=n
assert fuori and copia; b[fuori:fuori]=copia; struct.pack_into('<I',b,4,len(b)); open(t+'/v/AndroidManifest.xml','wb').write(b)
P
mkdir $T/n $T/c; $J org.jf.smali.Main a -a 34 $T/s -o $T/n/$D.dex
# solo per compilare: le classi vere di GeckoView sono gia' nel browser
mkdir -p $T/g/org/mozilla/geckoview; cat > $T/g/org/mozilla/geckoview/GeckoResult.java <<'G'
package org.mozilla.geckoview; public class GeckoResult<T> { public interface Consumer<T> { void accept(T t); } public GeckoResult<Void> accept(Consumer<T> a, Consumer<Throwable> b) { return null; } }
G
cat > $T/g/org/mozilla/geckoview/WebExtension.java <<'G'
package org.mozilla.geckoview; public class WebExtension { public final String id = null; public final boolean isBuiltIn = Boolean.FALSE; public final MetaData metaData = null; public static class MetaData { public final String version = null; } public static class Port { public void postMessage(org.json.JSONObject x) { } } }
G
cat > $T/g/org/mozilla/geckoview/WebExtensionController.java <<'G'
package org.mozilla.geckoview; public class WebExtensionController { public GeckoResult<WebExtension> ensureBuiltIn(String a, String b) { return null; } public GeckoResult<WebExtension> install(String a, String b) { return null; } public GeckoResult<Void> uninstall(WebExtension x) { return null; } }
G
cat > $T/g/org/mozilla/geckoview/GeckoSession.java <<'G'
package org.mozilla.geckoview; public class GeckoSession { public PanZoomController getPanZoomController() { return null; } public boolean isOpen() { return false; } public void exitFullScreen() { } public void goBack() { } }
G
cat > $T/g/org/mozilla/geckoview/PanZoomController.java <<'G'
package org.mozilla.geckoview; public class PanZoomController { public float getScrollFactor() { return 0; } public void onMotionEvent(android.view.MotionEvent e) { } public void scrollBy(ScreenLength x, ScreenLength y, int b) { } }
G
cat > $T/g/org/mozilla/geckoview/ScreenLength.java <<'G'
package org.mozilla.geckoview; public class ScreenLength { public static ScreenLength fromPixels(double v) { return null; } }
G
cat > $T/g/org/mozilla/geckoview/GeckoPreferenceController.java <<'G'
package org.mozilla.geckoview; public class GeckoPreferenceController { public static GeckoResult<Void> setGeckoPref(String n, Integer v, int b) { return null; } public static GeckoResult<Void> setGeckoPref(String n, Boolean v, int b) { return null; } }
G
cat > $T/g/org/mozilla/geckoview/GeckoView.java <<'G'
package org.mozilla.geckoview; public class GeckoView extends android.widget.FrameLayout { public GeckoView(android.content.Context c) { super(c); } public GeckoResult<android.graphics.Bitmap> capturePixels() { return null; } }
G
mkdir $T/gc; javac -nowarn --release 8 -cp $ANDROID -d $T/gc $T/g/org/mozilla/geckoview/*.java 2>&1 | grep -A3 error && exit 1 || true
S=$Q/../box/src/it/tvitalia/siti; javac -nowarn -encoding UTF-8 --release 8 -cp $ANDROID:$T/gc -d $T/c $S/{Lista,Posta,Uscita,Formati}.java $Q/../box/src/io/nayuki/qrcodegen/*.java $Q/browser/Esterno.java $Q/browser/Casa.java 2>&1 | grep -A3 error && exit 1 || true
(cd $T/c && jar cf $T/c.jar . 2>/dev/null); dalvik-exchange --dex --min-sdk-version=26 --output=$T/n/classes3.dex $T/c.jar 2>&1 | grep -v Picked || true
mkdir $T/n/assets; unzip -q -j $P assets/xpi/ubo.xpi -d $T/v; mkdir -p $T/n/assets/sonda; cp $Q/browser/sonda/* $T/n/assets/sonda/; python3 -I $Q/browser/ubo.py $T/v/ubo.xpi $T/n/assets/ubo
cp $T/v/AndroidManifest.xml $T/n/; mkdir -p $T/n/res; cp $Q/browser/icona.png $T/n/res/Js.png; cp $Q/browser/banner.png $T/n/res/Ec.png; cp $P $T/a.apk; (cd $T/n && zip -q -r $T/a.apk AndroidManifest.xml $D.dex classes3.dex assets res); zip -q -d $T/a.apk 'META-INF/*.SF' 'META-INF/*.RSA' META-INF/MANIFEST.MF
zipalign -f -p 4 $T/a.apk $T/b.apk; apksigner sign --ks "$CHIAVE" --ks-pass env:CHIAVE_PASS --v1-signing-enabled true --v4-signing-enabled false --out "$U" $T/b.apk 2>&1 | grep -v Picked || true
apksigner verify --print-certs "$U" 2>/dev/null | grep SHA-256; aapt dump badging "$U" 2>/dev/null | head -1 | cut -c1-90; echo "$T"
