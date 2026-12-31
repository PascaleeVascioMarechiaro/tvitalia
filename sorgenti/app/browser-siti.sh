#!/bin/bash
# browser-siti.sh <apk di prima> <uscita> <numero versione>: aggiunge al browser completo i siti del foglio Google. Il programma del browser e' quello di prima, si toccano solo cinque punti, e uBlock entra come estensione interna ritoccata da browser/ubo.py.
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
i,j=m('casa()V'); c=s[i:j]; k=c.index('new-array v1, v4, [[Ljava/lang/String;'); assert c.count('new-array v1, v4, [[Ljava/lang/String;')==1
s=s[:i]+c[:k]+'invoke-static {p0}, '+E+'casa(Landroid/app/Activity;)Ljava/lang/String;\n\n    move-result-object v1\n\n    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;\n\n    '+c[k:]+s[j:]
# uBlock interno: la lista delle estensioni passa da Esterno, e l'accensione di uBlock pure; la pagina iniziale non aspetta piu' la prova di un minuto e mezzo
i,j=m('private synthetic lambda$onCreate$0('); c=s[i:j]; k=c.index('    if-eqz p1, :cond_2a'); c=c[:k]+'    invoke-static {p0, p1}, '+E+'filtra(Landroid/app/Activity;Ljava/util/List;)Ljava/util/List;\n\n    move-result-object p1\n\n'+c[k:]
q='    invoke-virtual {p0, p1, v1, v0}, Lit/provaadblock/app/Main;->attiva('; assert c.count(q)==1; s=s[:i]+c.replace(q,'    const/4 v1, 0x0\n\n'+q)+s[j:]
i,j=m('accendi('); c=s[i:j]; q='    :cond_35\n'; assert c.count(q)==1
s=s[:i]+c.replace(q,q+'    invoke-static {p0, p1, p3, v2, p2}, '+E+'ubo(Landroid/app/Activity;ILorg/mozilla/geckoview/WebExtensionController;Lorg/mozilla/geckoview/GeckoResult$Consumer;Lorg/mozilla/geckoview/GeckoResult$Consumer;)Z\n\n    move-result v3\n\n    if-eqz v3, :cond_ubo\n\n    return-void\n\n    :cond_ubo\n')+s[j:]
open(p,'w').write(s)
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
assert fatto==1; open(t+'/v/AndroidManifest.xml','wb').write(b)
P
mkdir $T/n $T/c; $J org.jf.smali.Main a -a 34 $T/s -o $T/n/$D.dex
# solo per compilare: le classi vere di GeckoView sono gia' nel browser
mkdir -p $T/g/org/mozilla/geckoview; cat > $T/g/org/mozilla/geckoview/GeckoResult.java <<'G'
package org.mozilla.geckoview; public class GeckoResult<T> { public interface Consumer<T> { void accept(T t); } public GeckoResult<Void> accept(Consumer<T> a, Consumer<Throwable> b) { return null; } }
G
cat > $T/g/org/mozilla/geckoview/WebExtension.java <<'G'
package org.mozilla.geckoview; public class WebExtension { public final String id = null; public final boolean isBuiltIn = Boolean.FALSE; public final MetaData metaData = null; public static class MetaData { public final String version = null; } }
G
cat > $T/g/org/mozilla/geckoview/WebExtensionController.java <<'G'
package org.mozilla.geckoview; public class WebExtensionController { public GeckoResult<WebExtension> ensureBuiltIn(String a, String b) { return null; } public GeckoResult<WebExtension> install(String a, String b) { return null; } public GeckoResult<Void> uninstall(WebExtension x) { return null; } }
G
mkdir $T/gc; javac -nowarn --release 8 -d $T/gc $T/g/org/mozilla/geckoview/*.java 2>&1 | grep -A3 error && exit 1 || true
S=$Q/../box/src/it/tvitalia/siti; javac -nowarn -encoding UTF-8 --release 8 -cp $ANDROID:$T/gc -d $T/c $S/Lista.java $Q/browser/Esterno.java 2>&1 | grep -A3 error && exit 1 || true
(cd $T/c && jar cf $T/c.jar . 2>/dev/null); dalvik-exchange --dex --min-sdk-version=26 --output=$T/n/classes3.dex $T/c.jar 2>&1 | grep -v Picked || true
mkdir $T/n/assets; unzip -q -j $P assets/xpi/ubo.xpi -d $T/v; python3 -I $Q/browser/ubo.py $T/v/ubo.xpi $T/n/assets/ubo
cp $T/v/AndroidManifest.xml $T/n/; cp $P $T/a.apk; (cd $T/n && zip -q -r $T/a.apk AndroidManifest.xml $D.dex classes3.dex assets); zip -q -d $T/a.apk 'META-INF/*.SF' 'META-INF/*.RSA' META-INF/MANIFEST.MF
zipalign -f -p 4 $T/a.apk $T/b.apk; apksigner sign --ks "$CHIAVE" --ks-pass env:CHIAVE_PASS --v1-signing-enabled true --v4-signing-enabled false --out "$U" $T/b.apk 2>&1 | grep -v Picked || true
apksigner verify --print-certs "$U" 2>/dev/null | grep SHA-256; aapt dump badging "$U" 2>/dev/null | head -1 | cut -c1-90; echo "$T"
