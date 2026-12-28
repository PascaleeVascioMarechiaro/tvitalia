set -e
# servono: BT (build-tools Android 34), STR (android.jar e lib/ con media3 1.4.1), CHIAVE e CHIAVE_PASS (mai in questo spazio pubblico)
cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS; T=$BT; J=$STR/android.jar; L=$STR/lib
O=${USCITA:-/tmp/tvi/box}; mkdir -p $O; find $O -mindepth 1 -delete; mkdir -p $O/c $O/d
mkdir -p $O/as/tv; cp assets/*.pem $O/as/; cp /tmp/tvi/box.html $O/as/tv/index.html; cp assets/tv/guida-worker.js assets/tv/pako.js $O/as/tv/
$T/aapt2 compile --dir res -o $O/res.zip
$T/aapt2 link $PROVA -o $O/a.apk -I $J --manifest AndroidManifest.xml -A $O/as $O/res.zip
CP=$(ls $L/*.jar | tr '\n' ':')
javac -nowarn -parameters --release 11 -cp $J:$CP -d $O/c src/it/tvitalia/box/*.java 2>&1 | grep -vE 'Picked up|^Note' || true
java -cp $T/lib/d8.jar com.android.tools.r8.R8 --release --min-api 21 --lib $J --pg-conf r8.pro $(for i in $L/x-*/proguard.txt; do echo --pg-conf $i; done) --output $O/d $(find $O/c -name '*.class') $(ls $L/media3*.jar $L/annotation*.jar $L/collection*.jar $L/exif*.jar $L/guava*.jar $L/failure*.jar) 2>&1 | grep -vE 'Picked up|^Warning|^Info|^Proguard|^ |^}|^$|Stack map|module-info' | head -30 || true
(cd $O/d && zip -q ../a.apk classes*.dex)
$T/zipalign -f 4 $O/a.apk $O/b.apk
$T/apksigner sign --v1-signing-enabled true --v4-signing-enabled false --ks $CHIAVE --ks-pass env:CHIAVE_PASS --out "$O/TV Italia Box.apk" $O/b.apk 2>/dev/null
$T/apksigner verify -v --min-sdk-version 21 "$O/TV Italia Box.apk" 2>/dev/null | head -4
$T/aapt2 dump badging "$O/TV Italia Box.apk" 2>/dev/null | grep -E 'package|sdk|launchable' | cut -c1-140; ls -la $O/*.apk $O/d
