# App per il box

Telecamere e YouTube sono app a parte: TV Italia Box le installa da Impostazioni, «App per il box».

- Costruire: `ANDROID=<android.jar 34> CHIAVE=<file> CHIAVE_PASS=<password> ./costruisci.sh telecamere uscita.apk`
- La chiave di firma non sta qui: è nei file privati del progetto. Va usata sempre la stessa, altrimenti il box rifiuta l'aggiornamento.
- Gli APK stanno nel ramo `app-box`, cartella `<app>-<versione>/`, file `tutti.1`. Impronta e grandezza vanno scritte in `APPB` dentro `sorgenti/tv/app.js`.
- Nell'app Telecamere non c'è nessun indirizzo, utente o password di casa: il DVR lo cerca da sola in rete, il resto si scrive sul box.
- `sorgenti/tv/app.js` è già pronto per il lettore 12: la pagina 29 si pubblica solo insieme a `box/lettore-12.apk`.
