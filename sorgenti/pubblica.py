#!/usr/bin/env python3
"""Costruisce le pagine e le pubblica.
  python3 sorgenti/pubblica.py base box=2 samsung=2 telefono=2   -> pagine da mettere dentro i pacchetti (cartella /tmp/tvi)
  python3 sorgenti/pubblica.py box=3 [subito]                    -> nuova versione da far scaricare (poi git commit e push)
Il numero deve sempre crescere, anche per tornare indietro."""
import json,re,sys,os,subprocess
Q=os.path.dirname(os.path.abspath(__file__)); R=os.path.dirname(Q); L=lambda p:open(p,encoding='utf8').read()
def firma(t):
    h=5381
    b=t.encode('utf-16le')
    for i in range(0,len(b),2): h=((h*33)&0xffffffff)^(b[i]|b[i+1]<<8)
    return h
def firma2(t):
    a,b,q=1,0,t.encode('utf-16le')
    for i in range(0,len(q),2): a=(a+(q[i]|q[i+1]<<8))%65521; b=(b+a)%65521
    return f'{b}.{a}'
def unisci(d,fuori=()):
    x=L(d+'/index.html'); x=x.replace('<link rel="stylesheet" href="stile.css">','<style>'+L(Q+'/caratteri/titillium.css')+L(d+'/stile.css')+'</style>')
    def js(m):
        n=m[1]
        if n in fuori: return m[0]
        t=L(d+'/'+n); assert '</script' not in t.lower() and '<!--' not in t,n
        return '<script>'+t+'</script>'
    if '@GUIDA@' in x: x=x.replace('@GUIDA@',L(d+'/pako.js')+'\n'+L(d+'/guida-worker.js'))
    return re.sub(r'<script src="([a-z-]+\.js)"></script>',js,x)
def vecchia(x):
    """iPhone e iPad con iOS 12-14: stesso programma, scritto in modo che lo capisca Safari 12, senza i sottotitoli automatici"""
    es=lambda t,l:subprocess.run([os.environ.get('ESBUILD','esbuild'),'--loader='+l,'--target=safari12','--charset=utf8'],input=t,capture_output=True,text=True,check=True).stdout
    x=re.sub(r'<script id="voce"[^>]*>.*?</script>','',x,flags=re.S).replace('<script src="/hls.js"></script>','')
    x=re.sub(r'<style>(.*?)</style>',lambda m:'<style>'+es(m[1],'css')+'.gp{overflow:visible}.gp div{overflow:hidden}.gp span{white-space:nowrap}</style>',x,count=1,flags=re.S)
    return re.sub(r'<script>(.*?)</script>',lambda m:'<script>'+(L(Q+'/telefono/ios12.js') if 'const META' in m[1] else '')+es(m[1],'js').replace('</script','<\\/script')+'</script>',x,flags=re.S)
def pagina(p,v):
    if p=='iphone12': return vecchia(pagina('telefono',v))
    if p=='iphone': p='telefono'
    if p=='telefono': x=L(Q+'/telefono/pagina.html').replace('/*@CARATTERI@*/',L(Q+'/caratteri/titillium.css'))
    elif p=='siti': x=unisci(Q+'/siti-samsung')  # app Siti per la Samsung
    elif p=='samsung': x=unisci(Q+'/tv',('hls.js',))
    else:
        subprocess.run([sys.executable,Q+'/box/pagina.py'],check=True); x=unisci(Q+'/box/assets/tv')
    if p!='siti':
      assert x.count('/*@RADIO@*/[]')==1,p; x=x.replace('/*@RADIO@*/[]',json.dumps(json.load(open(Q+'/radio.json',encoding='utf8')),ensure_ascii=False,separators=(',',':')))
      assert x.count('/*@ZONE@*/{}')==1,p; x=x.replace('/*@ZONE@*/{}',json.dumps(json.load(open(Q+'/zone.json',encoding='utf8')),ensure_ascii=False,separators=(',',':')))
    n=Q+'/box/nuova.txt'; x=x.replace('@NUOVA@',L(n).strip() if os.path.exists(n) else '')  # impronta dell'APK di TV Italia nuova, per chi ha ancora la vecchia
    i=x.rindex('</script>'); x=x[:i]+'\nwindow.TVI_VIVA=true;window.TVI_V=%d;\n'%v+x[i:]
    return x
def testo(x): return json.dumps(x,ensure_ascii=False).replace('</','<\\/').replace('<!--','<\\u0021--').replace('\u2028','\\u2028').replace('\u2029','\\u2029')
def guscio(p,v):
    d=testo(pagina(p,v)); ios=p.startswith('iphone'); p='telefono' if p=='iphone' else p
    s=L(Q+'/avvio.js').replace('@P@',p).replace('@V@',str(v))
    s=s.replace('@URL@','u' if p in('samsung','siti') else "'/get?u='+encodeURIComponent(u)").replace('@TOGLI@',"if(t.slice(0,3)!=='200')t='';else t=t.slice(3);" if p=='box' else '')
    s=s.replace('@VOCE@',testo(L(Q+'/telefono/voce.js')) if p=='telefono' else "''").replace('@DENTRO@',d)
    if ios:
        # l'app iPhone passa dal suo ponte: fetch, non XMLHttpRequest
        i=s.index('function get(u,f){'); j=s.index('/* prende la versione nuova',i)
        s="window.TVI_PC=false;window.TVI_P='"+p+"';\n"+(L(Q+'/telefono/ios12.js') if p=='iphone12' else '')+s[:i]+"function get(u,f){fetch('/get?u='+encodeURIComponent(u)).then(function(r){return r.ok?r.text():''}).then(f,function(){f('')})}\n"+s[j:]
    vp={'telefono':'width=device-width,initial-scale=1','iphone12':'width=device-width,initial-scale=1','samsung':'width=1920, user-scalable=no','siti':'width=1920, user-scalable=no','box':'width=2048, user-scalable=no'}[p]
    return '<!DOCTYPE html>\n<html lang="it"><head><meta charset="utf-8"><meta name="viewport" content="'+vp+'"><title>TV Italia</title>'+('<script src="$WEBAPIS/webapis/webapis.js"></script>' if p in('samsung','siti') else '')+'</head><body style="background:'+('transparent' if p=='box' else '#000')+'"><script>\n'+s+'</script></body></html>\n'
if __name__=='__main__':
    A=sys.argv[1:]; X=[a.split('=') for a in A if '=' in a]
    if A[0]=='base':
        os.makedirs('/tmp/tvi',exist_ok=True)
        for p,v in X: open(f'/tmp/tvi/{p}.html','w',encoding='utf8').write(guscio(p,int(v)))
    else:
        f=R+'/versione.json'; J=json.loads(L(f)) if os.path.exists(f) else {}
        for p,v in X:
            v=int(v); assert v>J.get(p,{}).get('v',0),'il numero deve crescere'
            t=pagina(p,v); os.makedirs(R+'/'+p,exist_ok=True)
            for o in os.listdir(R+'/'+p):
                if o.endswith('.html') and int(o[:-5])<v-3: os.remove(R+'/'+p+'/'+o)
            open(f'{R}/{p}/{v}.html','w',encoding='utf8',newline='').write(t)
            J[p]={'v':v,'f':f'{p}/{v}.html','n':len(t.encode('utf-16le'))//2,'h':firma(t),'a':firma2(t)}
            if 'subito' in A: J[p]['subito']=True
        open(f,'w').write(json.dumps(J,indent=1)+'\n')
    print('fatto',X)
