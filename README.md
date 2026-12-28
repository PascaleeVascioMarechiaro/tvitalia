# TV Italia

App per guardare i canali TV in streaming gratuito su box Android, telefoni Android e TV Samsung (Tizen 2.4).
Le app installate leggono `versione.json` a ogni avvio e ogni mezz'ora, scaricano la pagina nuova e la usano dalla riapertura successiva.
Se una pagina non parte, tornano da sole a quella di prima.

- `box/`, `samsung/`, `telefono/`: le pagine pubblicate, una per versione.
- `sorgenti/tv`: base comune a Samsung e box. `sorgenti/box`: lettore nativo del box. `sorgenti/telefono`: app per telefono.
- `sorgenti/avvio.js`: il pezzo che cerca, verifica e apre gli aggiornamenti. Non si aggiorna da solo.

## Pubblicare una correzione

1. Modificare i file in `sorgenti/`.
2. `python3 sorgenti/pubblica.py box=N samsung=N telefono=N` con un numero piu' alto di quello in `versione.json`. Con `subito` in fondo le app aperte ricaricano appena la trovano.
3. Commit e push su `main`.

Per tornare indietro si ripubblica il contenuto vecchio con un numero piu' alto.
Le chiavi di firma non sono e non devono stare qui.
