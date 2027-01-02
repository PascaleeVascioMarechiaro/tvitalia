#!/usr/bin/env python3
"""ubo.py <ubo.xpi> <cartella d'uscita>: uBlock Origin (GPLv3, github.com/gorhill/uBlock) ritoccato per la TV, da mettere dentro il browser come estensione interna.
Cambia solo questo: tiene passabile la finestra dei cookie di Google, salva subito le liste gia' lette (cosi' all'avvio dopo non le rilegge) e aspetta a cercare gli aggiornamenti."""
import sys, zipfile, os, json, shutil
P, D = sys.argv[1:]; VERSIONE = '1.78.2.3'
shutil.rmtree(D, ignore_errors=True); z = zipfile.ZipFile(P)
for n in z.namelist():
    if n.startswith('META-INF/') or n.endswith('/'): continue
    assert not n.startswith('/') and '..' not in n.split('/'), n
    f = os.path.join(D, n); os.makedirs(os.path.dirname(f), exist_ok=True); open(f, 'wb').write(z.read(n))
def cambia(f, *c):
    f = os.path.join(D, f); s = open(f, encoding='utf-8').read()
    for a, b in c: assert s.count(a) == 1, (f, a, s.count(a)); s = s.replace(a, b)
    open(f, 'w', encoding='utf-8').write(s)
cambia('js/background.js', ('selfieDelayInSeconds: 53,', 'selfieDelayInSeconds: 5,'), ('autoUpdateDelayAfterLaunch: 37,', 'autoUpdateDelayAfterLaunch: 120,'))
cambia('js/start.js', ('            ? 2000\n', '            ? 60000\n'))
cambia('js/storage.js', ("    this.extractFilterListMetadata(assetKey, rawDetails.content);\n", """    // TV Italia: la domanda sui cookie di Google passa, l'avviso contro gli adblock dello stesso servizio no
    if ( assetKey === 'ublock-unbreak' ) {
        rawDetails.content += '\\n@@||fundingchoicesmessages.google.com^\\n##.fc-ab-root\\n';
    }

    this.extractFilterListMetadata(assetKey, rawDetails.content);
"""))
f = os.path.join(D, 'manifest.json'); m = json.load(open(f, encoding='utf-8')); assert m['version'] == '1.78.2', m['version']; m['version'] = VERSIONE; json.dump(m, open(f, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print(sum(len(x) for _, _, x in os.walk(D)), 'file')
