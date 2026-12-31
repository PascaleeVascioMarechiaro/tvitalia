/* Siti per la TV Samsung del 2016: la lista del foglio Google e i link mandati dal telefono. I siti li apre il browser della TV; i collegamenti diretti a un video si vedono qui */
(function(){'use strict';
var PAGINA='https://pascaleevasciomarechiaro.github.io/tvitalia/',SMISTA=window.TVI_SMISTA||[['wss://broker.emqx.io:8084/mqtt','ws://broker.emqx.io:8083/mqtt'],['wss://test.mosquitto.org:8081/mqtt','ws://test.mosquitto.org:8080/mqtt']];
var SL=[],si=0,errore='',fili=[],visti=leggi('visti',[]),tT=0,scT=0,tuT=0,canale,cifra,modo='lista';
function $(i){return document.getElementById(i)}
function esc(s){return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;')}
function leggi(k,d){try{var x=JSON.parse(localStorage.getItem('siti.'+k));return x===null?d:x}catch(e){return d}}
function scrivi(k,x){try{localStorage.setItem('siti.'+k,JSON.stringify(x))}catch(e){}}
function di(t,ms){$('toast').innerHTML=esc(t);$('toast').style.display='block';clearTimeout(tT);tT=setTimeout(function(){$('toast').style.display='none'},ms||5000)}
function due(n){return(n<10?'0':'')+n}

/* ---- il foglio: Nome, Link, Adblock, Mostra. Stesse regole del box; l'adblock qui non c'e' ---- */
function indirizzo(t){t=String(t).replace(/^\s+|\s+$/g,'');if(t.length>4000||/[\s"<>]/.test(t))return'';if(/^https?:\/\/[^\/]/i.test(t))return t;return/^([a-z0-9_]([a-z0-9_-]*[a-z0-9])?\.)+[a-z][a-z0-9-]+(:\d{1,5})?([\/?#]\S*)?$/i.test(t)?'https://'+t:''}
function sede(u){return u.replace(/^https?:\/\/(www\.)?/i,'').replace(/[\/?#].*$/,'')}
function pulito(t){return String(t).replace(/\s+/g,' ').replace(/^ | $/g,'').slice(0,80)}
function dati(u){var g=/[#&?]gid=(\d+)/.exec(u),m=/^(https?:\/\/docs\.google\.com\/(?:a\/[^\/]+\/)?spreadsheets\/(?:u\/\d+\/)?d\/e\/[\w-]{20,})\/pub/.exec(u);if(m)return m[1]+'/pub?output=csv'+(g?'&single=true&gid='+g[1]:'');m=/^https?:\/\/docs\.google\.com\/(?:a\/[^\/]+\/)?spreadsheets\/(?:u\/\d+\/)?d\/([\w-]{20,})/.exec(u);return m?'https://docs.google.com/spreadsheets/d/'+m[1]+'/export?format=csv'+(g?'&gid='+g[1]:''):u}
function caselle(t){var R=[],r=[],s='',q=false,i,c;t=t.replace(/^\ufeff/,'');for(i=0;i<t.length;i++){c=t.charAt(i);if(q){if(c!=='"')s+=c;else if(t.charAt(i+1)==='"'){s+='"';i++}else q=false}else if(c==='"'&&/^\s*$/.test(s)){q=true;s=''}else if(c===','||c===';'||c==='\t'){r.push(s);s=''}else if(c==='\n'||c==='\r'){r.push(s);R.push(r);s='';r=[]}else s+=c}r.push(s);R.push(r);return R}
function no(x){return/^\s*(no|n|0|falso|false)\s*$/i.test(x||'')}
function lista(t){var R=caselle(t),o=[],V={},cn=-1,cl=-1,cm=-1,i,j,g,r,x,u,n,d;for(i=0;i<R.length&&o.length<300;i++){r=R[i];if(cl<0){var a={n:-1,l:-1,m:-1};for(j=0;j<r.length;j++){x=pulito(r[j]).toLowerCase();if(x==='nome'||x==='sito'||x==='titolo')a.n=j;else if(x==='link'||x==='indirizzo'||x==='url')a.l=j;else if(x.indexOf('mostra')===0)a.m=j}if(a.l>=0){cn=a.n;cl=a.l;cm=a.m;continue}}
 u='';n='';d=-1;if(cl>=0){u=indirizzo(r[cl]||'');if(cn>=0)n=pulito(r[cn]||'')}else{for(g=0;g<2&&!u;g++)for(j=0;j<r.length&&!u;j++)if((g||r[j].indexOf('://')>0)&&(u=indirizzo(r[j])))d=j;for(j=0;j<r.length&&!n;j++)if(j!==d)n=pulito(r[j])}
 if(!u||cm>=0&&no(r[cm])||V[u])continue;V[u]=1;o.push({n:n||sede(u),u:u})}return o}
function rileggi(f){var u=leggi('fonte',''),x;f=f||function(){};if(!u)return f('');function fine(e){errore=e;disegna();f(e)}x=new XMLHttpRequest();x.open('GET',dati(u)+(dati(u)===u?'':'&_='+Date.now()),true);x.timeout=25000;x.onload=function(){var t=x.responseText||'',l;if(x.status!==200)return fine(x.status===401||x.status===403?NOCOND:'Il foglio non risponde ('+x.status+')');if(/^\s*</.test(t))return fine(NOCOND);l=lista(t);if(!l.length)return fine('Nel foglio non trovo link');if(u===leggi('fonte',''))scrivi('lista',l);fine('')};x.onerror=x.ontimeout=function(){fine('Non riesco a leggere il foglio. Uso l\u2019ultima copia.')};x.send()}
var NOCOND='Il foglio non \u00e8 condiviso: in Condividi scegli \u00abChiunque abbia il link\u00bb';

/* ---- la pagina ---- */
function voci(){var R=[];function gr(g,l,x,s){l.forEach(function(y,i){R.push({g:i?'':g,t:y.n,s:s?s(y):y.u.replace(/^https?:\/\/(www\.)?/,'').replace(/\/$/,''),u:y.u,x:x,fa:function(){apri(y)}})})}
 gr('Mandati dal telefono',leggi('mandati',[]).slice(0,4),1,function(y){var d=new Date(y.d);return(y.da?'Da '+y.da+', ':'')+due(d.getDate())+'/'+due(d.getMonth()+1)+' alle '+due(d.getHours())+':'+due(d.getMinutes())});gr('I tuoi siti',leggi('lista',[]));
 R.push({g:'Altro',t:'Scrivi un indirizzo',s:'Oppure una parola da cercare',fa:chiedi});if(leggi('mandati',[]).length)R.push({t:'Togli tutti i preferiti',s:'Quelli mandati dal telefono'+(leggi('lista',[]).length?'. Il foglio Google non cambia':''),fa:function(){if(Date.now()-tuT>4000){tuT=Date.now();return di('Premi ancora OK per toglierli tutti')}tuT=0;scrivi('mandati',[]);stato();di('Preferiti tolti');disegna()}});R.push({t:'Scollega i telefoni',s:'Cambia il QR: chi l\u2019ha inquadrato prima non manda pi\u00f9 niente',fa:function(){if(Date.now()-scT>4000){scT=Date.now();return di('Premi ancora OK per cambiare il QR')}scT=0;try{localStorage.removeItem('siti.chiave')}catch(e){}collega();di('QR nuovo. Inquadralo di nuovo dal telefono')}});return R}
function disegna(){var i,x,H='',y=0,sy=0;SL=voci();si=Math.max(0,Math.min(si,SL.length-1));for(i=0;i<SL.length;i++){x=SL[i];if(x.g){H+='<h2>'+x.g+'</h2>';y+=i?92:62}if(i===si)sy=y;H+='<div class="sr'+(i===si?' f':'')+'"><b>'+esc(x.t)+'</b><span>'+esc(x.s)+'</span></div>';y+=112}
 $('sm').innerHTML=H;$('sm').style.top=-Math.max(0,Math.min(sy-300,y-812))+'px';$('st').className=errore?'no':'';$('st').innerHTML=esc(errore||(leggi('fonte','')?'Foglio collegato':''));$('giu').innerHTML=SL[si].x?'Tieni premuto OK per toglierlo dalla lista':'OK: apri. Indietro: esci'}
function togli(u){scrivi('mandati',leggi('mandati',[]).filter(function(y){return y.u!==u}));disegna();di('Tolto dalla lista')}
function chiedi(){modo='scrivi';$('toast').style.display='none';$('scr').style.display='block';$('in').value='';$('in').focus()}
function chiudiScrivi(si){var t=$('in').value,u;if(modo!=='scrivi')return;modo='lista';$('in').blur();$('scr').style.display='none';if(!si||!/\S/.test(t))return;u=indirizzo(t);apri({n:t,u:u||'https://www.google.com/search?q='+encodeURIComponent(t)})}

/* ---- aprire ---- */
function apri(y){if(/\.(m3u8|mp4|mov)([?#]|$)/i.test(y.u))return film(y);var T=window.tizen,VISTA='http://tizen.org/appcontrol/operation/view';di('Apro '+y.n+'\u2026');
 function male(e){di('Il browser della TV non si apre'+(e&&e.name?' ('+e.name+')':''),9000)}
 // come nell'esempio ufficiale di Samsung per queste TV; se non basta, nei due modi generici di Tizen
 var prove=[function(m){var d=new T.ApplicationControlData('url',[y.u]);T.application.launchAppControl(new T.ApplicationControl(null,y.u,null,null,[d]),'org.tizen.browser',function(){},m,null)},function(m){T.application.launchAppControl(new T.ApplicationControl(VISTA,y.u),'org.tizen.browser',function(){},m,null)},function(m){T.application.launchAppControl(new T.ApplicationControl(VISTA,y.u),null,function(){},m,null)}];
 (function una(e){var p=prove.shift();if(!p)return male(e);try{p(una)}catch(x){una(x)}})()}
function film(y){var v=$('vi');modo='film';v.style.display='block';v.src=y.u;v.play();di(y.n);v.onerror=function(){if(modo==='film'){chiudiFilm();di('Questo video non si apre')}};v.onended=chiudiFilm}
function chiudiFilm(){var v=$('vi');modo='lista';v.onerror=v.onended=null;v.pause();v.removeAttribute('src');v.load();v.style.display='none'}

/* ---- il telefono ---- */
function manda(o){o.i=Cifra.esa(Cifra.caso(8));o.d=Date.now();var b=Cifra.chiudi(cifra,'telefono',JSON.stringify(o));fili.forEach(function(f){f.pubblica(canale+'/f',b)})}
function stato(){manda({c:'stato',app:'Siti',foglio:!!leggi('fonte',''),siti:leggi('lista',[]),aggiunti:[]})}
function arriva(b){var m,u,l,eta;try{m=JSON.parse(Cifra.apri(cifra,'tv',b))}catch(e){return}eta=Math.abs(Date.now()-m.d);if(!m.i||visti.indexOf(m.i)>=0||eta>(m.c==='sito'?2592e5:9e5))return;visti.push(m.i);visti=visti.slice(-60);scrivi('visti',visti);
 if(m.c==='ciao')return stato();
 if(m.c==='lista'){u=m.u?indirizzo(m.u):'';if(m.u&&!u)return;scrivi('fonte',u);scrivi('lista',[]);return rileggi(function(e){manda({c:'lista',errore:e,quanti:leggi('lista',[]).length});stato()})}
 if(m.c==='sito'){u=indirizzo(m.u||'');if(!u)return;l=leggi('mandati',[]).filter(function(y){return y.u!==u});l.unshift({n:pulito(m.n||'')||sede(u),u:u,da:pulito(m.da||''),d:Date.now()});scrivi('mandati',l.slice(0,12));manda({c:'arrivato',id:m.i});if(modo==='lista')si=0;disegna();di((l[0].da?l[0].da+' ti manda ':'Ti hanno mandato ')+l[0].n+(modo==='lista'?'. Premi OK per aprirlo':''),15000)}}
function collega(){var k=leggi('chiave',''),b,q,c,g,x,y,n;if(!k){b=Cifra.caso(16);k=btoa(String.fromCharCode.apply(null,Array.prototype.slice.call(b))).replace(/\+/g,'-').replace(/\//g,'_').replace(/=/g,'');scrivi('chiave',k)}
 fili.forEach(function(f){f.chiudi()});canale='tvi/'+Cifra.esa(Cifra.sha(Cifra.testo('canale'+k))).slice(0,32);cifra=Cifra.sha(Cifra.testo('cifra'+k));fili=SMISTA.map(function(s){return Filo(s,canale,arriva,stato)});
 q=qrcodegen.QrCode.encodeText(PAGINA+'#'+k,qrcodegen.QrCode.Ecc.MEDIUM);n=q.size+8;c=document.createElement('canvas');c.width=c.height=n*10;g=c.getContext('2d');g.fillStyle='#fff';g.fillRect(0,0,n*10,n*10);g.fillStyle='#000';for(y=0;y<q.size;y++)for(x=0;x<q.size;x++)if(q.getModule(x,y))g.fillRect((x+4)*10,(y+4)*10,10,10);$('sqr').innerHTML='';$('sqr').appendChild(c)}

/* ---- telecomando ---- */
var okT=0,giu=false,lungo=false;
document.addEventListener('keydown',function(e){var k=e.keyCode;
 if(modo==='scrivi'){if(k===65376||k===13){chiudiScrivi(true);giu=false;lungo=true}else if(k===65385||k===10009||k===27)chiudiScrivi(false);return}
 if(modo==='film'){if(k===10009||k===27||k===413)chiudiFilm();else if(k===13||k===415||k===19){var v=$('vi');if(v.paused)v.play();else v.pause()}e.preventDefault();return}
 if(k===13){if(!giu){giu=true;lungo=false;okT=setTimeout(function(){lungo=true;var x=SL[si];if(x&&x.x)togli(x.u)},900)}}
 else if(k===38||k===40){si=(si+(k===38?-1:1)+SL.length)%SL.length;disegna()}
 else if(k===10009||k===27){try{tizen.application.getCurrentApplication().exit()}catch(x){}}else return;e.preventDefault()});
document.addEventListener('keyup',function(e){if(e.keyCode!==13)return;clearTimeout(okT);if(giu&&!lungo&&modo==='lista'&&SL[si])SL[si].fa();giu=false});
$('in').onblur=function(){setTimeout(function(){chiudiScrivi(false)},300)};
['MediaPlay','MediaPause','MediaPlayPause','MediaStop'].forEach(function(t){try{tizen.tvinputdevice.registerKey(t)}catch(e){}});
disegna();collega();rileggi();function torna(){if(!document.hidden&&!document.webkitHidden)rileggi()}document.addEventListener('visibilitychange',torna);document.addEventListener('webkitvisibilitychange',torna);
window.Prova={lista:lista,dati:dati,indirizzo:indirizzo};
})();
