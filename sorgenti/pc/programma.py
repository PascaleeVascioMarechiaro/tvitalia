#!/usr/bin/env python3
"""TV Italia per PC. Doppio clic per aprirla: si chiude da sola quando chiudi la finestra.
Serve solo Python 3.8 o successivo (python.org), senza altri componenti."""
import base64, gzip, http.server, json, os, re, shutil, socket, ssl, subprocess, sys, threading, time, urllib.error, urllib.parse, urllib.request, webbrowser, zlib

PORTA = 47815   # sempre la stessa, cosi' preferiti e aggiornamenti restano
CHI = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0 Safari/537.36'
DENTRO = {'pagina': '@PAGINA@', 'hls': '@HLS@'}
ultima = [time.time()]

def file_interno(n):
    return zlib.decompress(base64.b64decode(DENTRO[n]))

def contesti():
    """Certificati di sistema; se manca qualche autorita' si prova con quelli di certifi, se ci sono."""
    c = [ssl.create_default_context()]
    try:
        import certifi
        c.append(ssl.create_default_context(cafile=certifi.where()))
    except Exception:
        pass
    return c
CONTESTI = contesti()

def apri(u, attesa=20, campo=None):
    q = urllib.request.Request(u, headers={'User-Agent': CHI, 'Accept': '*/*', 'Accept-Encoding': 'identity'})
    if campo: q.add_header('Range', campo)
    errore = None
    for c in CONTESTI:
        try:
            return urllib.request.urlopen(q, timeout=attesa, context=c)
        except urllib.error.HTTPError:
            raise
        except urllib.error.URLError as e:
            errore = e
            if not isinstance(e.reason, ssl.SSLError): break
    raise errore

def lista_m3u(testo, base):
    """Riscrive gli indirizzi di una lista HLS perche' passino tutti da qui: i siti non lasciano leggere i flussi da un'altra pagina."""
    v = lambda x: '/p?u=' + urllib.parse.quote(urllib.parse.urljoin(base, x), safe='')
    o = []
    for r in testo.splitlines():
        if not r.strip(): o.append(r)
        elif r.startswith('#'): o.append(re.sub(r'URI="([^"]+)"', lambda m: 'URI="' + (m[1] if m[1].startswith('data:') else v(m[1])) + '"', r))
        else: o.append(v(r.strip()))
    return '\n'.join(o)

class Servizio(http.server.BaseHTTPRequestHandler):
    protocol_version = 'HTTP/1.1'
    def log_message(self, *a): pass
    def manda(self, stato, tipo, dati, altro=()):
        self.send_response(stato)
        for k, x in (('Content-Type', tipo), ('Content-Length', str(len(dati))), ('Cache-Control', 'no-store'), *altro): self.send_header(k, x)
        self.end_headers()
        if self.command != 'HEAD': self.wfile.write(dati)
    def do_HEAD(self): self.do_GET()
    def do_GET(self):
        ultima[0] = time.time()
        try: self.servi()
        except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError): self.close_connection = True
        except urllib.error.HTTPError as e: self.manda(e.code, 'text/plain', b'')
        except Exception as e:
            try: self.manda(502, 'text/plain; charset=utf-8', str(e).encode())
            except Exception: self.close_connection = True
    def servi(self):
        # risponde solo alla sua finestra: le altre pagine aperte nel browser non possono usarlo
        if self.headers.get('Host') not in ('127.0.0.1:%d' % PORTA, 'localhost:%d' % PORTA) or self.headers.get('Sec-Fetch-Site') == 'cross-site':
            return self.manda(403, 'text/plain', b'')
        p = urllib.parse.urlparse(self.path)
        u = urllib.parse.parse_qs(p.query).get('u', [''])[0]
        if p.path in ('/', '/index.html'): return self.manda(200, 'text/html; charset=utf-8', file_interno('pagina'))
        if p.path == '/hls.js': return self.manda(200, 'text/javascript; charset=utf-8', file_interno('hls'))
        if p.path == '/ping': return self.manda(200, 'text/plain', b'tvitalia')
        if p.path not in ('/get', '/check', '/p') or not re.match(r'https?://[^/]', u, re.I): return self.manda(404, 'text/plain', b'')
        if p.path == '/check':
            try:
                with apri(u, 9) as r: ok = b'#EXTM3U' in r.read(2048)
            except Exception: ok = False
            return self.manda(200, 'application/json', json.dumps({'ok': ok}).encode())
        if p.path == '/get':
            with apri(u, 60) as r: d = r.read()
            if d[:2] == b'\x1f\x8b': d = gzip.decompress(d)
            return self.manda(200, 'text/plain; charset=utf-8', d)
        with apri(u, 20, self.headers.get('Range')) as r:
            tipo = r.headers.get('Content-Type') or 'application/octet-stream'
            primo = r.read(16384) if 'mpegurl' in tipo.lower() or '.m3u' in urllib.parse.urlparse(r.geturl()).path.lower() else r.read(1024)
            if primo.lstrip(b'\xef\xbb\xbf \r\n')[:7] == b'#EXTM3U':
                return self.manda(200, 'application/vnd.apple.mpegurl', lista_m3u((primo + r.read()).decode('utf8', 'replace').lstrip('\ufeff'), r.geturl()).encode())
            self.send_response(r.status)
            self.send_header('Content-Type', tipo); self.send_header('Cache-Control', 'no-store')
            for k in ('Content-Length', 'Content-Range', 'Accept-Ranges'):
                if r.headers.get(k): self.send_header(k, r.headers[k])
            if not r.headers.get('Content-Length'): self.send_header('Connection', 'close'); self.close_connection = True
            self.end_headers()
            if self.command == 'HEAD': return
            self.wfile.write(primo)
            while True:
                b = r.read1(65536) if hasattr(r, 'read1') else r.read(16384)
                if not b: break
                ultima[0] = time.time(); self.wfile.write(b)

