import shutil
import os; os.chdir(os.path.dirname(os.path.abspath(__file__))); S='../tv/'; D='assets/tv/'; os.makedirs(D,exist_ok=True)
s=open(S+'app.js',encoding='utf8').read()
def R(a,b,n=1):
    global s; assert s.count(a)==n,(s.count(a),a[:90]); s=s.replace(a,b)
R("var v=$('v'),h=null","var v=window.NATVID,h=null")
R("try{x.open('GET',u,true);x.send()}catch(e){f(String(e))}}","try{x.open('GET','/get?u='+encodeURIComponent(u),true);x.send()}catch(e){f(String(e))}}")
R("try{x.open('GET',u,true);x.send()}catch(e){f(null)}}","try{x.open('GET','/get?s=1&u='+encodeURIComponent(u),true);x.send()}catch(e){f(null)}}")
# i primi tre caratteri della risposta sono l'esito: la rete lavora fuori dal filo che muove l'interfaccia
R("if(x.status>=200&&x.status<300)f(null,x.responseText);else f('HTTP '+x.status)","var z=(x.responseText||'').slice(0,3);if(z==='200')f(null,x.responseText.slice(3));else f('HTTP '+(z||0))")
R("if(x.readyState>=2&&x.status)f(x.status<400)","if(x.readyState===4&&x.status)f(+(x.responseText||'502')<400)")
R("function dire(s){","function dire(s){show('nero',!!s);")
# su un box lento il controllo dei canali non deve disturbare il video: uno alla volta, solo i nazionali
R("n=0,vivi=3;for(i=0;i<C.length;i++)if(!vivo[C[i].k]||Date.now()-vivo[C[i].k]>2*36e5||C[i].g!=='Locali')q.push(C[i]);","n=0,vivi=1;for(i=0;i<C.length;i++)if(C[i].g!=='Locali'&&C[i]!==cur)q.push(C[i]);")
R("flusso(c.s[j].url,c.g!=='Locali',function","flusso(c.s[j].url,false,function"); R("setTimeout(uno,60)","setTimeout(uno,1500)"); R("for(i=0;i<3;i++)uno()}","uno()}")
R("setTimeout(guida,8000);setTimeout(controlla,15000);","setTimeout(guida,12000);setTimeout(controlla,90000);")
R("else if(k===405)sposta(-0.1);else if(k===406)sposta(0.1);","")
R("else if(prima)vai(prima);else esci()}","else if(Date.now()-viaT<3000)esci();else{viaT=Date.now();toast('Premi ancora Indietro per uscire')}}")
R("var okT=0,","var viaT=0,okT=0,")
R("function esci(){try{ferma();tizen.application.getCurrentApplication().exit()}catch(e){}}","function esci(){ferma();NAT.esci()}")
i=s.index("var T=['0','1'"); j=s.index("function vis(){"); s=s[:i]+s[j:]
R("window.TVI={","window.TVI={testo:function(t){cues=t?[{a:-1,z:1e12,t:t}]:[]},vita:function(si){if(!si)ferma();else if(cur&&!motore){tentati=0;avvia(si&&0)}},")
R("'+(window.TVI_V||'')+'</div>'","'+(window.TVI_V||'')+'. '+esc(NAT.box())+'</div>'")
# mouse o telecomando a puntatore
R("applica();cur=trova(","""document.addEventListener('click',function(e){var x=e.target,n,i,p;if(aperto==='pan'){while(x&&x.parentNode&&x.parentNode.id!=='gr'&&!(x.className&&/(^| )r( |$)/.test(x.className)))x=x.parentNode;if(!x||!x.parentNode)return chiudi();
 p=x.parentNode;if(p.id==='gr'){for(i=0;i<p.children.length;i++)if(p.children[i]===x){gi=i;paese='';sel=0;L=[];col='li';disegna()}return}
 n=[];for(i=0;i<p.children.length;i++)if(/(^| )r( |$)/.test(p.children[i].className))n.push(p.children[i]);sel=Math.max(0,Math.min(sel-4,L.length-RIGHE))+n.indexOf(x);col='li';ok()}
 else if(aperto==='opz'){n=$('oz').querySelectorAll('.o');for(i=0;i<n.length;i++)if(n[i]===x||n[i].contains(x)){oz=i;return ok()}chiudi()}else if(aperto==='bar')apriPan();else if(aperto)chiudi();else apriBarra()});
applica();cur=trova(""")
open(D+'app.js','w',encoding='utf8').write(s)
w=open(S+'guida-worker.js',encoding='utf8').read(); a="x.open('GET',urls[i++],true)"; assert a in w; open(D+'guida-worker.js','w',encoding='utf8').write(w.replace(a,"x.open('GET','/get?u='+encodeURIComponent(urls[i++]),true)").replace("if(x.status===200&&x.response)postMessage({epg:leggi(x.response,want)})","if(x.status===200&&x.response&&x.response.byteLength>20)postMessage({epg:leggi(x.response.slice(3),want)})"))
x=open(S+'index.html',encoding='utf8').read()
for a,b in (('width=1920, user-scalable=no','width=2048, user-scalable=no'),('<script src="$WEBAPIS/webapis/webapis.js"></script>',''),('<video id="v"></video>','<div id="nero"></div>'),('src="hls.js"','src="nativo.js"')): assert a in x,a; x=x.replace(a,b)
open(D+'index.html','w',encoding='utf8').write(x)
c=open(S+'stile.css',encoding='utf8').read()
c=c.replace("html,body{width:1920px;height:1080px;overflow:hidden;background:#000;","html{width:2048px;height:1152px;overflow:hidden;background:transparent}body{position:absolute;left:64px;top:36px;width:1920px;height:1080px;background:transparent;").replace("#v{position:absolute;left:0;top:0;width:1920px;height:1080px}\n#v{background:#000}","#nero{position:absolute;left:-64px;top:-36px;width:2048px;height:1152px;background:#000}")
assert 'transparent;' in c and '#nero' in c
c+='''
/* margine di sicurezza: molte TV tagliano i bordi */
#pan,#gui,#opz{box-shadow:0 0 0 64px rgba(16,13,24,.94)}#gr{background:none}
.ob{padding:30px 16px 0;font-size:22px;line-height:30px;color:#8f86a3}
'''
open(D+'stile.css','w',encoding='utf8').write(c)
shutil.copy('nativo.js',D); [shutil.copy(S+f,D) for f in('dati.js','pako.js')]
