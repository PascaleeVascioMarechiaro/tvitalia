#!/bin/bash
# costruisci.sh <cartella app> <uscita.apk>   servono ANDROID (android.jar 34), CHIAVE e CHIAVE_PASS (mai nello spazio pubblico)
set -e; : "${ANDROID:?manca}" "${CHIAVE:?manca}"
A=$(realpath "$1"); U=$(realpath -m "$2"); T=$(mktemp -d); mkdir -p $T/c
aapt package -f -M $A/AndroidManifest.xml -S $A/res $([ -d $A/assets ] && echo -A $A/assets) -I "$ANDROID" -F $T/a.apk
javac -nowarn -encoding UTF-8 --release 8 -Xmaxerrs 20 -cp "$ANDROID" -d $T/c $(find $A/src -name '*.java') 2>&1 | grep -vE 'Picked up|^Note|warning' || true
(cd $T/c && jar cf $T/c.jar .) 2>/dev/null
dalvik-exchange --dex --min-sdk-version=21 --output=$T/classes.dex $T/c.jar 2>&1 | grep -v Picked || true
(cd $T && zip -q a.apk classes.dex); zipalign -f 4 $T/a.apk $T/b.apk
apksigner sign --ks "$CHIAVE" --ks-pass env:CHIAVE_PASS --v1-signing-enabled true --out "$U" $T/b.apk 2>&1 | grep -v Picked || true
apksigner verify -v "$U" 2>&1 | grep -E '^Verif'; aapt dump badging "$U" 2>/dev/null | grep -E '^package|sdkV|targetS|launchable'; ls -la "$U"