class Server(http.server.ThreadingHTTPServer):
    daemon_threads = True
    allow_reuse_address = os.name != 'nt'
    def handle_error(self, *a): pass

def finestra(url):
    """Edge o Chrome in una finestra propria, senza schede. Se non ci sono, il browser predefinito."""
    casa = os.path.join(os.environ.get('LOCALAPPDATA') or os.path.expanduser('~/.local/share'), 'TV Italia')
    posti = [os.path.join(os.environ.get(v, ''), *x) for x in (('Microsoft', 'Edge', 'Application', 'msedge.exe'), ('Google', 'Chrome', 'Application', 'chrome.exe')) for v in ('ProgramFiles(x86)', 'ProgramFiles', 'LOCALAPPDATA') if os.environ.get(v)]
    b = next((x for x in posti if os.path.exists(x)), None) or next((shutil.which(x) for x in ('microsoft-edge', 'google-chrome', 'chromium') if shutil.which(x)), None)
    if not b:
        webbrowser.open(url); return None
    os.makedirs(casa, exist_ok=True)
    return subprocess.Popen([b, '--app=' + url, '--user-data-dir=' + os.path.join(casa, 'finestra'), '--no-first-run', '--no-default-browser-check', '--autoplay-policy=no-user-gesture-required', '--window-size=1280,820'])

def main():
    url = 'http://127.0.0.1:%d/' % PORTA
    try: s = Server(('127.0.0.1', PORTA), Servizio)
    except OSError:
        try: gia = urllib.request.build_opener(urllib.request.ProxyHandler({})).open(url + 'ping', timeout=3).read() == b'tvitalia'
        except Exception: gia = False
        if not gia: raise SystemExit('La porta %d e\' occupata da un altro programma.' % PORTA)
        finestra(url); return
    threading.Thread(target=s.serve_forever, daemon=True).start()
    if '--solo-servizio' in sys.argv:
        while True: time.sleep(60)
    print('TV Italia e\' aperta. Per chiuderla chiudi la sua finestra.')
    inizio, f = time.time(), finestra(url)
    if f: f.wait()
    # se il browser ha passato la finestra a un altro suo processo, si resta accesi finche' qualcuno la usa
    if not f or time.time() - inizio < 8:
        while time.time() - ultima[0] < 900: time.sleep(5)
    s.shutdown()

if __name__ == '__main__': main()
