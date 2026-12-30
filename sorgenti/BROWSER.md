# Installare il browser da TV Italia Box (app del box 2.0, versione 11)

Il codice e' pronto in questo ramo. I pacchetti del browser sono nel ramo `browser-file`, gia' pubblici.
Manca solo la firma con la chiave di TV Italia, che non sta qui. Per finire:

1. unire questo ramo in `main`;
2. `python3 pubblica.py base box=28`, poi `box/build.sh` con BT, STR, CHIAVE e CHIAVE_PASS;
3. copiare l'APK firmato in `box/lettore-11.apk` (firma SHA-256 7414aec3...1348f, come lettore-10);
4. `python3 pubblica.py box=28 subito`, commit e push su `main`. Non pubblicare la pagina 28 senza `lettore-11.apk`: LETTORE vale gia' 11.

Il browser va poi installato da Impostazioni, Browser con adblock. Nuove versioni: cartella nuova in `browser-file` e riga BROW in `tv/app.js`.
