"""Disegna l'icona di TV Italia in tutti i formati: un televisore con "TV" grande quanto lo schermo.
Uso: python3 icona.py CARTELLA   (serve Playwright con Chrome)"""
import io, math, os, sys
from playwright.sync_api import sync_playwright
from PIL import Image

QUI = os.path.dirname(os.path.abspath(__file__))
VERDE, AVORIO, OTTONE = '#0a2a25', '#f3f1e7', '#dcbf82'

def antenna(cx, y, l, sw):
    return f'<path d="M{cx-l*.78} {y-l}L{cx} {y}L{cx+l*.78} {y-l}" fill="none" stroke="{OTTONE}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round"/>'
def schermo(cx, cy, w, h, n=5):
    P = []
    for q in range(240):
        t = q*math.pi/120; a, b = math.cos(t), math.sin(t)
        P.append(f"{cx+w/2*math.copysign(abs(a)**(2/n), a):.1f} {cy+h/2*math.copysign(abs(b)**(2/n), b):.1f}")
    return f'<path d="M{"L".join(P)}Z" fill="{AVORIO}"/>'
def lettere(x, y, w, h):
    """TV disegnato apposta: la T finisce inclinata come la V, cosi' le due lettere si incastrano"""
    S, B, g, k, X = w*.178, h*.29, w*.038, .36, w*.5
    q = X-g; m = (q+B*k)/2; f = h*k; c = (X+w)/2; p = S*1.02
    return (f'<g transform="translate({x} {y})" fill="{VERDE}"><path d="M0 0H{q:.1f}L{q+B*k:.1f} {B:.1f}H{m+S/2:.1f}V{h}H{m-S/2:.1f}V{B:.1f}H0Z"/>'
            f'<path d="M{X:.1f} 0H{X+p:.1f}L{c:.1f} {h*.66:.1f}L{w-p:.1f} 0H{w}L{w-f:.1f} {h}H{X+f:.1f}Z"/></g>')
def marchio():
    return antenna(500, 250, 160, 54) + schermo(500, 575, 920, 700) + lettere(108, 350, 784, 450)

def quadra(sc=1, cy=500, fondo=True):
    r = f'<rect width="1000" height="1000" fill="{VERDE}"/>' if fondo else ''
    return f'<svg viewBox="0 0 1000 1000">{r}<g transform="translate({500-500*sc} {500-cy*sc}) scale({sc})">{marchio()}</g></svg>'
def larga():
    t = f'<text x="742" y="482" font-family="Titillium" font-weight="600" font-size="212" letter-spacing="-4" fill="{AVORIO}">Italia</text>'
    return f'<svg viewBox="0 0 1280 720"><rect width="1280" height="720" fill="{VERDE}"/><g transform="translate(22 14) scale(.69)">{marchio()}</g>{t}</svg>'

def disegna(L):
    """[(svg, larghezza, altezza, trasparente)] -> immagini, disegnate al quadruplo e rimpicciolite"""
    css = open(os.path.join(QUI, '..', 'caratteri', 'titillium.css'), encoding='utf8').read(); out = []
    with sync_playwright() as p:
        b = p.chromium.launch(executable_path='/usr/bin/google-chrome'); pg = b.new_page()
        for s, w, h, tr in L:
            z = max(1, round(1024/w)); pg.set_viewport_size({'width': w*z, 'height': h*z})
            pg.set_content(f'<style>{css}*{{margin:0;background:none}}svg{{display:block;width:100vw;height:100vh}}</style>{s}'); pg.evaluate('document.fonts.ready')
            i = Image.open(io.BytesIO(pg.screenshot(omit_background=tr))).convert('RGBA' if tr else 'RGB'); out.append(i.resize((w, h), Image.LANCZOS))
        b.close()
    return out

if __name__ == '__main__':
    D = sys.argv[1]; q, a, l = quadra(), quadra(.585, 556), larga(); L = []
    for n, w in (('60x60@2x', 120), ('60x60@3x', 180), ('76x76~ipad', 76), ('76x76@2x~ipad', 152), ('83.5x83.5@2x~ipad', 167)): L.append((f'ios/AppIcon{n}.png', q, w, w, False))
    for n, k in (('mdpi', 1), ('xhdpi', 2), ('xxxhdpi', 4)): L += [(f'android/icona-{n}.png', q, 48*k, 48*k, False), (f'android/fronte-{n}.png', a, 108*k, 108*k, False)]
    L += [('box/banner.png', l, 320, 180, False), ('samsung/icon.png', l, 512, 288, False), ('grande.png', q, 1024, 1024, False), ('larga.png', l, 1280, 720, False), ('pc.png', q, 64, 64, False)]
    for (n, _, _, _, _), i in zip(L, disegna([x[1:] for x in L])):
        os.makedirs(os.path.dirname(os.path.join(D, n)) or D, exist_ok=True); i.save(os.path.join(D, n), optimize=True)
    print(len(L), 'immagini')
