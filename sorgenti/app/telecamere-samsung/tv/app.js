(function(){'use strict';
var base=document.getElementById('base'),avv=document.getElementById('avviso'),CAM=8,NOMI=['cerca','casa','utente','password','video','dvr','stato'];
var TIT={cerca:'Cerca il DVR da solo',casa:'Indirizzo del DVR',utente:'Utente',password:'Password',video:'Porta video',dvr:'Porta registrazioni',stato:'Controlla il collegamento'};
var BASE={utente:'admin',video:'554',dvr:'34567'};
var dove='',su=0,vivi=[],film=null,ricerca=null,giro=0,rCam=0,rGiorno=0,rSel=0,rec=null,oSel=0,scrive=null,cerco=false,avT;
function leggi(k){var v=null;try{v=localStorage.getItem('tel.'+k)}catch(e){}return v===null?BASE[k]||'':v}
function metti(k,v){try{localStorage.setItem('tel.'+k,v.trim())}catch(e){}}
function porta(k){var n=parseInt(leggi(k),10);return n>0&&n<65536?n:+BASE[k]}
function conf(){return{host:leggi('casa'),video:porta('video'),dvr:porta('dvr'),utente:leggi('utente'),password:leggi('password')}}
function el(c,t,p){var e=document.createElement('div');e.className=c||'';if(t)e.textContent=t;(p||base).appendChild(e);return e}
function nome(c){return'Telecamera '+(c+1)}
function avviso(t,ms){avv.textContent=t;avv.className='si';clearTimeout(avT);avT=setTimeout(function(){avv.className=''},ms||5000)}
function pulisci(){giro++;if(ricerca){ricerca.chiudi();ricerca=null}vivi.forEach(function(v){v.chiudi()});vivi=[];if(film){film.chiudi();film=null}scrive=null;base.innerHTML=''}
function riquadro(p,c,video,ritardo){
 var v,t,s;if(video){v=document.createElement('video');p.appendChild(v)}t=document.createElement('canvas');t.width=2;t.height=2;p.appendChild(t);
 s=el('st','Collego\u2026',p);el('nm',nome(c),p);
 vivi.push(Schermo.Vivo({conf:conf,canale:c,ritardo:ritardo,video:v,tela:t,stato:function(x){s.textContent=x;s.style.display=x?'':'none'}}))}

/* ---- griglia ---- */
function griglia(){
 var i,d;pulisci();dove='griglia';
 for(i=0;i<CAM;i++){d=el('cam');d.style.left=64+i%4*452+'px';d.style.top=64+(i>>2)*376+'px';riquadro(d,i,false,i*200)}
 ['Registrazioni','Impostazioni'].forEach(function(t,i){d=el('tasto',t);d.style.left=64+i*380+'px';d.style.top='842px'});
 el('nota','OK: ingrandisci. Ancora OK: le sue registrazioni. Gi\u00f9: impostazioni');segna()}
function segna(){var i,L=base.children;for(i=0;i<10;i++)L[i].className=(i<8?'cam':'tasto')+(i===su?' on':'')}
function okGriglia(){if(su<8)intera(su);else if(su===8)elenco();else opzioni()}
/* ---- una telecamera intera ---- */
function intera(c){pulisci();dove='intera';su=c;riquadro(el('tutto'),c,true,0)}
/* ---- registrazioni ---- */
function giorno(){var d=new Date();d.setDate(d.getDate()-rGiorno);return d}
function nomeGiorno(){var d=giorno();return rGiorno===0?'Oggi':rGiorno===1?'Ieri':['domenica','luned\u00ec','marted\u00ec','mercoled\u00ec','gioved\u00ec','venerd\u00ec','sabato'][d.getDay()]+' '+d.getDate()+' '+['gennaio','febbraio','marzo','aprile','maggio','giugno','luglio','agosto','settembre','ottobre','novembre','dicembre'][d.getMonth()]}
function elenco(){if(su<8)rCam=su;rGiorno=0;mostra(true)}
function mostra(daCapo){
 var n,d,g,m;pulisci();n=giro;dove='elenco';el('tit','Registrazioni');el('sot',nome(rCam)+'   \u00b7   '+nomeGiorno());el('nota','Destra e sinistra: giorno. Tasti canale o numeri 1-8: telecamera. OK: guarda');
 if(!daCapo){lista();return}
 rec=null;rSel=0;m=el('msg','Cerco\u2026');d=giorno();g=d.getFullYear()+'-'+Dvr.due(d.getMonth()+1)+'-'+Dvr.due(d.getDate());
 if(!leggi('casa')){m.textContent='Manca l\'indirizzo del DVR: apri Impostazioni';return}
 ricerca=Dvr.cerca(conf(),rCam,g+' 00:00:00',g+' 23:59:59',function(e,L){if(n!==giro)return;ricerca=null;if(e){m.textContent=e;m.className='msg male';return}rec=L;rSel=Math.max(0,L.length-1);mostra(false)})}
function lista(){
 var i,p,r;if(!rec.length){el('msg','Nessuna registrazione in questo giorno');return}
 p=Math.max(0,Math.min(rSel-4,rec.length-9));
 for(i=p;i<Math.min(rec.length,p+9);i++){r=el('voce'+(i===rSel?' on':''),rec[i].inizio.slice(11,16)+' \u2013 '+rec[i].fine.slice(11,16)+'     '+rec[i].mb+' MB');r.style.top=250+(i-p)*80+'px'}}
function guarda(){
 var r=rec[rSel],v,o,m;pulisci();dove='film';v=document.createElement('video');v.className='pieno';base.appendChild(v);o=el('ora',nome(rCam)+'   '+r.inizio.slice(11));m=el('dice','Scarico\u2026');
 film=Schermo.Film(conf(),r,v,{di:function(t){m.textContent=t;m.style.display=t?'':'none'},ora:function(s){o.textContent=nome(rCam)+'   '+Dvr.scrivi(s).slice(11)}})}
/* ---- impostazioni ---- */
function opzioni(){
 var i,k,v,d;pulisci();dove='opzioni';el('tit','Impostazioni');
 for(i=0;i<NOMI.length;i++){k=NOMI[i];v=leggi(k);if(k==='password')v=v?'\u2022\u2022\u2022\u2022\u2022\u2022':'vuota';if(k==='casa'&&!v)v='da impostare';
  d=el('opz'+(i===oSel?' on':''),TIT[k]+(k==='cerca'||k==='stato'?'':':   '+v));d.style.top=200+i*104+'px'}
 el('nota','OK: cambia. Indietro: telecamere')}
function okOpzioni(){
 var k=NOMI[oSel],d,i;if(k==='cerca')return trova();if(k==='stato')return stato();
 d=el('scrivi');el('sot2',TIT[k],d);i=document.createElement('input');i.type=k==='video'||k==='dvr'?'number':'text';i.value=leggi(k);i.setAttribute('autocomplete','off');d.appendChild(i);el('aiuto','OK o Fine: salva. Indietro: annulla',d);
 scrive={k:k,i:i};i.focus()}
function salva(si){var s=scrive;if(!s)return;scrive=null;if(si){metti(s.k,s.i.value);if(s.k==='casa')oSel=3}s.i.blur();opzioni()}
/* indirizzo della TV, per cercare nella stessa rete */
function mio(f){
 var ip='',n=2;function fine(){if(!--n)f(ip)}
 try{ip=webapis.network.getIp()||''}catch(e){}
 if(ip)return f(ip);
 ['ETHERNET_NETWORK','WIFI_NETWORK'].forEach(function(k){try{tizen.systeminfo.getPropertyValue(k,function(p){if(/^\d+\.\d+\.\d+\.\d+$/.test(p.ipAddress)&&p.ipAddress!=='0.0.0.0')ip=p.ipAddress;fine()},fine)}catch(e){fine()}})}
function trova(poi){
 if(cerco)return;cerco=true;avviso('Cerco il DVR nella rete di casa\u2026',30000);
 mio(function(ip){
  var L=[],p=porta('dvr'),aperti=0,fatto=false,reti=/^(10|172|192)\./.test(ip)?[ip.replace(/\.\d+$/,'.')]:['192.168.1.','192.168.0.'];
  reti.forEach(function(r){for(var i=1;i<255;i++)if(r+i!==ip)L.push(r+i)});
  function fine(h){if(fatto)return;fatto=true;cerco=false;if(!h){avviso(Ponte.stato==='rotto'?'La TV non riesce a collegarsi: '+Ponte.errore:'DVR non trovato. Controlla che sia acceso e sulla stessa rete della TV, oppure scrivi l\'indirizzo',9000);return}
   metti('casa',h);avviso('DVR trovato: '+h+'. Se ha una password, scrivila qui',8000);if(dove==='opzioni'&&!scrive){oSel=3;opzioni()}}
  function altro(){if(fatto)return;if(!L.length||Ponte.stato==='rotto'){if(!aperti)fine('');return}var h=L.shift();aperti++;Ponte.risponde(h,p,900,function(si){aperti--;if(si)fine(h);else altro()})}
  Ponte.quando(function(){for(var i=0;i<24;i++)altro()})})}
/* Righe da fotografare se qualcosa non va: niente password */
function stato(){
 pulisci();dove='stato';el('tit','Controllo');var n=giro,y=200,c=conf();
 function r(t){var d=el('riga',t);d.style.top=y+'px';y+=62;return d}
 r('Telecamere '+VERSIONE);r('Modulo: '+(Ponte.stato==='pronto'?'pronto':Ponte.stato+' '+Ponte.errore));r('Video della TV: '+(Schermo.mse?'s\u00ec':'no'));
 var t='';try{t=tizen.systeminfo.getCapability('http://tizen.org/feature/platform.version')}catch(e){}r('Tizen '+(t||'?')+'   '+((/Chrome\/[\d.]+/.exec(navigator.userAgent)||[''])[0]));
 var a=r('Indirizzo TV: \u2026');mio(function(ip){if(n===giro)a.textContent='Indirizzo TV: '+(ip||'non letto')});
 r('DVR: '+(c.host||'da impostare'));
 if(c.host)[['Porta video ',c.video],['Porta registrazioni ',c.dvr]].forEach(function(p){var d=r(p[0]+p[1]+': provo\u2026');Ponte.risponde(c.host,p[1],5000,function(si){if(n===giro)d.textContent=p[0]+p[1]+(si?': risponde':': non risponde')})});
 if(c.host){var g=r('Accesso: provo\u2026'),o=Dvr.scrivi(Date.now()/1000).slice(0,10);ricerca=Dvr.cerca(c,0,o+' 00:00:00',o+' 23:59:59',function(e,L){ricerca=null;if(n===giro)g.textContent=e||'Accesso: riuscito, '+L.length+' registrazioni oggi sulla 1'})}
 if(Schermo.ultimo)r('Ultimo errore: '+Schermo.ultimo);
 el('nota','Se qualcosa non va, fai una foto a questa pagina. Indietro: impostazioni')}

/* ---- telecomando ---- */
function indietro(){
 if(scrive)return salva(false);
 if(dove==='griglia'){pulisci();try{tizen.application.getCurrentApplication().exit()}catch(e){}return}
 if(dove==='film')return mostra(false);if(dove==='stato')return opzioni();
 if(dove==='elenco')su=rCam;else if(dove==='opzioni')su=9;griglia()}
document.addEventListener('keydown',function(e){
 var k=e.keyCode,ok=k===13,num=k>=49&&k<=56?k-49:k>=97&&k<=104?k-97:-1,lato=k===39?1:k===37?-1:0,alto=k===40?1:k===38?-1:0,can=k===427||k===33?1:k===428||k===34?7:0;
 if(scrive){if(k===13||k===65376){e.preventDefault();salva(true)}else if(k===10009||k===27||k===65385){e.preventDefault();salva(false)}return}
 if(k===10009||k===27||k===8){e.preventDefault();if(!e.repeat)indietro();return}
 if(ok&&e.repeat)return;
 if(lato||alto||ok||num>=0||can)e.preventDefault();
 if(dove==='griglia'){
  if(num>=0)return intera(num);if(ok)return okGriglia();
  if(lato>0){if(su<7)su++;else if(su===8)su=9}else if(lato<0){if(su>0&&su<8)su--;else if(su===9)su=8}
  else if(alto>0)su=su<4?su+4:su<6?8:su<8?9:su;else if(alto<0)su=su===8?4:su===9?6:su>3?su-4:su;
  if(lato||alto)segna()}
 else if(dove==='intera'){if(ok)elenco();else if(num>=0)intera(num);else if((lato||can)&&!e.repeat)intera((su+(can||lato+8))%8)}
 else if(dove==='elenco'){
  if(ok){if(rec&&rec.length)guarda()}
  else if(alto){if(rec&&rec[rSel+alto]){rSel+=alto;mostra(false)}}
  else if(lato){if(!e.repeat&&rGiorno-lato>=0){rGiorno-=lato;mostra(true)}}
  else if(num>=0||can){rCam=num>=0?num:(rCam+can)%8;mostra(true)}}
 else if(dove==='film'){if(!film)return;if(ok||k===10252||k===415||k===19)film.pausa();else if(lato)film.salta(lato*30);else if(alto)film.salta(-alto*300);else if(k===412)film.salta(-30);else if(k===417)film.salta(30)}
 else if(dove==='opzioni'){if(ok)okOpzioni();else if(alto){oSel=Math.max(0,Math.min(NOMI.length-1,oSel+alto));opzioni()}}});
document.addEventListener('visibilitychange',function(){
 if(document.hidden){pulisci();if(dove==='film')dove='elenco'}
 else if(dove==='intera')intera(su);else if(dove==='elenco')mostra(!rec);else if(dove==='opzioni'||dove==='stato')opzioni();else griglia()});
['1','2','3','4','5','6','7','8','ChannelUp','ChannelDown','MediaPlayPause','MediaPlay','MediaPause','MediaRewind','MediaFastForward'].forEach(function(t){try{tizen.tvinputdevice.registerKey(t)}catch(e){}});
try{webapis.appcommon.setScreenSaver(webapis.appcommon.AppCommonScreenSaverState.SCREEN_SAVER_OFF)}catch(e){}
Ponte.rotto=function(){avviso('Il modulo della TV si \u00e8 fermato: chiudi e riapri Telecamere',15000)};
Ponte.avvia(document.getElementById('ponte'));
if(leggi('casa'))griglia();else{opzioni();trova()}
})();
