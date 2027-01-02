#!/bin/bash
# Costruisce TV Italia nuova (dalla 21, 3.0) dal lettore 11 gia' provato: aggiunge Negozio, la pagina Siti col suo browser, e cambia il nome per Android.
# uso: box21.sh <versione pagina base> <uscita>
set -e; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; . /home/claude/env.sh
R=/home/claude/tvitalia; W=/home/claude/smali; U=$(realpath -m "$2"); cd $W; CP=$(ls ../lib/*.jar | grep -v android-all | tr '\n' ':'); T=$(mktemp -d)
python3 $R/sorgenti/pubblica.py base box=$1 >/dev/null
unzip -o -q -j $R/box/lettore-11.apk classes.dex -d $T; java -cp $CP org.jf.baksmali.Main d -a 34 $T/classes.dex -o $T/s
python3 - $T/s/it/tvitalia/box/Principale.smali <<'P'
import sys,re
p=sys.argv[1]; s=open(p).read()
a='    const-string v2, "NAT"\n\n    invoke-virtual {v0, v1, v2}, Landroid/webkit/WebView;->addJavascriptInterface(Ljava/lang/Object;Ljava/lang/String;)V\n'
assert s.count(a)==1
s=s.replace(a,a+'''
    new-instance v1, Lit/tvitalia/box/Negozio;

    invoke-direct {v1, p0, v0}, Lit/tvitalia/box/Negozio;-><init>(Landroid/app/Activity;Landroid/webkit/WebView;)V

    const-string v2, "NEG"

    invoke-virtual {v0, v1, v2}, Landroid/webkit/WebView;->addJavascriptInterface(Ljava/lang/Object;Ljava/lang/String;)V
''')
open(p,'w').write(s)
import glob
# se Android chiude la pagina mentre c'e' un sito davanti, TV Italia si rifa' solo al ritorno
n=0
for p in glob.glob(sys.argv[1].replace('Principale.smali','*.smali')):
    s=open(p).read(); k=re.sub(r'invoke-virtual \{([vp]\d+)\}, L(?:it/tvitalia/box/Principale|android/app/Activity);->recreate\(\)V',r'invoke-static {\1}, Lit/tvitalia/siti/Pagina;->rinasci(Landroid/app/Activity;)V',s); n+=k!=s; open(p,'w').write(k)
assert n==1,n
P
java -cp $CP org.jf.smali.Main a -a 34 $T/s -o $T/uno.dex
mkdir -p $T/c $T/as/tv $T/as/siti $T/z; cp $R/sorgenti/box/assets/siti/dentro.js $T/as/siti/; javac -nowarn -encoding UTF-8 --release 8 -cp $ANDROID -d $T/c $R/sorgenti/box/src/it/tvitalia/box/Negozio.java $(find $R/sorgenti/box/src/it/tvitalia/siti $R/sorgenti/box/src/io $R/sorgenti/box/src/org -name '*.java') 2>&1 | grep -E error -A3 || true
(cd $T/c && jar cf $T/n.jar .); dalvik-exchange --dex --min-sdk-version=21 --output=$T/due.dex $T/n.jar
cp $R/sorgenti/box/assets/*.pem $T/as/; cp /tmp/tvi/box.html $T/as/tv/index.html; cp $R/sorgenti/box/assets/tv/guida-worker.js $R/sorgenti/box/assets/tv/pako.js $T/as/tv/
aapt package -f --rename-manifest-package it.provaadblock.app -M $R/sorgenti/box/AndroidManifest.xml -S $R/sorgenti/box/res -A $T/as -I $ANDROID -F $T/a.apk
cp $T/uno.dex $T/z/classes.dex; cp $T/due.dex $T/z/classes2.dex; (cd $T/z && zip -q ../a.apk classes.dex classes2.dex)
zipalign -f 4 $T/a.apk $T/b.apk; apksigner sign --ks "$CHIAVE" --ks-pass env:CHIAVE_PASS --v1-signing-enabled true --v4-signing-enabled false --out "$U" $T/b.apk
apksigner verify --print-certs "$U" | grep SHA-256; ls -la "$U"; echo $T
