/* Quello che si vede: miniature (decoder del modulo), telecamera intera e registrazioni (video della TV). */
var Schermo=(function(){'use strict';
var MS=window.MediaSource||window.WebKitMediaSource;
function utili(n){return n.filter(function(x){var t=x[0]&31;return t!==7&&t!==8&&t!==9&&t!==6&&t!==12})}
/* Video della TV. metti({chiave,d},tempo,durata) in millesimi; av: vede(l,a), rotto(motivo) */
function Lettore(v,av){
 var L=this,ms,sb,q=[],coda=[],sps='',testa,seq=0,morto=false,url,ultimo=-1,chiudere=false;
 L.fine=0;
 if(!MS){setTimeout(function(){av.rotto('questa TV non apre il video')},0);L.metti=L.scrivi=L.chiudi=function(){};return}
 ms=new MS();url=URL.createObjectURL(ms);v.src=url;
 function rotto(m){if(!morto){morto=true;av.rotto(m)}}
 function errore(){rotto('video non riuscito'+(v.error?' ('+v.error.code+')':''))}
 v.addEventListener('error',errore);
 function gira(){
  if(morto||!sb||sb.updating)return;
  try{
   var b=v.buffered,t=v.currentTime;
   if(b.length&&t-b.start(0)>40){sb.remove(0,t-20);return}
   if(q.length)sb.appendBuffer(q.shift())
  }catch(e){if(e.name==='QuotaExceededError'){try{sb.remove(0,Math.max(.1,v.currentTime-5))}catch(x){rotto('memoria piena')}}else rotto(e.message)}}
 function apri(){if(sb||morto||!testa||ms.readyState!=='open')return;try{sb=ms.addSourceBuffer(testa.tipo)}catch(e){rotto('formato non accettato: '+testa.tipo);return}sb.addEventListener('updateend',gira);sb.addEventListener('error',function(){rotto('immagini non valide')});gira()}
 ms.addEventListener('sourceopen',apri);
 L.metti=function(f,t,dur){
  if(morto)return;var n=Mp4.pezzi(f.d),i,s,p,k;
  if(f.chiave){for(i=0;i<n.length;i++){k=n[i][0]&31;if(k===7)s=n[i];else if(k===8)p=n[i]}
   if(s&&p){k=[].join.call(s)+'/'+[].join.call(p);if(k!==sps){L.scrivi();sps=k;testa=Mp4.testa(s,p);q.push(testa.init);av.vede(testa.largo,testa.alto);apri()}}}
  if(!testa)return;n=utili(n);if(!n.length)return;
  if(t<=ultimo)t=ultimo+1;ultimo=t;coda.push({k:f.chiave,t:t,dur:dur,n:n});L.fine=t+dur};
 L.scrivi=function(){if(coda.length){for(var i=0;i+1<coda.length;i++)coda[i].dur=coda[i+1].t-coda[i].t;q.push(Mp4.pezzo(coda,++seq));coda=[]}gira()};
 L.inCoda=function(){return q.length};
 L.chiudi=function(){morto=true;v.removeEventListener('error',errore);try{v.pause()}catch(e){}v.removeAttribute('src');try{v.load()}catch(e){}URL.revokeObjectURL(url)};
}
/* Una telecamera in diretta: prova RTSP e la porta del DVR a turno, e riprova finche' resta sullo schermo.
   o: {conf, canale, ritardo, video | tela, stato(testo o '')} */
function Vivo(o){
 var via=false,rete,t1,t2,daDvr=false,male=0,visto=false,L,vetro,scarso=false,tent=0;
 var W=352,H=264,x=o.tela.getContext('2d'),im;
 function di(t){if(!via)o.stato(t)}
 function pulisci(){clearInterval(t2);if(rete){rete.chiudi();rete=null}if(L){L.chiudi();L=null}if(vetro){vetro.chiudi();vetro=null}}
 function dipingi(w,h,b){if(via)return;if(o.tela.width!==w||o.tela.height!==h){o.tela.width=w;o.tela.height=h;im=null}
  if(!im)im=x.createImageData(w,h);im.data.set(new Uint8ClampedArray(b));x.putImageData(im,0,0);if(!visto){visto=true;o.tela.style.visibility='visible';di('')}}
 function finita(e){pulisci();if(via)return;di(e);if(visto)male=0;else{daDvr=!daDvr;male++}t1=setTimeout(vai,Math.min(20000,1500+male*1500))}
 function vai(){
  var c=o.conf(),n=++tent,tempo=0,rtp=-1,fps=0,partito=false,cb,ferma=0,prima=-1;if(via)return;
  if(!c.host){di('Manca l\'indirizzo del DVR: apri Impostazioni');t1=setTimeout(vai,3000);return}
  visto=false;
  if(o.video&&!scarso){
   o.tela.style.visibility='hidden';
   L=new Lettore(o.video,{vede:function(){},rotto:function(m){if(via||n!==tent)return;Schermo.ultimo='Video: '+m;scarso=true;pulisci();vai()}});
   cb=function(f){if(!L)return;var d=1000/(fps||12);if(f.fps)fps=f.fps;
    if(f.rtp!==undefined&&rtp>=0){d=((f.rtp-rtp)>>>0)/90;if(d<5||d>1000)d=1000/(fps||12)}
    if(f.rtp!==undefined)rtp=f.rtp;if(prima<0){prima=0;d=0}tempo+=d;L.metti(f,tempo,d||80)};
   t2=setInterval(function(){
    if(!L)return;L.scrivi();var v=o.video,b=v.buffered,e=b.length?b.end(b.length-1):0;
    if(!partito){if(b.length&&e-b.start(0)>.4){partito=true;try{v.currentTime=b.start(0)}catch(x){}v.play()}}
    else{if(!visto&&v.currentTime>b.start(0)+.05&&v.videoWidth){visto=true;di('')}
     if(v.paused)v.play();
     if(e-v.currentTime>4&&v.readyState>1&&++ferma>3){ferma=0;try{v.currentTime=e-.5}catch(x){}}}
   },250)
  }else{
   if(o.video)o.video.style.visibility='hidden';
   vetro=Ponte.vetro(o.video?960:W,o.video?540:H,dipingi);
   cb=function(f){if(vetro)vetro.metti(f.chiave,f.d)};
  }
  rete=(daDvr?Dvr.diretta:Dvr.rtsp)(c,o.canale,!o.video||scarso,cb,finita)}
 t1=setTimeout(function(){Ponte.quando(vai)},o.ritardo||0);
 return{chiudi:function(){via=true;clearTimeout(t1);pulisci()}}}
/* Una registrazione. av: di(testo), ora(secondi DVR) */
function Film(c,rec,v,av){
 var ini=Dvr.ora(rec.inizio),fin=Dvr.ora(rec.fine),via=false,rete,L,mappa,tempo,fps,salto,tutto,errore,partito,ferma,t,fermo=false,detto='';
 var F={},adesso=ini,voluto=null,ancora;
 function di(x){if(x!==detto){detto=x;av.di(x)}}
 function chiudi(){clearInterval(t);if(rete){rete.chiudi();rete=null}if(L){L.chiudi();L=null}}
 function alDvr(m){var i=mappa.length-1;while(i>0&&mappa[i].m>m)i--;return i<0?ini:mappa[i].o+(m-mappa[i].m)/1000}
 function avvia(da){
  chiudi();mappa=[];tempo=0;fps=12;salto=true;tutto=partito=ferma=false;errore=null;voluto=da;ancora=null;di('Scarico\u2026');
  L=new Lettore(v,{vede:function(){},rotto:function(m){if(via)return;Schermo.ultimo='Registrazione: '+m;var x=L;L=null;if(x)x.chiudi();chiudi();di('La TV non riesce a mostrare questa registrazione: '+m)}});
  rete=Dvr.scarica(c,rec,da,function(f){
   if(!L)return;var o=f.ora;
   if(f.chiave){if(f.fps)fps=f.fps;
    if(salto){if(o>=0&&o<da-15&&o>=ini-60){di('Arrivo a quel punto\u2026');return}salto=false}
    var p=mappa[mappa.length-1],a=p?p.o+(tempo-p.m)/1000:da;
    /* il DVR scrive solo il secondo: si corregge quando si e' davvero spostato */
    if(!p||o>=0&&Math.abs(o-a)>1.5)mappa.push({m:tempo,o:o>=0?o:a});
    if(o>=0){if(!ancora||o-ancora.o>120||o<ancora.o)ancora={o:o,n:0};else if(o-ancora.o>=20){var r=ancora.n/(o-ancora.o);if(r>fps*.5&&r<fps*1.6)F.fps=r}}}
   else if(salto)return;
   if(ancora)ancora.n++;
   var d=1000/(F.fps||fps);L.metti(f,tempo,d);tempo+=d},
  function(e){rete=null;tutto=true;errore=e});
  t=setInterval(giro,250)}
 function giro(){
  if(!L)return;L.scrivi();var b=v.buffered,e=b.length?b.end(b.length-1):0,ora=v.currentTime,avanti=tempo/1000-ora;
  if(rete){if(!ferma&&avanti>30){ferma=true;rete.pausa(true)}else if(ferma&&avanti<15){ferma=false;rete.pausa(false)}}
  if(!partito){if(e>.6||tutto&&e>0){partito=true;voluto=null;if(!fermo)v.play();di(fermo?'Pausa':'')}else if(tutto&&!tempo)di(errore||'Il DVR non ha inviato video')}
  else{
   if(ora*1000<=tempo+1000){adesso=alDvr(ora*1000);av.ora(adesso)}
   if(tutto&&e-ora<.3&&!L.inCoda())di(errore||'Fine. Indietro: torna all\'elenco');
   else if(!fermo){if(v.paused)v.play();di(e-ora<.15&&!tutto?'Aspetto il DVR\u2026':'')}}}
 F.pausa=function(){fermo=!fermo;if(partito){if(fermo)v.pause();else v.play()}di(fermo?'Pausa':'')};
 F.salta=function(s){
  var x=Math.max(ini,Math.min((voluto===null?adesso:voluto)+s,fin-3)),i,m,b=v.buffered;
  if(partito&&L)for(i=mappa.length-1;i>=0;i--)if(mappa[i].o<=x){m=mappa[i].m/1000+x-mappa[i].o;if(mappa[i+1]&&m*1000>mappa[i+1].m)break;if(b.length&&m>=b.start(0)+.5&&m<b.end(b.length-1)-.5){v.currentTime=m;adesso=x;av.ora(x);return}break}
  adesso=x;av.ora(x);clearTimeout(F.t);voluto=x;if(L)v.pause();di('Vado alle '+Dvr.scrivi(x).slice(11)+'\u2026');clearInterval(t);F.t=setTimeout(function(){if(!via)avvia(x)},700)};
 F.chiudi=function(){via=true;clearTimeout(F.t);chiudi()};
 avvia(ini);return F}
return{Vivo:Vivo,Film:Film,mse:!!MS,ultimo:''}})();
