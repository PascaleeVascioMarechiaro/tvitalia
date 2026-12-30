# App per il box

Telecamere e YouTube sono app a parte: TV Italia Box le installa da Impostazioni, «App per il box».

- Costruire: `ANDROID=<android.jar 34> CHIAVE=<file> CHIAVE_PASS=<password> ./costruisci.sh telecamere uscita.apk`
- La chiave di firma non sta qui: è nei file privati del progetto. Va usata sempre la stessa, altrimenti il box rifiuta l'aggiornamento.
- Gli APK stanno nel ramo `app-box`, cartella `<app>-<versione>/`, file `tutti.1`. Impronta e grandezza vanno scritte in `APPB` dentro `sorgenti/tv/app.js`.
- Nell'app Telecamere non c'è nessun indirizzo, utente o password di casa: il DVR lo cerca da sola in rete, il resto si scrive sul box.
- TV Italia nuova (dalla 21, 3.0) è firmata con questa stessa chiave: quella della vecchia TV Italia Box è senza password. Per Android si chiama `it.provaadblock.app`, l'unico nome che il lettore 11 sa installare. Si costruisce con `sorgenti/box/lettore21.sh`.
- L'impronta del suo APK sta in `sorgenti/box/nuova.txt`; il file è nel ramo `app-box`, cartella `tvitalia-21/`, e in `box/lettore-21.apk` per reinstallarla. Se cambia, vanno aggiornati tutti e tre.
- Il browser ora si chiama `it.tvitalia.surfing`: è l'APK 3.0 di prima con nome e firma cambiati (`browser-rinomina.py`), perché i suoi sorgenti non ci sono.
- YouTube salta gli sponsor con i dati di SponsorBlock (https://sponsor.ajay.app): chiede solo le prime 4 cifre dell'impronta del video.
