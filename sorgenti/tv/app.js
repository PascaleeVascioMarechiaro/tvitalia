(function(){'use strict';
var FREE='https://raw.githubusercontent.com/Free-TV/IPTV/master/playlists/playlist_italy.m3u8',ORG='https://raw.githubusercontent.com/iptv-org/iptv/master/streams/it.m3u',
 EPG=['https://epgshare01.online/epgshare01/epg_ripper_IT1.xml.gz','https://iptv-epg.org/files/epg-it.xml.gz'];
var NOHOST=/^(\d+\.\d+\.\d+\.\d+(:\d+)?$|d3k8wzt41aflvx\.|.*omxx\.net|team-tv\.co|.*cdn-redge\.media|.*netplus\.ch|.*ranapkz|tinyurl\.)/i;
var PAY=/^(sky(?! ?tg ?24)|dazn|zona dazn|primafila|nick|comedy central|cartoon network|dea ?(kids|junior)|boomerang|mtv|history|inter tv|milan tv|lazio style|caccia|pesca|disney|eurosport|gambero|classica|warner|fox)/i;
var BRAND=/^(rai |mediaset|canale 5|italia [12]( |$)|rete 4|la ?7|la ?5|tv8|cielo|nove|dmax|real time|giallo|discovery|hgtv|food network|k2|frisbee|boing|cartoonito|iris|focus|top ?crime|cine ?34|20 |27 |tgcom|r101|radio monte|italiana|supertennis|sportitalia)/i;
var GRUPPI=['Tutti','Preferiti','Nazionali','Locali','Rai','Mediaset','Notizie','Bambini','Sport','Musica','Mondo','Radio'],RIGHE=8,GRIGHE=10;
function $(i){return document.getElementById(i)}
function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,function(c){return'&#'+c.charCodeAt(0)+';'})}
function load(k,d){try{var x=JSON.parse(localStorage.getItem('tvi.'+k));return x==null?d:x}catch(e){return d}}
function save(k,x){try{localStorage.setItem('tvi.'+k,JSON.stringify(x))}catch(e){}}
function key(s){return s.split('@')[0].toLowerCase().replace(/\.(it|va|sm)$/,'').replace(/[^a-z0-9]/g,'').replace(/hd$/,'')}
/* ora italiana sempre, anche se l'apparecchio ha il fuso sbagliato: ora legale dall'ultima domenica di marzo all'ultima di ottobre, all'una UTC */
function legale(a,m){var d=new Date(Date.UTC(a,m,31,1));return d.getTime()-d.getUTCDay()*864e5}
function ita(t){var a=new Date(t).getUTCFullYear();return new Date(t+(t>=legale(a,2)&&t<legale(a,9)?72e5:36e5))}
function alleOre(t,g,o,m){var d=ita(t),x=new Date(Date.UTC(d.getUTCFullYear(),d.getUTCMonth(),d.getUTCDate()+g));return daOra(x.getUTCFullYear(),x.getUTCMonth(),x.getUTCDate(),o,m)}
function hm(t){var d=ita(t);return('0'+d.getUTCHours()).slice(-2)+':'+('0'+d.getUTCMinutes()).slice(-2)}
function show(id,on){$(id).style.display=on?'block':'none'}
function trim(s){return s.replace(/^\s+|\s+$/g,'')}
var C=[],epg={},fav=load('fav',{}),dead=load('deadV',0)<35?{}:load('dead',{}),cur=null,prima=null,raw=load('raw',null)||window.SEME;

function get(u,ms,cb){var x=new XMLHttpRequest(),done=false;function f(e,t){if(done)return;done=true;clearTimeout(tm);cb(e,t,x)}
 var tm=setTimeout(function(){f('tempo scaduto');try{x.abort()}catch(e){}},ms);
 x.onreadystatechange=function(){if(x.readyState===4){if(x.status>=200&&x.status<300)f(null,x.responseText);else f('HTTP '+x.status)}};
 try{x.open('GET',u,true);x.send()}catch(e){f(String(e))}}

/* la Rai sceglie il flusso in base a chi lo chiede: niente finto user agent, la TV si presenta come Smart TV */
function rai(u){u=u.replace(/&forceUserAgent=[^&]*/i,'');return /output=\d+/.test(u)?u.replace(/output=\d+/,'output=64'):u+'&output=64'}

/* ---- canali ---- */
function parse(t){var o=[],e=null,L=t.split(/\r?\n/),i,l;
 function a(n){var m=new RegExp(n+'="([^"]*)"').exec(e);return m?m[1]:''}
 for(i=0;i<L.length;i++){l=trim(L[i]);if(l.indexOf('#EXTINF')===0)e=l;else if(l&&l.charAt(0)!=='#'&&e){
  var r=e.slice(e.lastIndexOf(',')+1),geo=/\u24bc|Geo/.test(r);
  o.push({name:trim(r.replace(/[\u24bc\u24c8\u24ce\u24ce\u24c9]/g,'').replace(/\(\d+p\)|\[[^\]]*\]|\(Geo\)/g,'').replace(/\s+/g,' ')),id:a('tvg-id'),num:+a('tvg-chno')||0,geo:geo,url:l});e=null}}
 return o}
function host(u){var m=/^https?:\/\/([^\/?#]+)/i.exec(u);return m?m[1]:''}
function okUrl(u){var h=host(u);return h&&!NOHOST.test(h)&&(/\.m3u/i.test(u)||/%2Em3u8/i.test(u)||/\.rai\.it$/i.test(h))}
function naz(c){return((c.num>0&&c.num<10)||(c.num>19&&c.num<71))&&!/^peer/i.test(c.name)}
function gruppo(c){var n=c.name;if(/^rai /i.test(n))return'Rai';
 if(/^(rete 4|canale 5|italia [12]$|20 |27 |la ?5|iris|cine ?34|focus|top crime|mediaset|tgcom|boing|cartoonito|r101|radio 105|virgin|radio montecarlo)/i.test(n))return'Mediaset';return naz(c)?'Nazionali':'Locali'}
/* indirizzi presi dai siti delle emittenti, da provare per primi */
var PIU={ottochannel:'https://load-balancer.azotosolutions.com/cdnedge/smil:live.smil/playlist.m3u8'};
function build(a,b){var m={},by={},o=[],i;
 function add(x){if(!okUrl(x.url)||PAY.test(x.name))return;var nk=key(x.name),ik=x.id?key(x.id):nk,c=m['k'+ik]||by['k'+nk]||by['k'+ik],j;
  if(!c){c={k:ik,nk:nk,name:x.name,num:x.num,s:[]};c.c=(window.CAT[ik]||window.CAT[nk]||'');m['k'+ik]=c;o.push(c)}
  by['k'+nk]=c;by['k'+ik]=c;for(j=0;j<c.s.length;j++)if(c.s[j].url===x.url)return;c.s.push({url:x.url,geo:x.geo})}
 for(i=0;i<a.length;i++)add(a[i]);for(i=0;i<b.length;i++)if(!BRAND.test(b[i].name+' '))add(b[i]);
 for(i=0;i<o.length;i++){o[i].g=gruppo(o[i]);if(PIU[o[i].nk])o[i].s.unshift({url:PIU[o[i].nk],geo:false})}
 return o.sort(function(p,q){return(naz(q)?1:0)-(naz(p)?1:0)||(p.num||9999)-(q.num||9999)||(p.name.toLowerCase()<q.name.toLowerCase()?-1:1)})}
/* radio: solo ascolto, in fondo alle categorie; l'elenco sta in radio.json */
var RA=(function(r){var o=[],i;for(i=0;i<r.length;i++)o.push({k:'r'+r[i][0].toLowerCase().replace(/[^a-z0-9]/g,''),nk:/^rtl 102|^radiofreccia$/i.test(r[i][0])?key(r[i][0]):'',name:r[i][0],num:0,g:'Radio',c:'',r:1,s:r[i].slice(1).map(function(u){return{url:u}})});return o})(/*@RADIO@*/[]);
function trova(k){var i;for(i=0;i<RA.length;i++)if(RA[i].k===k)return RA[i];for(i=0;i<C.length;i++)if(C[i].k===k)return C[i];for(i=0;i<W.length;i++)if(W[i].k===k)return W[i];return null}
function applica(){C=build(parse(raw[0]),parse(raw[1]));if(cur)cur=trova(cur.k)||cur;if(aperto==='pan')disegna()}
var listeT=0;function aggiorna(cb){listeT=Date.now();var n=2,t=[raw[0],raw[1]];function f(i){return function(e,x){if(!e&&x.indexOf('#EXTINF')>=0)t[i]=x;
  if(!--n){var ch=t[0]!==raw[0]||t[1]!==raw[1];if(ch){raw=t;save('raw',raw);applica()}if(cb)cb(ch)}}}
 get(FREE,15000,f(0));get(ORG,15000,f(1))}
/* fino alla 34 il box segnava fermi anche i canali buoni: quell'elenco si butta una volta */
if(load('deadV',0)<35){save('dead',dead);save('deadV',35)}
function morto(c){var d=dead[c.k];return !!d&&Date.now()-d<3*36e5}
function spento(c){return morto(c)&&!naz(c)&&!fav[c.k]}
/* ---- canali dal mondo: elenco curato di canali gratuiti, diviso per paese ---- */
var MONDO='https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8',PAESI={'Albania':'Albania','Andorra':'Andorra','Argentina':'Argentina','Armenia':'Armenia','Australia':'Australia','Austria':'Austria','Azerbaijan':'Azerbaigian','Belarus':'Bielorussia','Belgium':'Belgio','Bosnia and Herzegovina':'Bosnia ed Erzegovina','Brazil':'Brasile','Bulgaria':'Bulgaria','Canada':'Canada','Chad':'Ciad','Chile':'Cile','China':'Cina','Costa Rica':'Costa Rica','Croatia':'Croazia','Cyprus':'Cipro','Czech Republic':'Repubblica Ceca','Denmark':'Danimarca','Dominican Republic':'Repubblica Dominicana','Egypt':'Egitto','Estonia':'Estonia','Faroe Islands':'Isole Faroe','Finland':'Finlandia','France':'Francia','Georgia':'Georgia','Germany':'Germania','Greece':'Grecia','Greenland':'Groenlandia','Hong Kong':'Hong Kong','Hungary':'Ungheria','Iceland':'Islanda','India':'India','Indonesia':'Indonesia','Iran':'Iran','Iraq':'Iraq','Ireland':'Irlanda','Israel':'Israele','日本 / Japan':'Giappone','Japan':'Giappone','Kazakhstan':'Kazakistan','Kenya':'Kenya','Korea':'Corea del Sud','North Korea':'Corea del Nord','Kosovo':'Kosovo','Latvia':'Lettonia','Lebanon':'Libano','Lithuania':'Lituania','Luxembourg':'Lussemburgo','Macau':'Macao','Malta':'Malta','Mexico':'Messico','Moldova':'Moldavia','Monaco':'Monaco','Mongolia':'Mongolia','Montenegro':'Montenegro','Netherlands':'Paesi Bassi','Nigeria':'Nigeria','North Macedonia':'Macedonia del Nord','Norway':'Norvegia','Paraguay':'Paraguay','Peru':'Perù','Poland':'Polonia','Portugal':'Portogallo','Qatar':'Qatar','Romania':'Romania','Russia':'Russia','San Marino':'San Marino','Saudi Arabia':'Arabia Saudita','Serbia':'Serbia','Slovakia':'Slovacchia','Slovenia':'Slovenia','Somalia':'Somalia','Spain':'Spagna','Sweden':'Svezia','Switzerland':'Svizzera','Taiwan':'Taiwan','Trinidad':'Trinidad e Tobago','Turkey':'Turchia','Turkmenistan':'Turkmenistan','UK':'Regno Unito','USA':'Stati Uniti','Ukraine':'Ucraina','United Arab Emirates':'Emirati Arabi Uniti','Venezuela':'Venezuela','Business':'~Economia','News':'~Notizie dal mondo','News (AR)':'~Notizie in arabo','News (ES)':'~Notizie in spagnolo','Weather':'~Meteo','Documentaries (EN)':'~Documentari in inglese','Documentaries (AR)':'~Documentari in arabo','Music (EN)':'~Musica'},W=[],paese='',mondoT=0,mondoIn=false;
function codice(t){var h=5381,i;for(i=0;i<t.length;i++)h=(h*33^t.charCodeAt(i))>>>0;return h.toString(36)}
function leggiMondo(t){var L=t.split(/\r?\n/),o=[],i,l,e=null,m,p;for(i=0;i<L.length;i++){l=trim(L[i]);if(l.indexOf('#EXTINF')===0)e=l;else if(l&&l.charAt(0)!=='#'&&e){m=/group-title="([^"]*)"/.exec(e);p=m?m[1]:'';
  if(p&&!/italy|^vod/i.test(p)&&okUrl(l)){var r=e.slice(e.lastIndexOf(',')+1);o.push([trim(r.replace(/[\u24bc\u24c8\u24ce\u24c9]/g,'').replace(/\(\d+p\)|\[[^\]]*\]/g,'').replace(/\s+/g,' ')),PAESI[p]||p,l,/\u24bc/.test(r)?1:0])}e=null}}return o}
function faiMondo(D){var by={},o=[],i,x,k,c;for(i=0;i<D.length;i++){x=D[i];k='w'+codice(x[1]+'|'+x[0]);c=by[k];if(!c){c=by[k]={k:k,nk:'',name:x[0],num:0,g:'Mondo',c:'',p:x[1],s:[]};o.push(c)}c.s.push({url:x[2],geo:!!x[3]})}W=o}
function mondo(cb){if(mondoIn)return;mondoIn=true;get(MONDO,30000,function(e,t){mondoIn=false;var D=e?[]:leggiMondo(t);if(D.length>100){mondoT=Date.now();save('mondo',{t:mondoT,d:D});faiMondo(D)}if(cb)cb();if(aperto==='pan'&&GRUPPI[gi]==='Mondo')disegna()})}
(function(){var x=load('mondo',null);if(x&&x.d){mondoT=x.t;faiMondo(x.d)}})();
/* locali: la zona di ogni emittente sta in zone.json, "Regione/Provincia". Avellino ha la sua voce in cima */
var ZO=/*@ZONE@*/{},ZK={},CASA_Z='Campania/Avellino';(function(){var z,i;for(z in ZO)for(i=0;i<ZO[z].length;i++)ZK[ZO[z][i]]=z})();
function zona(c){return ZK[c.nk]||ZK[c.k]||''}
function nomeP(p){return p==='z:-'?'Altre emittenti':p==='z:+'?CASA_Z.split('/')[1]+' e provincia':p.replace(/^z:/,'').replace('~','')}
function locali(){var o=[],i;for(i=0;i<C.length;i++)if(C[i].g==='Locali'&&!(spento(C[i])&&C[i]!==cur))o.push(C[i]);return o}
function inZona(c,p){var z=zona(c);return p==='z:-'?!z:p==='z:+'?z===CASA_Z:z.split('/')[0]===p.slice(2)}
function diZona(p){var o=locali().filter(function(c){return inZona(c,p)}),m=function(c){var z=zona(c);return z===CASA_Z?' ':z.split('/')[1]||'~'},i;for(i=0;i<o.length;i++)o[i].zi=i;return o.sort(function(a,b){var x=m(a),y=m(b);return x<y?-1:x>y?1:a.zi-b.zi})}
function regioni(){var n={},l=locali(),o=[],i,r;for(i=0;i<l.length;i++){r=zona(l[i]).split('/')[0]||'-';n[r]=(n[r]||0)+1;if(zona(l[i])===CASA_Z)n['+']=(n['+']||0)+1}for(r in n)o.push({k:'p:z:'+r,name:nomeP('z:'+r),paese:'z:'+r,n:n[r],num:0,s:[]});
 function v(x){return x.paese==='z:+'?' ':x.paese==='z:-'?'~':x.paese}return o.sort(function(a,b){return v(a)<v(b)?-1:1})}
function dentro(){return !!paese&&/^(Mondo|Locali)$/.test(GRUPPI[gi])}
/* seconda riga dell'elenco: nelle locali anche la provincia */
function sotto(c,o,p){var z=GRUPPI[gi]==='Locali'&&zona(c),q=z?z.split('/')[1]||z.split('/')[0]:'';return o<0?q?esc(q):c.r?'Radio':'In diretta':(q?esc(q)+': ':'')+esc(p[o].t)}
function paesi(){var n={},o=[],i,p;for(i=0;i<W.length;i++)n[W[i].p]=(n[W[i].p]||0)+1;for(p in n)o.push({k:'p:'+p,name:nomeP(p),paese:p,n:n[p],num:0,s:[]});return o.sort(function(a,b){return a.paese<b.paese?-1:1})}
function diPaese(p){var o=[],i;for(i=0;i<W.length;i++)if(W[i].p===p&&!(morto(W[i])&&W[i]!==cur))o.push(W[i]);return o.sort(function(a,b){return(a.s[0].geo?1:0)-(b.s[0].geo?1:0)})}
function lista(f){var o=[],i,c;if(f==='Radio')return RA.slice();if(f==='Mondo')return paese?diPaese(paese):paesi();if(f==='Locali')return paese?diZona(paese):regioni();if(f==='Preferiti'){for(i=0;i<W.length;i++)if(fav[W[i].k])o.push(W[i]);for(i=0;i<RA.length;i++)if(fav[RA[i].k])o.push(RA[i])}o.reverse();for(i=C.length-1;i>=0;i--){c=C[i];if(spento(c)&&c!==cur)continue;
  if(f==='Tutti'||(f==='Preferiti'&&fav[c.k])||(f==='Nazionali'&&c.g!=='Locali')||c.g===f||
   (f==='Notizie'&&c.c.indexOf('n')>=0)||(f==='Bambini'&&c.c.indexOf('k')>=0)||(f==='Sport'&&c.c.indexOf('s')>=0)||(f==='Musica'&&c.c.indexOf('m')>=0))o.push(c)}return o.reverse()}


/* ---- controllo in sottofondo: lista, sotto-lista e, per i nazionali, un pezzo di video ---- */
var vivo=load('vivo',{}),ckT=0,ckOn=false;
function assoluto(u,b){if(/^https?:/i.test(u))return u;if(u.charAt(0)==='/')return b.replace(/^(https?:\/\/[^\/]+).*/i,'$1')+u;return b.replace(/[?#].*$/,'').replace(/[^\/]*$/,'')+u}
function primaRiga(t,ultima){var L=String(t).split(/\r?\n/),i,o='';for(i=0;i<L.length;i++)if(trim(L[i])&&L[i].charAt(0)!=='#'){o=trim(L[i]);if(!ultima)break}return o}
function pezzo(u,cb){var x=new XMLHttpRequest(),d=false;function f(r){if(d)return;d=true;clearTimeout(tm);try{x.abort()}catch(e){}cb(r)}var tm=setTimeout(function(){f(null)},8000);
 x.onreadystatechange=function(){if(x.readyState>=2&&x.status)f(x.status<400)};try{x.open('GET',u,true);x.send()}catch(e){f(null)}}
function flusso(u,serio,cb){function lista(M){get(M,8000,function(e,t){if(e)return cb(/HTTP [45]/.test(e)?false:null);if(t.indexOf('#EXTM3U')<0)return cb(false);
   if(t.indexOf('#EXT-X-STREAM-INF')<0)return serio?pezzo(assoluto(primaRiga(t,true),M),cb):cb(true);
   var V=assoluto(primaRiga(t),M);get(V,8000,function(e,t){if(e)return cb(/HTTP [45]/.test(e)?false:null);if(t.indexOf('#EXTINF')<0)return cb(false);serio?pezzo(assoluto(primaRiga(t,true),V),cb):cb(true)})})}
 if(/relinker/i.test(u))get(rai(u),8000,function(e,t){var m=/<url[^>]*type="content"[^>]*>\s*(?:<!\[CDATA\[)?\s*([^<\]\s]+)/.exec(t||'');if(!m)return cb(e?null:false);lista(m[1].replace(/&amp;/g,'&'))});else lista(u)}
function controlla(){if(ckOn||!C.length||RE.t==='niente')return;ckOn=true;ckT=Date.now();var q=[],i,n=0,vivi=1;for(i=0;i<C.length;i++)if(C[i].g!=='Locali'&&C[i]!==cur)q.push(C[i]);
 function uno(){var c=q.shift();if(!c){if(!--vivi){ckOn=false;save('dead',dead);save('vivo',vivo);if(aperto==='pan')disegna()}return}
  var j=0;(function f(){flusso(c.s[j].url,false,function(ok){if(ok===false&&++j<c.s.length)return f();
    if(ok){vivo[c.k]=Date.now();delete dead[c.k]}else if(ok===false&&!(c===cur&&motore&&$('msg').style.display!=='block')){dead[c.k]=Date.now();delete vivo[c.k]}
    if(++n%15===0){save('dead',dead);if(aperto==='pan')disegna()}setTimeout(uno,1500)})})()}
 uno()}

/* ---- guida ---- */
function prog(c){return epg[c.k]||epg[c.nk]||[]}
function ora(c,q){var p=prog(c),t=q||Date.now(),i;for(i=0;i<p.length;i++)if(p[i].s<=t&&p[i].f>t)return i;return-1}
/* La scarica la pagina, come le liste dei canali, e la legge un lavoratore a parte, a piccoli pezzi per non disturbare il video.
   L'ultima buona resta in casa: all'avvio la guida c'e' subito. Se va male riprova dopo 1, 2, 5 e poi ogni 10 minuti. */
var guidaT=0,guidaOk=false,guidaE='',guidaB=load('guidaT',0),guidaN=0,guidaQ=0,guidaR=0;
(function(){var g=load('guida',null),k,i,n=Date.now(),o;if(!g)return;for(k in g){o=[];for(i=0;i<g[k].length;i++)if(g[k][i][1]*6e4>n)o.push({s:g[k][i][0]*6e4,f:g[k][i][1]*6e4,t:g[k][i][2],d:'',e:'',c:g[k][i][3]||''});if(o.length)epg[k]=o}})();
function guidaSalva(N){var o={},k,i,p,n=Date.now(),t;for(k in N){t=[];for(i=0;i<N[k].length;i++){p=N[k][i];if(p.f>n&&p.s<n+30*36e5)t.push([Math.round(p.s/6e4),Math.round(p.f/6e4),p.t.slice(0,60),p.c||0])}if(t.length)o[k]=t}
 t=JSON.stringify(o);if(t.length<9e5)try{localStorage.setItem('tvi.guida',t)}catch(e){try{localStorage.removeItem('tvi.guida')}catch(e2){}}guidaB=n;save('guidaT',n)}
function binario(u,cb){var x=new XMLHttpRequest(),d=false,tm=setTimeout(function(){f('tempo scaduto');try{x.abort()}catch(e){}},9e4);function f(e,b){if(d)return;d=true;clearTimeout(tm);cb(e,b)}
 x.onreadystatechange=function(){if(x.readyState!==4)return;var b=x.response;if(x.status!==200||!b||b.byteLength<1000)return f('HTTP '+(b&&b.byteLength>2&&x.status===200?String.fromCharCode.apply(null,new Uint8Array(b,0,3)):x.status));f(null,b)};
 try{x.open('GET',u,true);x.responseType='arraybuffer';x.send()}catch(e){f(String(e))}}
function guida(){if(guidaQ&&Date.now()-guidaT<4*6e4)return;guidaQ=1;guidaT=Date.now();clearTimeout(guidaR);var want={},N={},i,n=0,w=null,testo=$('gw').textContent,tw=0,E=[],giro=++guidaN;for(i=0;i<C.length;i++){want[C[i].k]=1;want[C[i].nk]=1}
 function crea(){try{return new Worker((window.URL||window.webkitURL).createObjectURL(new Blob([testo],{type:'text/javascript'})))}catch(e){try{return new Worker('guida-worker.js')}catch(e2){return null}}}
 function mostra(){if(aperto==='pan')disegna();if(aperto==='bar')barra();if(aperto==='guida')disGuida()}
 function arriva(g){for(var k in g){N[k]=unisci(N[k],g[k]);epg[k]=N[k]}mostra()}
 /* se il lavoratore non parte la legge la pagina stessa, sempre a pezzetti */
 function inCasa(b,cb){try{(new Function(testo+';return leggi'))()(b,want,function(g){cb(null,g)},function(e){cb(e)})}catch(e){cb(String(e&&e.message||e))}}
 function leggila(b,cb){var fatto=false;function f(e,g){if(fatto)return;fatto=true;clearTimeout(tw);cb(e,g)}
  if(!w)w=crea();if(!w)return inCasa(b,f);
  w.onmessage=function(ev){var d=ev.data;if(d.vivo){clearTimeout(tw);tw=setTimeout(function(){f('lettura troppo lunga')},6e5);return}if(d.epg)f(null,d.epg);else f(d.err||'lettura')};
  w.onerror=function(){try{w.terminate()}catch(e){}w=null;if(!fatto)inCasa(b,f)};tw=setTimeout(function(){w&&w.onerror()},15000);
  w.postMessage({buf:b,want:want})}
 function fine(){var k,c=0;guidaQ=0;try{w&&w.terminate()}catch(e){}for(k in N)c++;if(c){guidaOk=true;guidaE='';guidaN=0;guidaSalva(N);ufT={};corregge(aperto==='pan'||aperto==='guida'?C:cur?[cur]:[],0);return}
  guidaOk=true;guidaE=E.join(', ');nota('guida: '+guidaE);guidaR=setTimeout(guida,[6e4,12e4,3e5][giro-1]||6e5)}
 (function una(){if(n>=EPG.length)return fine();var q=n++;binario(EPG[q],function(e,b){if(e){E.push('fonte '+(q+1)+': '+e);return una()}leggila(b,function(e,g){if(e)E.push('fonte '+(q+1)+': '+e);else arriva(g);una()})})})()}
function daOra(a,m,g,o,n){var x=Date.UTC(a,m,g,o,n)-36e5;return ita(x).getUTCHours()===o?x:x-36e5}
/* ---- correzioni ufficiali: le guide generali riportano il palinsesto previsto. Mediaset dice che cosa va in onda davvero adesso e dopo, la Rai il palinsesto aggiornato di oggi ---- */
var MS=[[/^canale 5/i,'C5'],[/^italia 1/i,'I1'],[/^rete 4/i,'R4'],[/^(mediaset )?20( |$)/i,'LB'],[/^la ?5/i,'KA'],[/^(mediaset )?italia 2/i,'I2'],[/^iris/i,'KI'],[/extra/i,'KQ'],[/^cartoonito/i,'LA'],[/^(mediaset )?27( |$)|twentyseven/i,'TS'],[/^top ?crime/i,'LT'],[/^focus/i,'FU'],[/^tgcom/i,'KF'],[/^cine ?34/i,'B6'],[/^boing( |$)/i,'KB']];
function ufficiale(c,rai,mds){var i,m,d;if(mds)for(i=0;i<MS.length;i++)if(MS[i][0].test(c.name))return'https://static3.mediasetplay.mediaset.it/apigw/nownext/'+MS[i][1]+'.json';
 if(rai&&(m=/^rai (1|2|3|4|5|movie|premium|news ?24|sport|storia)( |\+|$)/i.exec(c.name))){d=ita(Date.now());return'https://www.raiplay.it/palinsesto/app/rai-'+m[1].toLowerCase().replace(/news ?24/,'news-24')+'/'+('0'+d.getUTCDate()).slice(-2)+'-'+('0'+(d.getUTCMonth()+1)).slice(-2)+'-'+d.getUTCFullYear()+'.json'}return''}
function leggiUff(t){var d=JSON.parse(t),o=[],i,l,x,h,z,r=d.response,E=d.events||[];
 if(r)for(i=0;i<2;i++){l=r[i?'nextListing':'currentListing'];if(l&&l.startTime&&l.endTime>l.startTime&&!(i&&o[0]&&l.startTime<o[0].f-6e4))o.push({s:l.startTime,f:l.endTime,t:String(l['mediasetlisting$epgTitle']||(l.program||{}).title||'Programma').replace(/ - prima ?tv$/i,''),d:String(l.description||'').slice(0,230),e:'',c:''})}
 for(i=0;i<E.length;i++){l=E[i];x=String(l.date).split('/');h=String(l.hour).split(':');z=String(l.duration).split(':');if(x.length!==3||h.length<2||z.length!==3)continue;h=daOra(+x[2],x[1]-1,+x[0],+h[0],+h[1]);if(o.length&&h<=o[o.length-1].s)continue;
  o.push({s:h,f:h+(z[0]*3600+z[1]*60+ +z[2])*1000,t:String(l.name||'Programma').replace(/ - Puntata del .*$/,'').replace(/\s+/g,' '),d:String(l.description||'').slice(0,230),e:String(l.episode_title||'').replace(/^Puntata del .*$/,'').slice(0,70),c:''})}
 for(i=0;i<o.length-1;i++)if(o[i].f>o[i+1].s||o[i+1].s-o[i].f<9e5)o[i].f=o[i+1].s;return o}
/* mette i programmi ufficiali al posto di quelli previsti nelle stesse ore */
function innesta(p,o){if(!o.length)return p;var a=o[0].s,b=o[o.length-1].f,r=[],i,j,x,n=function(s){return s.toLowerCase().replace(/[^a-z0-9]/g,'')},copia=function(x,s,f){return{s:s,f:f,t:x.t,st:x.st,d:x.d,e:x.e,c:x.c,im:x.im,ep:x.ep,y:x.y}};
 for(i=0;i<p.length;i++){x=p[i];if(x.f<=a||x.s>=b)r.push(x);else{if(x.s<a-3e5)r.push(copia(x,x.s,a));if(x.f>b+3e5&&n(x.t)!==n(o[o.length-1].t))r.push(copia(x,b,x.f))}}
 for(j=0;j<o.length;j++){for(i=0;i<p.length;i++)if(p[i].f>o[j].s&&p[i].s<o[j].f&&n(p[i].t)===n(o[j].t)){x=copia(p[i],o[j].s,o[j].f);if(!x.d)x.d=o[j].d;o[j]=x;break}r.push(o[j])}
 return r.sort(function(x,y){return x.s-y.s})}
/* ---- radio: il palinsesto lo prende dalla Rai o dal sito dell'emittente, solo quando serve ---- */
var RP=[[/^radio 105/i,'https://www.105.net/palinsesto/','m'],[/^virgin/i,'https://www.virginradio.it/palinsesto/','m'],[/^radio monte/i,'https://www.radiomontecarlo.net/palinsesto/','m'],[/^r101/i,'https://www.r101.it/palinsesto/','m'],
 [/^radio subasio/i,'https://www.radiosubasio.it/palinsesto/','s'],[/^rds/i,'https://www.rds.it/palinsesto','d'],[/^radio deejay/i,'https://www.deejay.it/palinsesto/','g'],[/^radio capital/i,'https://www.capital.it/palinsesto/','g'],[/^m2o/i,'https://www.m2o.it/palinsesto/','w'],
 [/^rai radio 1$/i,'rai-radio-1','r'],[/^rai radio 2$/i,'rai-radio-2','r'],[/^rai radio 3$/i,'rai-radio-3','r'],[/^rai isoradio/i,'rai-isoradio','r'],[/^rai radio 3 classica/i,'rai-radio-3-classica','r'],[/^rai tutta italiana/i,'rai-radio-tutta-italiana','r']],
 GR7=['domenica','luned','marted','mercoled','gioved','venerd','sabato'];
function due(n){return('0'+n).slice(-2)}
function radioDi(n){for(var i=0;i<RP.length;i++)if(RP[i][0].test(n))return RP[i];return null}
function radioUrl(n){var r=radioDi(n),d=ita(Date.now()),g=GR7[d.getUTCDay()];if(!r)return'';if(r[2]==='r')return'https://www.raiplaysound.it/palinsesto/app/'+r[1]+'/'+due(d.getUTCDate())+'-'+due(d.getUTCMonth()+1)+'-'+d.getUTCFullYear()+'.json';return r[2]==='g'?r[1]+g+(/d$/.test(g)?'i':'')+'/':r[1]}
function pulisci(s){return String(s||'').replace(/<[^>]*>/g,' ').replace(/&#(\d+);/g,function(m,n){return String.fromCharCode(+n)}).replace(/&amp;/g,'&').replace(/&quot;/g,'"').replace(/&nbsp;/g,' ').replace(/&[lr]squo;|&apos;/g,'\u2019').replace(/&[a-z]+;/g,' ').replace(/\s+/g,' ').replace(/^ | $/g,'')}
function garbo(s){return s.length>5&&s===s.toUpperCase()?s.charAt(0)+s.slice(1).toLowerCase():s}
function leggiRadio(n,t){var r=radioDi(n),k=r[2],d=ita(Date.now()),g=GR7[d.getUTCDay()],o=[],i,j,p,x,m,a,b,h,gi=0,pr=-1,tit,chi,Y=d.getUTCFullYear(),M=d.getUTCMonth(),D=d.getUTCDate();
 if(k==='r'){o=leggiUff(t);for(i=0;i<o.length;i++)o[i].t=garbo(o[i].t.split(' | ')[0]).slice(0,60);return o}
 function tra(da,a2){var i=t.indexOf(da),j;if(i<0)return'';j=t.indexOf(a2,i+da.length);return t.slice(i,j<0?t.length:j)}
 function dentro(s,re){var m=re.exec(s);return m?pulisci(m[1]):''}
 if(k==='m')p=tra('id="content-'+g,'id="content-').split(/<span[^>]*>\s*(?=\d\d?:\d\d\s*-)/);
 else if(k==='s')p=tra('doz-tab-item title="'+g.charAt(0).toUpperCase()+g.slice(1),'doz-tab-item title="').split(/<span[^>]*>\s*(?=\d\d?:\d\d\s*-)/);
 else if(k==='w')p=tra('<div class="dow_'+(d.getUTCDay()||7)+'">','<div class="dow_').split(/class="kicker">\s*/);
 else if(k==='g')p=t.split(/class="start-hour">\s*/);
 else{p=t.split('palisesto-programma flex');x='data-'+Y+'-'+due(M+1)+'-'+due(D);for(i=1,j=[''];i<p.length;i++)if(p[i].slice(0,80).indexOf(x)>=0)j.push(p[i].replace(/^[\s\S]*?<span>\s*(?=\d\d?:\d\d)/,''));p=j}
 /* m2o elenca le ore alla rinfusa: prima il giorno, poi la notte che segue */
 if(k==='w'){for(i=1,j=[];i<p.length;i++){m=/^(\d\d?):(\d\d)/.exec(p[i]);if(!m)continue;h=+m[1]*60+ +m[2];if(h<360)h+=1440;for(a=0;a<j.length;a++)if(j[a].h===h)break;if(a===j.length)j.push({h:h,x:p[i]})}j.sort(function(a,b){return a.h-b.h});p=[''];for(i=0;i<j.length;i++)p.push(j[i].x)}
 for(i=1;i<p.length;i++){m=/^(\d\d?):(\d\d)(?:\s*-\s*(\d\d?):(\d\d))?/.exec(p[i]);if(!m)continue;x=p[i].slice(m[0].length);
  if(k==='w'){tit=pulisci(x.split('</article>')[0].replace(/^\s*<\/span>/,''));chi=''}
  else if(k==='s'){tit=dentro(x,/class="title">([\s\S]*?)<\//);chi=''}
  else if(k==='d'){tit=dentro(x,/titolo-programma[^>]*>([\s\S]*?)<\//);chi=dentro(x,/conduttori-programma[^>]*>([\s\S]*?)<\/div>/)}
  else{tit=dentro(x,/<h3[^>]*>([\s\S]*?)<\/h3>/);chi=dentro(x,k==='g'?/<h4[^>]*>([\s\S]*?)<\/h4>/:/<p(?![^>]*sottotitolo)[^>]*>([\s\S]*?)<\/p>/)}
  if(!tit){tit=chi;chi=''}if(!tit)continue;tit=garbo(tit);if(chi&&(chi===tit||tit.indexOf(chi)>=0||/partecipa|vocale|whatsapp/i.test(chi)))chi='';
  h=+m[1]*60+ +m[2];if(h<pr)gi++;pr=h;a=daOra(Y,M,D+gi,+m[1],+m[2]);b=0;if(m[3]){j=+m[3]*60+ +m[4];b=daOra(Y,M,D+gi+(j<=h?1:0),+m[3],+m[4]);if(j===1439)b+=6e4}
  if(o.length&&a<=o[o.length-1].s)continue;o.push({s:a,f:b,t:tit.slice(0,70),d:chi?'Con '+chi:'',e:'',c:''})}
 for(i=0;i<o.length;i++)if(!o[i].f||i<o.length-1&&o[i].f>o[i+1].s)o[i].f=i<o.length-1?o[i+1].s:gi?o[i].s+108e5:daOra(Y,M,D+1,0,0);
 return o}
var ufT={},ufQ=[],ufOn=false,ufD=0;
function ufIndir(c){return c.r?radioUrl(c.name):c.p||c.paese?'':ufficiale(c,c.g==='Rai',c.g==='Mediaset')}
/* sotto il nome della radio, il programma in onda */
function radioOra(){if(!cur||!cur.r)return;var i=ora(cur),p=prog(cur)[i];$('rap').innerHTML=p?esc(p.t)+'<br><span>'+(p.d&&p.d.length<70?esc(p.d)+', ':'')+'fino alle '+hm(p.f)+'</span>':''}
setInterval(function(){if(!cur||!cur.r||!motore)return;radioOra();if(ora(cur)<0&&prog(cur).length)corregge([cur],3e5)},3e4);
/* una richiesta alla volta: il canale acceso quando si apre la barra, gli altri solo se si apre l'elenco o la guida */
function corregge(L,ogni){var i,c,q=Date.now(),U=[];for(i=0;i<L.length;i++){c=L[i];if(!ufIndir(c)||q-(ufT[c.k]||0)<(c.r?ora(c)<0?3e5:72e5:ogni*(c.g==='Rai'?4:1)))continue;ufT[c.k]=q;if(L.length===1||c.r)U.push(c);else ufQ.push(c)}
 ufQ=U.concat(ufQ);
 if(ufOn||!ufQ.length)return;ufOn=true;(function una(){var c=ufQ.shift();if(!c){ufOn=false;if(aperto==='pan')disegna();if(aperto==='guida')disGuida();return}
  get(ufIndir(c),c.r?15000:9000,function(e,t){var o;if(!e)try{o=c.r?leggiRadio(c.name,t):leggiUff(t);if(o.length)epg[c.k]=innesta(prog(c),o)}catch(x){nota('guida '+c.name+': '+x)}else delete ufT[c.k];if(c===cur&&aperto==='bar')barra();if(c===cur)radioOra();if((aperto==='pan'||aperto==='guida')&&Date.now()-ufD>900){ufD=Date.now();aperto==='pan'?disegna():disGuida()}setTimeout(una,120)})})()}
/* la prima fonte ha i giorni vicini, la seconda allunga fino a una settimana */
function unisci(a,b){if(!a||!a.length)return b;var z=a[a.length-1].f,o=a.slice(),i;for(i=0;i<b.length;i++)if(b[i].s>=z-6e4)o.push(b[i]);z=Date.now()-6*36e5;while(o.length&&o[0].f<z)o.shift();return o}

/* ---- lettore: hls.js su Media Source. I lettori di serie della TV si bloccano quando l'audio e' separato dal video ---- */
var v=$('v'),h=null,run=0,si=0,tm=0,rit=0,zt=0,motore='',ultimo=0,pos=0,tentati=0,rec=0,motivo='',diario=[],sfas=load('sfas',{}),sT=0;
function nota(s){diario.push(hm(Date.now())+' '+s);if(diario.length>60)diario.shift()}
function dire(s){$('msg').innerHTML=s||'';show('msg',!!s)}
var t0v=0,passi=[],ultimoP='';function passo(s){if(s===ultimoP||(passi.length>24&&s!=='parto'&&s!=='IN ONDA'))return;ultimoP=s;passi.push((Date.now()-t0v)+'ms '+s)}
function ferma(){run++;v.onerror=null;if(diretto){diretto=false;try{v.pause();v.removeAttribute('src');v.load()}catch(e){}}show('radio',0);spostato=false;okA=okS=false;subT='';subH='';cues=[];cc={};show('sub',0);clearTimeout(tm);clearTimeout(rit);clearTimeout(zt);motore='';if(h){try{h.destroy()}catch(e){}h=null}
 try{v.pause();v.removeAttribute('src');v.load()}catch(e2){}}
function vai(c){if(!c)return;if(cur&&cur!==c)prima=cur;cur=c;prQ='auto';if(!c.r)save('last',c.k);tentati=0;t0v=Date.now();passi=[];ferma();dire('Collego '+esc(c.name)+'\u2026');if(!aperto||aperto==='bar')apriBarra();
 zt=setTimeout(function(){avvia(0)},250)}
function avvia(i){ferma();si=i;rec=0;var id=run,u=cur.s[i].url;dire('Collego '+esc(cur.name)+'\u2026');nota('apro '+cur.name+' '+host(u));
 if(/\.rai\.it/i.test(host(u))&&/relinker/i.test(u))get(rai(u),9000,function(e,t){if(id!==run)return;
  var m=/<url[^>]*type="content"[^>]*>\s*(?:<!\[CDATA\[)?\s*([^<\]\s]+)/.exec(t||'');apri(id,m?m[1].replace(/&amp;/g,'&'):u)});
 else apri(id,u)}
var diretto=false;
function parte(id){if(id!==run||!motore)return;clearTimeout(tm);if(cur.r){$('ran').innerHTML=esc(cur.name);radioOra();show('radio',1)}tentati=0;ultimo=Date.now();dire('');if(dead[cur.k]){delete dead[cur.k];save('dead',dead)}}
function apri(id,u){var finito=false;function male(p){if(finito||id!==run)return;finito=true;nota('fallito: '+p);fallito()}
 var neg=0,partito=false;motivo='';motore='hls';tm=setTimeout(function(){male('tempo')},22000);
 /* questa TV non segnala sempre "playing": guardo se il tempo del video avanza davvero */
 var ini=-1,inOnda=false;(function guarda(){if(id!==run||finito)return;var c=v.currentTime;if(c!==pos){pos=c;ultimo=Date.now()}
  if(partito&&!inOnda&&!v.paused&&v.readyState>2){if(ini<0||c<ini||c>ini+3)ini=c;else if(c>ini+0.3){inOnda=true;passo('IN ONDA');nota('in onda '+v.videoWidth+'x'+v.videoHeight);parte(id)}}
  setTimeout(guarda,350)})();
 /* le radio mp3 e aac le suona direttamente l'apparecchio; sul box servono al lettore nativo */
 if(cur.r&&!/\.m3u8/i.test(u)){if(window.NAT){if(!NAT.versione||NAT.versione()<7){motivo='Per questa radio serve l\u2019app nuova: OK, Impostazioni, App del box.';return male('lettore vecchio')}u+='#radio'}
  else{diretto=partito=true;v.onerror=function(){male('radio')};v.src=u;try{var pr=v.play();if(pr&&pr.then)pr.then(null,function(){})}catch(e){}return}}
 h=new Hls({renderTextTracksNatively:false,maxBufferLength:20,maxMaxBufferLength:30,maxBufferSize:25e6,liveBackBufferLength:8,liveSyncDurationCount:4,liveMaxLatencyDurationCount:12,testBandwidth:false,abrEwmaDefaultEstimate:Math.max(8e5,Math.min(12e6,load('banda',8e6)*.8)),
  xhrSetup:function(x){x.withCredentials=!!TVI.cred},manifestLoadingTimeOut:9000,manifestLoadingMaxRetry:1,levelLoadingMaxRetry:2,fragLoadingMaxRetry:4});
 fpsN=fpsT=0;h.on(Hls.Events.FRAG_PARSING_DATA,function(_,d){if(id===run&&d.type==='video'&&d.nb>5&&d.endDTS>d.startDTS){fpsN=d.nb;fpsT=d.endDTS-d.startDTS}});
 h.on(Hls.Events.LEVEL_SWITCHED,function(_,d){if(id!==run)return;if(frL>=0&&d.level!==frL)cambi++;frL=d.level;if(aperto==='bar')qualita()});
 h.on(Hls.Events.ERROR,function(_,d){if(id!==run)return;if(d.details==='bufferStalledError'&&partito)bloccata();nota((d.fatal?'! ':'')+d.details+(d.response?' '+d.response.code:'')+(d.frag?' '+d.frag.type+' '+String(d.frag.url).slice(0,120):''));if(d.response&&d.response.code===403&&d.frag&&++neg>1){motivo='Il server non autorizza la visione da questa app.';return male('403')}if(!d.fatal)return;
  if(d.type===Hls.ErrorTypes.MEDIA_ERROR&&rec++<2){try{h.recoverMediaError();v.play()}catch(e){male('media')}}else male(d.details)});
 function play(){if(partito||id!==run)return;partito=true;passo('parto');nota('parto da '+v.currentTime.toFixed(1)+' scorta '+scorta().toFixed(1));try{var p=v.play();if(p&&p.then)p.then(null,function(){})}catch(e){}}
 function scorta(){try{for(var i=0;i<v.buffered.length;i++)if(v.buffered.end(i)>v.currentTime&&v.buffered.start(i)<=v.currentTime+3)return v.buffered.end(i)-Math.max(v.currentTime,v.buffered.start(i))}catch(e){}return 0}
 /* parte con 3 s di scorta, oppure quando la TV dice di essere pronta da mezzo secondo, al massimo dopo 9 s */
 var pronto=0,messo=-9;(function attendi(n){if(partito||id!==run)return;
  /* con l'audio separato hls.js a volte resta all'inizio della finestra, che puo' essere di ore: si parte sempre dalla diretta */
  if(v.readyState>0&&n<60){var w=finestra();if(w&&w.z>w.t+8){if(n-messo>4){messo=n;nota('porto in diretta da '+w.t.toFixed(0)+' a '+w.z.toFixed(0));try{v.currentTime=w.z}catch(e){}}pronto=0;return setTimeout(function(){attendi(n+1)},100)}}
  pronto=v.readyState>2?pronto+1:0;if(scorta()>=3||pronto>4||n>90)return play();setTimeout(function(){attendi(n+1)},100)})(0);
 h.on(Hls.Events.MANIFEST_PARSED,function(){passo('lista');var q=quale();if(q>=0)h.loadLevel=q;else frenoVia()});h.on(Hls.Events.CUES_PARSED,function(_,d){if(id===run)suCue(d)});h.on(Hls.Events.LEVEL_LOADED,function(_,d){passo('pezzi '+d.details.fragments.length)});h.on(Hls.Events.FRAG_LOADED,function(_,d){passo('scaricato '+d.frag.type+' '+d.frag.sn+' '+Math.round((d.stats.total||0)/1024)+'KB')});
 h.on(Hls.Events.BUFFER_APPENDED,function(){passo('in memoria '+(v.buffered.length?v.buffered.start(0).toFixed(1)+'-'+v.buffered.end(0).toFixed(1):'-')+' t='+v.currentTime.toFixed(1)+' rs='+v.readyState)});
 h.on(Hls.Events.BUFFER_CREATED,function(_,d){var s=sfas[cur.k]||0;if(id!==run||!s||!d.tracks||!d.tracks.audio)return;try{d.tracks.audio.buffer.timestampOffset=s;nota('audio spostato di '+s)}catch(e){nota('spostamento audio: '+e.message)}});
 h.loadSource(u);h.attachMedia(v)}
function fallito(){var c=cur;prQ='auto';if(++tentati<c.s.length)return avvia((si+1)%c.s.length);
 ferma();var id=run,i,prec=JSON.stringify(c.s);
 if(RE.t==='niente'){dire('Aspetto la rete\u2026');rit=setTimeout(function(){if(id===run){tentati=0;avvia(0)}},10000);return}
 dead[c.k]=Date.now();save('dead',dead);
 prova(function(ok){if(ok)return;delete dead[c.k];save('dead',dead);if(id===run&&aperto!=='rete'&&Date.now()>netZitta&&RE.t!=='niente')apriNet('linea')});
 dire(esc(c.name)+' ora non risponde.<br>'+(motivo?motivo+'<br>':'')+'Riprovo da solo ogni 30 secondi.<br>Su / Gi\u00f9 per cambiare canale.');
 aggiorna(function(){if(id===run&&JSON.stringify(cur.s)!==prec){tentati=0;avvia(0)}});
 rit=setTimeout(function(){if(id===run){tentati=0;avvia(0)}},30000)}
setInterval(function(){if(motore&&cur&&$('msg').style.display!=='block'&&Date.now()-ultimo>15000){nota('fermo');prQ='auto';toast('Segnale fermo: ricollego');avvia(si)}},5000);
/* per la manutenzione dal PC */
function sposta(d){if(!cur)return;var s=Math.round(((sfas[cur.k]||0)+d)*10)/10;if(s)sfas[cur.k]=s;else delete sfas[cur.k];save('sfas',sfas);toast('Audio '+(s?(s<0?'anticipato di ':'ritardato di ')+String(Math.abs(s)).replace('.',',')+' s':'normale'));clearTimeout(sT);sT=setTimeout(function(){tentati=0;avvia(si)},1500)}
window.TVI={versione:versione,mondo:function(){return W},tracce:function(){return[tracceA(),tracceS(),livelli()]},cues:function(){return cues},passi:function(){return passi},qualita:function(){qualita();return $('qual').textContent},controllo:function(){var a=0,b=0,i;for(i=0;i<C.length;i++){if(morto(C[i]))a++;else if(vivo[C[i].k])b++}return'vivi '+b+' morti '+a+' in corso '+ckOn},morto:morto,cred:false,sposta:sposta,sfas:sfas,vai:function(n){for(var i=0;i<C.length;i++)if(C[i].name.toLowerCase()===n.toLowerCase()){chiudi();vai(C[i]);return C[i].name}return'non trovato'},hls:function(){return h},diario:function(){return diario},canali:function(){return C},epg:function(){return epg},cur:function(){return cur}};

/* ---- audio, sottotitoli e qualita' ---- */
var LING={it:'Italiano',ita:'Italiano',en:'Inglese',eng:'Inglese',de:'Tedesco',deu:'Tedesco',ger:'Tedesco',fr:'Francese',fra:'Francese',fre:'Francese',es:'Spagnolo',spa:'Spagnolo',pt:'Portoghese',por:'Portoghese',ru:'Russo',rus:'Russo',ar:'Arabo',ara:'Arabo',ro:'Rumeno',ron:'Rumeno',rum:'Rumeno',sl:'Sloveno',slv:'Sloveno',zh:'Cinese',zho:'Cinese',ja:'Giapponese',jpn:'Giapponese',el:'Greco',pl:'Polacco',uk:'Ucraino',sq:'Albanese',tr:'Turco',hu:'Ungherese'},
 prA=load('audio',''),prS=load('sub',''),prQ='auto',okA=false,okS=false,cues=[],subT='',subH='',cc={};
function nomeT(t,i){var n=trim(String(t.name||'')),l=String(t.lang||'').toLowerCase().split('-')[0];if(/audio ?descri|\bAD\b/i.test(n)||/^(des|qad)$/.test(l))return'Audiodescrizione';if(/original/i.test(n)||/^(ori|qaa)$/.test(l))return'Lingua originale';
 return LING[l]||(/^(und|audio|default|main|track|subtitles?)?[ _-]?\d*$/i.test(n)?'':n)||'Traccia '+(i+1)}
function unici(a){var c={},i,x;for(i=0;i<a.length;i++){x=a[i];c[x.n]=(c[x.n]||0)+1;if(c[x.n]>1)x.n+=' '+c[x.n]}return a}
function tracceA(){var o=[],T=(h&&h.audioTracks)||[],i;for(i=0;i<T.length;i++)o.push({n:nomeT(T[i],i),i:i,on:i===h.audioTrack});return unici(o)}
function tracceS(){var o=[],T=(h&&h.subtitleTracks)||[],i,k;for(i=0;i<T.length;i++)if(!fantasma(T[i])||ccSi[cur.k]||subT==='s'+i)o.push({n:fantasma(T[i])?'S\u00ec':nomeT(T[i],i),i:i,on:subT==='s'+i});for(k in cc)o.push({n:'Sottotitoli CC'+(k>1?' '+k:''),cc:k,on:subT==='c'+k});return unici(o)}
/* il lettore del box offre una traccia CC anche quando il canale non dice se ce l'ha: si propone solo dopo averci visto del testo.
   La si ascolta di nascosto per 45 secondi, una volta alla settimana per canale. Se una traccia scelta resta muta lo si dice */
var ccSi=load('ccSi',{}),ccNo=load('ccNo',{}),sonda=null,sSel=0,sVisto=0;
function fantasma(t){return !!(window.NAT&&t.cc&&!t.name&&!t.lang)}
function testoVisto(){sVisto=Date.now();if(sonda&&sonda.r===run){ccSi[cur.k]=Date.now();save('ccSi',ccSi);sonda=null;if(!subT)try{h.subtitleTrack=-1}catch(e){}if(aperto==='opz')disOpz()}}
setInterval(function(){var i,T,q=Date.now();if(subT&&sSel&&!sVisto&&q-sSel>25000){sSel=0;toast(cur.name+' adesso non sta trasmettendo sottotitoli',9000)}
 if(!window.NAT||!h||!motore||!cur||cur.r)return;if(sonda){if(sonda.r!==run||subT)sonda=null;else if(q-sonda.t>45000){sonda=null;ccNo[cur.k]=q;save('ccNo',ccNo);try{h.subtitleTrack=-1}catch(e){}}return}
 if(subT||ccSi[cur.k]||q-(ccNo[cur.k]||0)<6048e5||q-t0v<25000||$('msg').style.display==='block')return;T=h.subtitleTracks||[];for(i=0;i<T.length;i++)if(fantasma(T[i])){sonda={r:run,t:q};try{h.subtitleTrack=i}catch(e2){sonda=null}break}},4000);
function mettiS(t){sonda=null;sSel=t?Date.now():0;sVisto=0;cues=[];subH='';$('sub').innerHTML='';show('sub',0);if(!h)return;if(!t){subT='';try{h.subtitleTrack=-1}catch(e){}return}
 if(t.cc){subT='c'+t.cc;try{h.subtitleTrack=-1}catch(e1){}}else{subT='s'+t.i;try{h.subtitleDisplay=true;h.subtitleTrack=t.i}catch(e2){nota('sottotitoli: '+e2.message)}}}
function clQ(x){return x>=2000?'4K':x>=1000?'Full HD':x>=700?'HD':'SD'}
function livelli(){var o=[],T=(h&&h.levels)||[],i;for(i=0;i<T.length;i++)o.push({i:i,h:T[i].height||0,b:T[i].bitrate||0});return o.sort(function(a,b){return b.h-a.h||b.b-a.b})}
function quale(){var l=livelli(),i;if(prQ==='auto'||l.length<2)return-1;if(prQ==='max')return l[0].i;for(i=0;i<l.length;i++)if(l[i].h<=+prQ)return l[i].i;return l[l.length-1].i}
/* la scelta fatta vale anche per gli altri canali che hanno la stessa traccia */
function preferenze(){if(!h||!motore)return;var a,s,i;if(!okA){a=tracceA();if(a.length){okA=true;for(i=0;i<a.length;i++)if(a[i].n===prA&&!a[i].on)h.audioTrack=a[i].i}}
 if(!okS&&prS){s=tracceS();for(i=0;i<s.length;i++)if(s[i].n===prS){okS=true;mettiS(s[i]);break}}}
function suCue(d){var i,x,t=d.type==='captions'?'c'+String(d.track).replace(/\D/g,''):'';if(t&&!cc[t.slice(1)]){cc[t.slice(1)]=1;if(aperto==='opz')disOpz()}
 if(!subT||(t?t!==subT:subT.charAt(0)!=='s'))return;if(d.cues.length)sVisto=Date.now();for(i=0;i<d.cues.length;i++){x=d.cues[i];if(x.endTime>v.currentTime)cues.push({a:x.startTime,z:x.endTime,t:String(x.text||'')})}if(cues.length>400)cues=cues.slice(-300)}
setInterval(function(){preferenze();if(!subT&&Date.now()>=camS)return;var t=v.currentTime,o=[],i,x,k={};for(i=cues.length-1;i>=0;i--){x=cues[i];if(x.z<t-5)cues.splice(i,1);else if(x.a<=t&&x.z>t&&!k[x.t]){k[x.t]=1;o.unshift(x.t)}}
 x=esc(o.slice(-2).join('\n').replace(/<[^>]*>/g,'').replace(/&nbsp;/g,' ')).replace(/\n/g,'<br>');if(!x&&Date.now()<camS)x='Cos\u00ec si leggono i sottotitoli';if(x!==subH){subH=x;$('sub').innerHTML=x?'<span>'+x+'</span>':'';show('sub',!!x)}},200);
/* ---- spostarsi nella diretta: quanto si puo' tornare indietro lo decide il canale ---- */
function durata(s){s=Math.max(0,Math.round(s));return s<58?Math.max(5,Math.round(s/5)*5)+' secondi':s<90?'1 minuto':s<5400?Math.round(s/60)+' minuti':String(Math.round(s/360)/10).replace('.',',')+' ore'}
function orologio(s){s=Math.max(0,Math.round(s));var o=Math.floor(s/3600),m=Math.floor(s/60)%60,x=s%60;return(o?o+':'+(m<10?'0':''):'')+m+':'+(x<10?'0':'')+x}
/* a: il punto piu' vecchio, z: la diretta, t: dove siamo */
var spostato=false,cura=0;
/* secondi di ritardo voluti da chi guarda; un ritardo non voluto si corregge da solo */
/* Automatica con giudizio (solo Samsung): a ogni cambio di qualita' la TV si ferma un attimo. Si parte dalla velocita' misurata l'ultima volta,
   si scende solo se serve e si risale solo dopo un minuto tranquillo con margine; dopo una discesa si aspetta sempre di piu'. */
var frL=-1,frT=0,frNo=0,frA=0,cambi=0,blocchi=0,blT=0;
function frLiv(bw){var l=(h&&h.levels)||[],i,n=0;for(i=0;i<l.length;i++)if((l[i].bitrate||0)*1.5<bw)n=i;return n}
function frenoVia(){if(window.NAT||!h||!h.levels||h.levels.length<2)return;frL=-1;frT=Date.now();frNo=0;frA=0;h.autoLevelCapping=frLiv(load('banda',8e6))}
function frenoGiu(n,p){var t=Date.now();h.autoLevelCapping=n;frT=t;frA=Math.min(4,frA+1);frNo=t+frA*3*6e4;nota('qualita\u0300 '+n+': '+p)}
function bloccata(){var t=Date.now();blocchi++;nota('blocco '+blocchi+' qualita\u0300 '+(h?h.loadLevel:'')+' velocita\u0300 '+(h&&h.bandwidthEstimate?(h.bandwidthEstimate/1e6).toFixed(1):'?'));if(!window.NAT&&h&&prQ==='auto'&&h.levels&&h.loadLevel>0&&t-blT<9e4)frenoGiu(h.loadLevel-1,'blocchi');blT=t}
setInterval(function(){if(window.NAT||!h||!motore||!h.levels||h.levels.length<2||prQ!=='auto'||v.paused)return;var t=Date.now(),b=h.bandwidthEstimate,c=h.autoLevelCapping,l=h.loadLevel,n;if(!(b>0)||c<0||t-frT<8000)return;
 if(t-frT>3e4&&t-bdT>6e4){bdT=t;save('banda',Math.round(b))}
 if(l<c&&l>=0){if(t-frT>2e4)frenoGiu(l,'rete lenta');return}
 n=frLiv(b);if(n>c&&t>frNo&&t-frT>6e4&&t-blT>6e4){h.autoLevelCapping=n;frT=t;nota('salgo a '+n)}},4000);var bdT=0;
function ritardo(){var w=spostato&&finestra();return w?Math.max(0,w.z-w.t):0}
setInterval(function(){if(spostato||!motore||$('msg').style.display==='block'||v.paused)return cura=0;var w=finestra();if(!w||w.z-w.t<45)return cura=0;if(++cura<4)return;cura=0;nota('ero indietro di '+Math.round(w.z-w.t)+' s, torno in diretta');try{if(h.sposta)h.sposta(-1);else v.currentTime=w.z;ultimo=Date.now()+15000}catch(e){}},1500);
function finestra(){try{if(!h||!motore)return null;if(h.tempo)return h.tempo();var l=h.levels[h.currentLevel<0?Math.max(0,h.loadLevel):h.currentLevel],d=l&&l.details,f=d&&d.fragments,k;if(!d||!d.live||!f.length)return null;k=d.targetduration||6;
 return{a:f[0].start+k*1.5,z:f[f.length-1].start+f[f.length-1].duration-k*3,t:v.currentTime}}catch(e){return null}}
function spostaA(x){spostato=true;try{if(h.sposta)h.sposta(x);else{h.config.liveMaxLatencyDurationCount=1e6;v.currentTime=x}ultimo=Date.now()+15000;cues=[]}catch(e){nota('sposta: '+e.message)}}
function inDiretta(){spostato=false;try{if(h.sposta)h.sposta(-1);else{var w=finestra();if(w)v.currentTime=w.z;h.config.liveMaxLatencyDurationCount=12}ultimo=Date.now()+15000;cues=[]}catch(e){}toast('Sei in diretta')}
var tmpR=0,tmpP=0,tmpT=0,tmpC=0,tmpN=0,tmpU=0;
function indietro(n){var w=finestra(),x;if(!w)return;x=Math.max(w.a,w.t-n);spostaA(x);toast('Stai guardando '+durata(w.z-x)+' fa')}
/* il programma in onda, se il suo inizio e' ancora tra i pezzi che il canale conserva */
function inizioProg(){var w=finestra(),t=Date.now()-ritardo()*1000,q=prog(cur),i=ora(cur,t),x;if(!w||i<0)return null;x=w.z-(Date.now()-q[i].s)/1000;return x>w.a+2&&w.t-x>60?{t:q[i].t,p:x}:null}
/* OK sulla barra: riparte subito dal punto scelto */
function daQui(){var y=finestra();clearTimeout(tmpT);if(tmpP&&y){tmpP=0;if(tmpR<4)inDiretta();else spostaA(Math.max(y.a,y.z-tmpR))}chiudi()}
function apriTempo(){var w=finestra();if(!w)return;chiudi();aperto='tempo';tmpP=0;tmpR=Math.max(0,w.z-w.t);disTempo();show('tmp',1);riposo()}
function riposo(){clearTimeout(tmpC);tmpC=setTimeout(function(){if(aperto==='tempo')chiudi()},12000)}
function disTempo(){var w=finestra();if(!w)return;var d=Math.max(1,w.z-w.a),r=Math.min(d,tmpP?tmpR:Math.max(0,w.z-w.t)),live=r<4;$('td').innerHTML=live?'Adesso':durata(r)+' fa';$('tt').innerHTML=esc(cur.name);
 $('ti').innerHTML=live?'Freccia sinistra: vai indietro':'Destra e sinistra: scegli. OK: guarda da qui';$('ta').innerHTML=durata(d)+' fa';$('tf').style.width=$('tk').style.left=(100-r/d*100)+'%'}
/* tenendo premuto i passi si allungano; il salto parte quando ci si ferma */
function passoTempo(s){var w=finestra();if(!w)return;var d=w.z-w.a,n=Date.now();tmpN=n-tmpU<350?tmpN+1:0;tmpU=n;if(!tmpP)tmpR=Math.max(0,w.z-w.t);tmpP=1;tmpR=Math.max(0,Math.min(d,tmpR-s*(d<150?5:d<1800?15:60)*(tmpN>24?4:tmpN>8?2:1)));disTempo();riposo();
 clearTimeout(tmpT);tmpT=setTimeout(function(){var y=finestra();tmpP=0;if(y&&aperto==='tempo'){if(tmpR<4)inDiretta();else spostaA(Math.max(y.a,y.z-tmpR))}},650)}
setInterval(function(){if(aperto==='tempo'&&!tmpP)disTempo()},500);
/* ---- rete: come e' collegato l'apparecchio ---- */
var RE={t:'',l:-1},reV='';
function reLeggi(cb){var n,c;try{if(window.NAT&&NAT.rete){n=String(NAT.rete()).split(' ');return cb(n[0],n.length>1?+n[1]:-1)}}catch(e){}
 c=navigator.connection;if(window.NAT&&c&&c.type)return cb({wifi:'wifi',ethernet:'cavo',none:'niente'}[c.type]||'altro',-1);
 try{n=webapis.network.getActiveConnectionType();if(n>=0&&n<=3&&n!==2)return cb(['niente','wifi','','cavo'][n],-1)}catch(e){}
 try{tizen.systeminfo.getPropertyValue('NETWORK',function(x){var k=String(x.networkType).toUpperCase();if(k!=='WIFI')return cb(k==='ETHERNET'?'cavo':k==='NONE'?'niente':'altro',-1);
  try{tizen.systeminfo.getPropertyValue('WIFI_NETWORK',function(y){cb('wifi',y.signalStrength>=0?Math.round(y.signalStrength<=1?y.signalStrength*4:Math.min(4,y.signalStrength)):-1)},function(){cb('wifi',-1)})}catch(e){cb('wifi',-1)}},function(){cb('',-1)});return}catch(e){}
 cb(navigator.onLine===false?'niente':'',-1)}
function reNome(){return RE.t==='wifi'?'Wi-Fi'+(RE.l<0?'':RE.l<2?', segnale debole':RE.l<3?', segnale discreto':', segnale buono'):RE.t==='cavo'?'Cavo di rete':RE.t==='niente'?'Internet assente':''}
function reDisegno(){var s='<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">',o=function(n){return RE.l>=0&&RE.l<n?' stroke-opacity=".28"':''};
 if(RE.t==='cavo')s+='<path d="M12 14v6M7 20h10M8 4v4M16 4v4M6 8h12v3a3 3 0 0 1-3 3H9a3 3 0 0 1-3-3z"/>';
 else{s+='<path d="M8.5 15.5a5 5 0 0 1 7 0"'+o(2)+'/><path d="M5.5 12a9 9 0 0 1 13 0"'+o(3)+'/><path d="M2.5 8.6a13.4 13.4 0 0 1 19 0"'+o(4)+'/><circle cx="12" cy="19" r="1" fill="currentColor"/>';if(RE.t==='niente')s+='<path d="M4 3l16 18"/>'}return s+'</svg>'}
function reHtml(){return RE.t==='wifi'||RE.t==='cavo'||RE.t==='niente'?reDisegno()+reNome():''}
function reMostra(){var i,e,a=['rete','rete2','g7'];for(i=0;i<3;i++){e=$(a[i]);if(e){e.innerHTML=reHtml();e.className='re'+(RE.t==='niente'?' ko':'')}}}
function reGuarda(){reLeggi(function(t,l){var p=RE.t;RE={t:t,l:l};if(t+l!==reV){reV=t+l;reMostra()}
 if(p!==t){if(t==='niente')nota('rete assente');else if(p==='niente'){nota('rete tornata');if(aperto!=='rete'){toast('Internet \u00e8 tornato');if(!spostato)netRiparti()}}}
 netGuarda()})}
/* ---- Internet manca: una schermata che aspetta e riparte da sola. Sul box fa anche scegliere la rete Wi-Fi e scrivere la password;
   la TV Samsung non lo permette alle app, quindi dice dove andare ---- */
var NV='',NS=0,NO=[],NN='',NP='',NX=0,NY=0,NT='abc',NC=null,netDa=0,netZitta=0,netT=0,netM='',netErr='',netPart=Date.now(),netSenza=false,netGiro=0,netAcc=0,netMossa=false;/* il cursore sta sulla prima rete finche' non lo si muove */
function conWifi(){return !!(window.NAT&&NAT.wifi)}
/* m: "d" l'app si collega da sola (fino ad Android 9); "s" si sceglie nel pannello Wi-Fi del box, perche' dopo Android TV ignora la rete e la password passate dalle app; "n" niente Wi-Fi */
function netStato(){try{var s=JSON.parse(NAT.wifi());if(s.m==='f')s.m='s';return s}catch(e){return{m:'s',r:[]}}}
/* due siti diversi: se non risponde nessuno dei due, Internet non arriva */
function prova(cb){var n=2,f=function(e){if(!cb)return;if(!e||--n===0){var c=cb;cb=null;c(!e)}};get(CASA+'versione.json?'+Date.now(),8000,f);get('https://www.raiplay.it/dirette.json?'+Date.now(),8000,f)}
function inMoto(){return !!(motore&&$('msg').style.display!=='block'&&Date.now()-ultimo<9000)}
/* chiamata a ogni lettura della rete */
function netGuarda(){var n=Date.now();
 if(RE.t!=='niente'){netDa=0;if(aperto==='rete'&&(NV==='attesa'?netSu():netM==='via'))netTornata();return}
 if(aperto==='rete'&&NV==='avviso'&&netM==='linea')return apriNet('via');
 if(!netDa){netDa=n;if(n-netPart<9000)netSenza=true}
 /* fino ad Android 9 il Wi-Fi si riaccende e si ricollega senza chiedere niente a nessuno */
 if(conWifi()&&n-netAcc>25000&&NV!=='attesa'){netAcc=n;try{NAT.wifiAccendi()}catch(e){}}
 /* appena acceso il box la rete puo' metterci qualche secondo */
 if(aperto!=='rete'&&n>netZitta&&!inMoto()&&n-netDa>(n-netPart<30000?12000:6000))apriNet('via')}
/* cambiando rete da collegati conta solo quella nuova */
function netSu(){var c=netStato().c;return c?c===NN:!netEra}
function netTornata(){var n=NV==='attesa'?NN:'';if(conWifi())try{NAT.wifiFatto()}catch(e){}chiudi();toast(n?'Collegato a '+n:'Internet \u00e8 tornato');netRiparti()}
function netRiparti(){tentati=0;if(cur&&!inMoto())avvia(0);if(Date.now()-listeT>6e5||netSenza)aggiorna();if(!guidaOk||guidaE)guida();if(netSenza){netSenza=false;agT=0;sveglio()}}
/* tutti i flussi di un canale hanno fallito: e' il canale o e' Internet? */
function netDubbio(si,no){if(RE.t==='niente')return si();prova(function(ok){if(ok)no();else si()})}
function apriNet(m){chiudi();aperto='rete';netM=m;NS=0;netErr='';show('net',1);if(m==='reti')netScegli();else netAvviso();clearInterval(netGiro);
 netGiro=setInterval(function(){if(aperto!=='rete')return clearInterval(netGiro);reGuarda();if(aperto!=='rete')return;if(NV==='reti'&&++netT%5===0){try{NAT.wifiCerca()}catch(e){}netReti()}else if(NV==='avviso'&&netM==='linea'&&++netT%4===0)prova(function(ok){if(ok&&aperto==='rete'&&NV==='avviso')netTornata()})},2000)}
function netAvviso(){NV='avviso';NO=[];var s=conWifi()?netStato():null,box=!!window.NAT,chi=box?'Il box':'La TV',t,p;
 if(netM==='linea'){t='Internet non arriva';p=chi+(RE.t==='wifi'?' \u00e8 collegato al Wi-Fi':RE.t==='cavo'?' \u00e8 collegato con il cavo':' \u00e8 acceso')+', ma il modem non \u00e8 in linea. Spegni il modem, aspetta dieci secondi e riaccendilo.';if(!box)p=p.replace('collegato','collegata').replace('acceso','accesa')}
 else{t=chi+' non \u00e8 collegat'+(box?'o':'a')+' a Internet';
  p=box?'Se si \u00e8 appena acceso, aspetta qualche secondo. Se hai cambiato modem o password, scegli di nuovo la rete.':'Controlla che il modem sia acceso. Se hai cambiato modem o password, scegli di nuovo la rete:<span><em>1</em>premi il tasto Home del telecomando</span><span><em>2</em>apri Impostazioni, poi Rete (pu\u00f2 essere dentro Generali)</span><span><em>3</em>scegli Apri impostazioni di rete, poi Wireless</span>'}
 if(s&&s.m!=='n'){if(s.m==='d'&&!s.a)NO.push(['Accendi il Wi-Fi',function(){NAT.wifiAccendi();toast('Accendo il Wi-Fi\u2026');setTimeout(function(){if(aperto==='rete')netScegli()},3500)}]);else NO.push(['Scegli la rete Wi-Fi',netScegli])}
 NO.push(['Riprova adesso',function(){toast('Riprovo\u2026');reGuarda();prova(function(ok){if(aperto!=='rete'||NV!=='avviso')return;if(ok)netTornata();else toast('Ancora niente. Continuo a provare')})}]);
 if(s&&s.m!=='s')NO.push(['Impostazioni di rete del box',netSistema]);else if(s);else if(box&&NAT.altreApp){p+=' La rete si sceglie nelle impostazioni del box.';NO.push(['Apri le altre app del box',function(){NAT.altreApp()}])}
 netScheda(t,p+(box?'<br>':'')+'Appena la rete torna, TV Italia riparte da sola.')}
function netScheda(t,p,H){NS=Math.max(0,Math.min(NS,NO.length-1));var h='<div id="ns">'+netIcona()+'<h1>'+t+'</h1><p>'+p+'</p></div><div id="nd"'+(NO.length<5?' class="po"':'')+'>'+(H||''),i,a=Math.max(0,Math.min(NS-5,NO.length-9));
 for(i=a;i<Math.min(a+9,NO.length);i++)h+='<div class="nr'+(i===NS?' f':'')+'" data-i="'+i+'">'+(NO[i][2]||'')+'<b>'+esc(NO[i][0])+'</b></div>';$('net').innerHTML=h+'</div>'}
function netIcona(l){var o=function(n){return l>=0&&l<n?' stroke-opacity=".28"':''},no=!(l>=0);return'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="'+(no?1.5:2)+'" stroke-linecap="round"><path d="M8.5 15.5a5 5 0 0 1 7 0"'+o(2)+'/><path d="M5.5 12a9 9 0 0 1 13 0"'+o(3)+'/><path d="M2.5 8.6a13.4 13.4 0 0 1 19 0"'+o(4)+'/><circle cx="12" cy="19" r="1" fill="currentColor"/>'+(no&&NV==='avviso'?'<path d="M4 3l16 18"/>':'')+'</svg>'}
/* dalle impostazioni del box si torna qui con Indietro, e l'app riparte */
function netSistema(){toast('Scegli la rete di casa e scrivi la password. Poi torna qui con Indietro',9000);setTimeout(function(){if(!NAT.wifiImpostazioni())toast('Questo box non fa aprire le sue impostazioni da qui')},2200)}
function netScegli(){var s=netStato();NS=0;if(s.m==='s'||s.m==='n')return netSistema();
 if(!s.p){NV='permesso';NO=[['Continua',function(){NAT.wifiPermesso()}]];return netScheda('Fai vedere le reti Wi-Fi','Per mostrare le reti vicine Android chiede il permesso \u201cposizione\u201d. Nella finestra che si apre scegli Consenti: serve solo a questo.')}
 if(!s.g)return netSistema();
 NV='reti';netT=0;netMossa=false;NO=[];try{NAT.wifiCerca()}catch(e){}netReti()}
function netReti(){var s=netStato(),r=(s.r||[]).sort(function(a,b){return(b.n===s.c)-(a.n===s.c)||(b.s?1:0)-(a.s?1:0)||b.d-a.d}),k=netMossa&&NO[NS]?NO[NS][0]:'',i;NO=[];
 for(i=0;i<r.length;i++)(function(x){NO.push([x.n,function(){netRete(x)},netIcona(x.l)+'<u>'+(x.n===s.c&&RE.t==='wifi'?'in uso':x.s?'gi\u00e0 usata':x.k==='aperta'?'senza password':'')+'</u>'])})(r[i]);
 NO.push(['La mia rete non c\u2019\u00e8',netSistema]);NS=0;for(i=0;i<NO.length;i++)if(NO[i][0]===k)NS=i;
 netScheda('Scegli la rete Wi-Fi',r.length?'Muoviti con su e gi\u00f9 e premi OK sulla rete di casa.':'Cerco le reti vicine\u2026')}
function netRete(x){NN=x.n;if(x.k==='altro')return netSistema();NP='';NC=x;if(x.k==='aperta'||x.s)netCollega();else netTasti()}
/* tastiera: lettere, maiuscole e simboli; i numeri si scrivono anche dal telecomando */
var KT={abc:['1234567890','qwertyuiop','asdfghjkl','zxcvbnm.-_'],ABC:['1234567890','QWERTYUIOP','ASDFGHJKL','ZXCVBNM.-_'],sim:['!@#$%^&*()','-_=+[]{}<>','/\\|~`.,:;\'','?"\u20ac\u00a3\u00e0\u00e8\u00e9\u00ec\u00f2\u00f9']};
function netFila(y){return y<4?KT[NT][y].split(''):[NT==='abc'?'MAIUSCOLE':'minuscole',NT==='sim'?'Lettere':'Simboli','Spazio','Cancella','Collega']}
function netTasti(e){NV='tasti';netErr=e||'';NT='abc';NX=0;NY=1;disTasti()}
function disTasti(){var h='<div id="nk"><h1>Password di '+esc(NN)+'</h1><p'+(netErr?' class="ko"':'')+'>'+(netErr||'Di solito \u00e8 scritta sotto il modem.')+'</p><div id="np">'+esc(NP)+'<i></i></div>',x,y,f;
 for(y=0;y<5;y++){f=netFila(y);h+='<div class="nf'+(y===4?' g':'')+'">';for(x=0;x<f.length;x++)h+='<span class="'+(x===NX&&y===NY?'f':'')+(f[x]==='Collega'?' c':'')+'" data-t="'+x+','+y+'">'+esc(f[x])+'</span>';h+='</div>'}$('net').innerHTML=h+'</div>'}
function netPremi(){var t=netFila(NY)[NX];netErr='';if(NY<4)NP+=t;else if(NX===0)NT=NT==='abc'?'ABC':'abc';else if(NX===1)NT=NT==='sim'?'abc':'sim';else if(NX===2)NP+=' ';else if(NX===3)NP=NP.slice(0,-1);else if(NP.length<8)netErr='La password ha almeno 8 caratteri.';else return netCollega();disTasti()}
var netEra=false;
function netCollega(){netEra=RE.t==='wifi';NV='attesa';NO=[];var n=NN,t0=Date.now();netScheda('Mi collego a '+esc(n),'Aspetta qualche secondo.');
 clearTimeout(netT0);netT0=setTimeout(function(){if(aperto==='rete'&&NV==='attesa'&&NN===n)netMale('Non riesco a collegarmi. Controlla la password e riprova.')},45000);try{NAT.wifiCollega(NN,NP,NC.k)}catch(e){netMale('Il box non lo permette.')}}
var netT0=0;
function netMale(s){if(NC&&NC.k!=='aperta'){var p=NP;netTasti(s);NP=p;disTasti()}else{toast(s);netScegli()}}
/* avvisi che arrivano dal box */
window.NATW=function(x){if(x==='rete')return setTimeout(reGuarda,400);if(aperto!=='rete')return;
 if(x==='permesso'&&NV==='permesso'){if(netStato().p)netScegli();else netSistema()}
 else if(x==='reti'&&NV==='reti')netReti();
 else if(NV==='attesa'){if(x==='password')netMale('La password non \u00e8 giusta.');else if(x==='annullato')netMale('Collegamento annullato.');else if(x==='no'){toast('Questa rete si cambia dalle impostazioni del box');netScegli();setTimeout(netSistema,1500)}}};
function netIndietro(){if(NV==='tasti'||NV==='attesa'){clearTimeout(netT0);return netScegli()}if((NV==='reti'||NV==='permesso')&&netM!=='reti'){NS=0;return netAvviso()}netZitta=Date.now()+12e4;chiudi()}
function netTasto(k){var f;if(k===10009||k===27||k===8)return netIndietro();
 if(NV==='tasti'){if(k>=96&&k<=105)k-=48;if(k>=48&&k<=57){netErr='';NP+=String(k-48);return disTasti()}
  if(k===37||k===39){f=netFila(NY).length;NX=(NX+(k===37?-1:1)+f)%f}else if(k===38||k===40){f=netFila(NY).length;NY=(NY+(k===38?4:1))%5;NX=Math.min(netFila(NY).length-1,Math.round(NX/Math.max(1,f-1)*(netFila(NY).length-1)))}else return;return disTasti()}
 if(NO.length&&(k===38||k===40)){netMossa=true;NS=(NS+(k===38?-1:1)+NO.length)%NO.length;var h=$('ns').innerHTML,m=/<h1>([\s\S]*?)<\/h1><p>([\s\S]*?)<\/p>/.exec(h);netScheda(m[1],m[2])}}
function netOk(){if(NV==='tasti')netPremi();else if(NO[NS])NO[NS][1]()}
/* con il puntatore del box */
function netClic(x){while(x&&x.getAttribute&&!x.getAttribute('data-i')&&!x.getAttribute('data-t'))x=x.parentNode;if(!x||!x.getAttribute)return;var i=x.getAttribute('data-i'),t=x.getAttribute('data-t');if(t){t=t.split(',');NX=+t[0];NY=+t[1]}else NS=+i;netOk()}
setInterval(reGuarda,5000);setTimeout(reGuarda,300);
/* ---- accensione ---- */
/* TV Italia nuova (dalla 21, cioe' 3.0): stesso programma ma un'altra app per Android, con la chiave in /chiavi del progetto. Per Android si chiama it.provaadblock.app,
   il nome che aveva il primo browser, perche' il lettore 11 sa installare solo quello. Solo la nuova ha NEG */
var LETTORE=window.NEG||!window.NAT?24:11,NUOVA=21,ANDR=window.NEG?'TV Italia':'TV Italia Box',
 NUOV={u:'https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/app-box/tvitalia-24/',s:'@NUOVA@'};
/* una schermata con un solo tasto, aperta soltanto da Impostazioni: 2 permesso per aprirsi da sola, 3 il box non l'ha lasciata aprire */
var PA=0,paT=0;
function mostraPasso(n){var P=n===4?['Prima togli il browser vecchio','Premi OK: si aprono le app del box. Trova Prova Adblock, tieni premuto OK sulla sua icona e scegli Disinstalla. Se non c\u2019\u00e8, passa da Impostazioni del box, App, Prova Adblock. Poi riapri TV Italia Box: l\u2019installazione parte da l\u00ec.','Vai alle app del box']:n===2?['Apri TV Italia quando accendi il box','Manca un solo permesso. Nella schermata che si apre scegli '+ANDR+' e attivalo, poi torna qui con Indietro.','Dai il permesso']:
  ['Il box non ha aperto TV Italia','Alcuni box lo bloccano. Si risolve usando TV Italia come schermata iniziale: scegli '+ANDR+' e, se lo chiede, Sempre. Le altre app restano nelle impostazioni.','Usa come schermata iniziale'];
 chiudi();PA=n;aperto='passo';$('pas').innerHTML='<h1>'+P[0]+'</h1><p>'+P[1]+'</p><b>'+P[2]+'</b><u>Indietro: torna alle impostazioni</u>';show('pas',1)}
function passoOk(){var n=PA,k=0;chiudi();if(n===4){save('attesa',1);guardaTolto();if(!NAT.altreApp||!NAT.altreApp())toast('Premi il tasto Home e trova Prova Adblock',12000);return}
 if(n===3){if(!NAT.casa||!NAT.casa(true))toast('Questo box non lo permette');return}
 if(!NAT.chiediPermesso())return mostraPasso(3);clearInterval(paT);paT=setInterval(function(){var a=NAT.avvio();if(a===1){clearInterval(paT);toast('Fatto. Alla prossima accensione TV Italia si apre da sola',9000)}else if(++k>150)clearInterval(paT)},2000)}
/* l'app vera e propria del box (APK). Non si installa mai da sola: prima viene la TV. Si fa da Impostazioni, quando si ha tempo */
var instE=0;
function appVecchia(){return !!(window.NAT&&NAT.installa&&NAT.versione&&NAT.versione()<LETTORE)}
function nomeApp(n){return((n+9)/10).toFixed(1)}
function lettoreNuovo(){chiudi();instE=0;toast('Scarico l\u2019app. Se Android lo chiede, premi Installa e poi Apri',15000);NAT.installa('https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/main/box/lettore-'+LETTORE+'.apk')}
/* solo nella TV Italia vecchia: installa quella nuova. Prima va tolto il browser vecchio, che per Android ha lo stesso nome e un'altra chiave */
var broN=-1,broT='';
function conBrowser(){return !!(window.NAT&&NAT.browser&&NAT.browserInstalla)}
function cedi(){if(window.NEG||!conBrowser()||NAT.browser()<NUOVA||load('ceduto',0))return;save('ceduto',1);if(NAT.avvio&&NAT.casa&&NAT.avvio()===4)NAT.casa(false);if(NAT.impostaAvvio)NAT.impostaAvvio(false)}
function nuovaOk(){var n=NAT.browser();if(n>=NUOVA){cedi();chiudi();if(!NAT.browserApri())toast('Non si apre: cercala tra le app del box, si chiama TV Italia');return}
 if(n)return mostraPasso(4);
 if(broN>=0)return;broN=0;broT='';NAT.browserInstalla(NUOV.u,NUOV.s)}
/* chi ha premuto Installa e ha poi tolto il browser vecchio non deve ricominciare: al ritorno si riparte da soli, e Android chiede comunque conferma */
var toT=0;
function guardaTolto(){clearInterval(toT);if(window.NEG||!conBrowser()||!load('attesa',0))return;toT=setInterval(function(){var n=NAT.browser();if(n>=NUOVA||n===0){clearInterval(toT);save('attesa',0)}if(n===0){apriImp();while(IL[ir+1]&&IL[ir].k!=='apk')ir++;nuovaOk();disImp()}},1500)}
setTimeout(guardaTolto,4000);
window.NATB=function(n){var x={'-1':'Scaricamento interrotto: controlla la rete e riprova.','-2':'Non c\u2019\u00e8 abbastanza spazio sul box: servono 700 MB liberi.','-3':'Questo box ha un Android troppo vecchio.','-4':'Il file \u00e8 arrivato rovinato. Riprova.',303:'Installazione annullata. Premi Installa per riprovare.'};
 if(n>=0&&n<=100)broN=n;else{broN=-1;broT=n===200?'':n===101?'Se Android lo chiede, premi Installa.':x[n]||'Android non l\u2019ha installata (errore '+(n-300)+').';if(n===200)toast('TV Italia nuova installata: premi Apri',9000);else if(aperto!=='imp')toast(broT,9000)}
 if(aperto==='imp')disImp()};
function righeVecchia(riga){var n=NAT.browser(),si=n>=NUOVA;
 riga('apk',si?'TV Italia nuova':'YouTube e Telecamere',broN>=0?'Scarico\u2026 '+broN+'%.':si?'\u00c8 sul box. Da adesso usa quella.':n?'Arrivano con la TV Italia nuova. Premi OK e ti dico come fare.':broT||'Arrivano con la TV Italia nuova, insieme al browser. Premi OK per installarla.',broN>=0?'':si?'Apri':'Installa',nuovaOk);
 if(n&&!si)riga('brw','Browser con adblock','Gi\u00e0 sul box. Per navigare su internet dalla TV.','Apri',function(){chiudi();if(!NAT.browserApri())toast('Il browser non si apre')})}
/* App per il box: una schermata a parte sotto Impostazioni. Sono app separate dalla TV: chi non le vuole non vede niente.
   Le installa Negozio, che c'e' solo nella TV Italia nuova */
var RAMO='https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/',
 APPB=[{k:'brw',p:'it.tvitalia.surfing',v:9,t:'Browser TV',d:'Browser completo con adblock. Ha gi\u00e0 i siti del tuo foglio.',mb:134,u:RAMO+'app-box/browser-9/',s:'arm64-v8a:244799d412591ea339a6afd67f3daef766aa9a455af42fa2a3d420d46f0b2624:140138129:2,armeabi-v7a:be48e752131136a9e8adaf2e31a32e707557e0f387e031c6aaf6a74bf760107d:135968431:2'},
  {k:'cam',p:'it.tvitalia.telecamere',v:1,t:'Telecamere',d:'Le telecamere di casa e le registrazioni.',mb:1,u:RAMO+'app-box/telecamere-1/',s:'tutti:a00a1c73387cfa6f3b87799d88c914a8d8df6b33fea66e678b0c84cd01e9fa10:66113:1'},
  {k:'yt',p:'it.tvitalia.youtube',v:3,t:'YouTube senza pubblicit\u00e0',d:'Salta anche gli sponsor. Le opzioni si aprono con Menu.',mb:1,u:RAMO+'app-box/youtube-3/',s:'tutti:0d85c0379b86803395decbe677cd856d7a67749d3f11e96a6ebe8b2c630d24b7:41537:1'}],
 appN={},appT={},zonaI='';
function appErr(a,n){return n===101?'Se Android lo chiede, premi Installa.':n===102?'Consenti a '+ANDR+' di installare app, torna qui e premi di nuovo Installa. Il file \u00e8 gi\u00e0 scaricato.':n===-1?'Scaricamento interrotto: premi Installa e riparte da dov\u2019era.':n===-2?'Non c\u2019\u00e8 abbastanza spazio sul box.':n===-3?'Questo box non pu\u00f2 usare questa app.':n===-4?'Il file \u00e8 arrivato rovinato. Riprova.':n===303?'Installazione annullata. Il file resta sul box: puoi riprovare senza riscaricarlo.':'Android non l\u2019ha installata (errore '+(n-300)+').'}
window.NATA=function(p,n){var i,a;for(i=0;i<APPB.length;i++)if(APPB[i].p===p)a=APPB[i];if(!a)return;
 if(n>=0&&n<=100)appN[p]=n;else{delete appN[p];appT[p]=n===200?'':appErr(a,n);if(aperto!=='imp'||zonaI!=='app')toast(n===200?a.t+': fatto. Si apre da Impostazioni, App per il box':a.t+'. '+appT[p],9000)}
 if(aperto==='imp')disImp()};
function appOk(a){return function(){var v=NEG.versione(a.p),k;if(v>=a.v){chiudi();if(!NEG.apri(a.p))toast('Non si apre. Riprova tra poco');return}
 for(k in appN)if(k!==a.p)return toast('Aspetta che finisca l\u2019altra app');if(appN[a.p]!==undefined)return;appN[a.p]=0;appT[a.p]='';NEG.installa(a.p,a.u,a.s)}}
function righeApp(riga){var i;
 for(i=0;i<APPB.length;i++)(function(a){var v=NEG.versione(a.p),n=appN[a.p];riga(a.k,a.t,n!==undefined?'Scarico\u2026 '+n+'%. Puoi tornare a guardare la TV.':appT[a.p]&&v<a.v?appT[a.p]:v>=a.v?'Gi\u00e0 sul box. '+a.d:v?'C\u2019\u00e8 una versione nuova.':a.d+(a.mb>9?' Scarica circa '+a.mb+' MB.':''),n!==undefined?'':v>=a.v?'Apri':v?'Aggiorna':'Installa',appOk(a))})(APPB[i])}
/* qualcosa da sistemare: un puntino sulla voce Impostazioni, nient'altro */
function daFare(){var a=window.NAT&&NAT.avvio?NAT.avvio():0;return appVecchia()||a===2||a===3||!window.NEG&&conBrowser()&&NAT.browser()<NUOVA}
setTimeout(cedi,3000);
window.NATI=function(n){if(n>0){instE=n;toast('App non installata (errore '+n+'). Quella di prima continua a funzionare')}};
/* quando questo apparecchio ha preso la versione che sta usando */
function quando(){var t=load('versd',0),d=ita(t);return t?', aggiornata il '+d.getUTCDate()+' '+'gennaio,febbraio,marzo,aprile,maggio,giugno,luglio,agosto,settembre,ottobre,novembre,dicembre'.split(',')[d.getUTCMonth()]+' alle '+hm(t):''}
/* tasto Aggiorna: programma dell'app, elenco dei canali e guida, e dice com'e' andata */
var agg=0;
function memo(k){try{return JSON.parse(localStorage.getItem('tvi.agg.'+k))}catch(e){return null}}
var CASA=window.TVI_CASA||'https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/main/',MIA=window.NAT?'box':'samsung',agT=0;
/* l'indirizzo api risponde fresco, l'altro puo' restare indietro di 5 minuti: si usa il primo e si ripiega sul secondo */
function versione(cb){function leggi(t){try{return JSON.parse(t)[MIA]||null}catch(e){return null}}function vecchia(){get(CASA+'versione.json?'+Date.now(),15000,function(e,t){cb(e?null:leggi(t))})}
 if(window.TVI_CASA)return vecchia();get('https://api.github.com/repos/PascaleeVascioMarechiaro/tvitalia/contents/versione.json?ref=main',12000,function(e,t){var x=null;try{x=e?null:leggi(atob(JSON.parse(t).content.replace(/\s/g,'')))}catch(e2){}if(x)cb(x);else vecchia()})}
function impronta(t){var a=1,b=0,i;for(i=0;i<t.length;i++){a=(a+t.charCodeAt(i))%65521;b=(b+a)%65521}return b+'.'+a}
function scrivi(k,x){try{localStorage.setItem('tvi.agg.'+k,JSON.stringify(x));return true}catch(e){return false}}
/* scarica la versione x e la lascia pronta per la riapertura, con quella di adesso come riserva */
function prendi(x,cb){get(CASA+x.f,60000,function(e,t){if(e||t.length!==x.n||impronta(t)!==x.a)return cb(false);var o=memo('ora');if(o&&o.v===(window.TVI_V||0)&&memo('ok')===o.v&&!scrivi('prec',o))try{localStorage.removeItem('tvi.agg.prec')}catch(e2){}
  if(!scrivi('ora',{v:x.v,t:t})){try{localStorage.removeItem('tvi.agg.prec');localStorage.removeItem('tvi.guida')}catch(e3){}if(!scrivi('ora',{v:x.v,t:t}))return cb(false)}cb(true)})}
function daPrendere(x){return x&&x.v>(window.TVI_V||0)&&memo('rotta')!==x.v}
/* controllo silenzioso: solo all'avvio e quando l'app si riapre */
function sveglio(){if(agg||Date.now()-agT<6e4)return;agT=Date.now();versione(function(x){if(agg||!daPrendere(x))return;agg=1;prendi(x,function(si){agg=0;if(si&&x.subito&&!spostato&&(!aperto||aperto==='bar'))location.reload()})})}
setTimeout(sveglio,12000);
/* il pezzo d'avvio dentro i pacchetti gia' installati ricontrolla ogni mezz'ora: qui si ferma */
(function(){var vero=window.setInterval;window.setInterval=function(f,t){if(t===18e5&&/versione\.json/.test(String(f))){window.setInterval=vero;return 0}return vero.apply(window,arguments)}})();
function sveglia(){if(!document.hidden&&!document.webkitHidden)setTimeout(sveglio,4000)}document.addEventListener('visibilitychange',sveglia);document.addEventListener('webkitvisibilitychange',sveglia);
function aggiornaTutto(){if(agg)return;agg=1;toast('Controllo gli aggiornamenti\u2026');aggiorna();guida();var V=window.TVI_V||0;
 function fine(s){agg=0;toast(s);if(aperto==='imp')disImp()}
 versione(function(x){if(!x)return fine('Non riesco a controllare. Verifica la connessione a internet');if(x.v<=V)return fine('Hai gi\u00e0 l\u2019ultima versione, la '+V+'. Aggiorno canali e guida');
  if(!daPrendere(x))return fine('La versione '+x.v+' qui non parte: resto sulla '+V);toast('Trovata la versione '+x.v+', la scarico\u2026');
  prendi(x,function(si){if(!si)return fine('Lo scaricamento non \u00e8 riuscito. Riprova tra poco');toast('Fatto. Riapro l\u2019app');setTimeout(function(){location.reload()},1200)})})}
/* ---- sottotitoli, audio e qualita': un pannello in basso a colonne, cosi' il video resta visibile e ogni scelta si vede subito.
   Destra e sinistra cambiano colonna, su e giu' la voce. Rete, accensione e aggiornamenti stanno nella schermata Impostazioni ---- */
var OC=[],oc=0,or=0,dett=false,grS=+load('subg',0)||0,camS=0,camT=0,GRN=['normale','grande','molto grande'];
var OI={siti:'<rect x="3" y="4" width="18" height="16" rx="3"/><path d="M3 9h18M6 6.500h.01M8.500 6.500h.01"/><path d="M10.500 12v5l4-2.500z"/>',via:'<path d="M4 7h16M10 7V4h4v3M6 7l1 13h10l1-13M10 11v5M14 11v5"/>',cam:'<rect x="3" y="7" width="12.500" height="10" rx="2.500"/><path d="M15.500 11l5.500-3v8l-5.500-3z"/><circle cx="9" cy="12" r="2"/>',yt:'<rect x="2.500" y="5.500" width="19" height="13" rx="4"/><path d="M10 9.200v5.600l5-2.800z"/>',brw:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c3 3 3 15 0 18M12 3c-3 3-3 15 0 18"/>',sub:'<rect x="3" y="5" width="18" height="14" rx="3"/><path d="M7 14h4M14 14h3M7 10.5h2M12 10.5h5"/>',aud:'<path d="M4 9.5v5h3.5L12 18.5v-13L7.500 9.500z"/><path d="M15.500 9a4.200 4.200 0 0 1 0 6M18 6.500a7.800 7.800 0 0 1 0 11"/>',qua:'<rect x="3" y="5" width="18" height="12" rx="2.500"/><path d="M9 20.500h6"/>',riv:'<path d="M4 12a8 8 0 1 0 2.600-5.900"/><path d="M4 4.500v4.200h4.200M12 8v4.400l3 1.800"/>',
 rete:'<path d="M8.500 15.500a5 5 0 0 1 7 0M5.500 12a9 9 0 0 1 13 0M2.500 8.600a13.400 13.400 0 0 1 19 0"/><circle cx="12" cy="19" r="1" fill="currentColor"/>',acc:'<path d="M12 3.500v8"/><path d="M7 6.500a7.500 7.500 0 1 0 10 0"/>',agg:'<path d="M20 12a8 8 0 1 1-2.600-5.900"/><path d="M20 4.500v4.200h-4.200"/>',app:'<rect x="4" y="4" width="6.500" height="6.500" rx="1.500"/><rect x="13.500" y="4" width="6.500" height="6.500" rx="1.500"/><rect x="4" y="13.500" width="6.500" height="6.500" rx="1.500"/><rect x="13.500" y="13.500" width="6.500" height="6.500" rx="1.500"/>',apk:'<path d="M12 3.500v11M7.500 10.500l4.500 4.500 4.500-4.500"/><path d="M4 17v2.500h16V17"/>',can:'<rect x="3" y="6" width="18" height="12" rx="2.500"/><path d="M8.500 21h7M8 2.800l4 3.200 4-3.200"/>',gui:'<rect x="3.500" y="4.500" width="17" height="15.500" rx="2.500"/><path d="M3.500 9.500h17M9 9.500V20M9 14.700h11.500"/>',fav:'<path d="M12 3.800l2.500 5.200 5.700.8-4.100 4 1 5.700-5.100-2.700-5.100 2.700 1-5.700-4.100-4 5.700-.8z"/>',imp:'<path d="M4 7h9M19 7h1M4 17h1M11 17h9"/><circle cx="16" cy="7" r="2.600"/><circle cx="8" cy="17" r="2.600"/>',info:'<circle cx="12" cy="12" r="8.500"/><path d="M12 11v5M12 7.800v.2"/>'};
function oIc(k){return'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">'+OI[k]+'</svg>'}
/* sopra il pannello e la barra i sottotitoli si alzano, per non finirci sotto */
function subPosto(){$('sub').className='g'+grS+(aperto==='opz'?' su':aperto==='bar'?MM?' me':' ba':'')}
function colonne(){var a=tracceA(),s=tracceS(),l=livelli(),C=[],c,i,x,f={},Q=[],sc=prQ==='auto'?'':clQ(+prQ),w=finestra(),d=w?w.z-w.a:0,re=ritardo(),fa=re>12?' Stai guardando '+durata(re)+' fa.':'';
 function col(k,t){c={k:k,t:t,v:[]};C.push(c)}
 function voce(n,on,fa,d){c.v.push({n:n,on:on,fa:fa,d:d||''})}
 if(d>35){col('riv','Rivedi');x=inizioProg();if(x)(function(x){voce('Rivedi dall\u2019inizio',null,function(){spostaA(x.p);toast('Riparte dall\u2019inizio');chiudi()},x.t)})(x);voce('Indietro 30 secondi',null,function(){indietro(30)},'Per risentire una frase.'+fa);if(d>150)voce('Scegli l\u2019orario',null,apriTempo,'Torna al momento che vuoi.'+fa);if(re>12)voce('Torna alla diretta',null,function(){inDiretta();chiudi()},trim(fa))}
 if(s.length){col('sub','Sottotitoli');voce('Spenti',!subT,function(){mettiS(null);prS='';okS=true;save('sub','')},'Nessun testo sullo schermo.');
  for(i=0;i<s.length;i++)(function(t){voce(t.n==='S\u00ec'?'Accesi':t.n,t.on,function(){mettiS(t);prS=t.n;okS=true;save('sub',prS)},'Il testo compare quando qualcuno parla. La scelta resta anche per gli altri canali.')})(s[i]);
  voce('Grandezza: '+GRN[grS],null,function(){grS=(grS+1)%3;save('subg',grS);subPosto();if(!subH||Date.now()<camT){camS=camT=Date.now()+3500;setTimeout(function(){if(Date.now()>=camT-50&&!subT){subH='';$('sub').innerHTML='';show('sub',0)}},3600)}},'Premi OK per ingrandire o rimpicciolire il testo.')}
 if(a.length>1){col('aud','Audio');for(i=0;i<a.length;i++)(function(t){voce(t.n,t.on,function(){h.audioTrack=t.i;prA=t.n;save('audio',prA)},t.n==='Audiodescrizione'?'Una voce racconta anche quello che si vede.':/^Lingua orig/.test(t.n)?'Le voci originali, senza doppiaggio.':'La scelta resta anche per gli altri canali.')})(a[i])}
 for(i=0;i<l.length;i++)if(l[i].h&&!f[x=clQ(l[i].h)]){f[x]=1;Q.push({n:x,h:l[i].h})}
 if(Q.length>1){col('qua','Qualit\u00e0');x=function(k){return function(){prQ=k;if(h)h.currentLevel=quale()}};voce('Automatica',!sc,x('auto'),'Si adatta da sola alla connessione.'+(v.videoHeight?' Adesso ricevi '+clQ(v.videoHeight)+'.':''));
  for(i=0;i<Q.length;i++)voce(Q[i].n,Q[i].n===sc,x(String(Q[i].h)),(Q[i].n==='SD'?'Si ferma di meno se la connessione \u00e8 lenta.':i===0?'La migliore di questo canale.':'Un po\u2019 pi\u00f9 leggera della migliore.')+' Vale finch\u00e9 non cambi canale.')}
 return C}
function apriOpz(k){var i;if(!cur)return;chiudi();OC=colonne();if(!OC.length)return apriMenu();aperto='opz';oc=0;for(i=0;i<OC.length;i++)if(OC[i].k===k)oc=i;or=scelta(OC[oc]);disOpz();show('opz',1);subPosto()}
function scelta(c){for(var i=0;i<c.v.length;i++)if(c.v[i].on)return i;return 0}
/* le tracce possono comparire mentre il pannello e' aperto: il cursore resta sulla colonna e sulla voce dov'era */
function disOpz(){var k=OC[oc]&&OC[oc].k,i,j,H='',c,n,a,p=prog(cur),q=ora(cur);OC=colonne();if(!OC.length)return chiudi();for(i=0;i<OC.length;i++)if(OC[i].k===k)oc=i;oc=Math.min(oc,OC.length-1);or=Math.max(0,Math.min(or,OC[oc].v.length-1));
 for(i=0;i<OC.length;i++){c=OC[i];n=c.v.length;a=i===oc?Math.max(0,Math.min(or-3,n-5)):Math.max(0,Math.min(scelta(c)-3,n-5));
  H+='<div class="oc'+(i===oc?' si':'')+'" style="left:'+(66+i*456)+'px"><h3>'+oIc(c.k)+c.t+(n>5?'<u>'+(i===oc?or+1+' di ':'')+n+'</u>':'')+'</h3>';
  for(j=a;j<Math.min(n,a+5);j++)H+='<div class="o'+(i===oc&&j===or?' f':'')+(c.v[j].on?' on':'')+'" data-c="'+i+'" data-r="'+j+'"><i>'+(c.v[j].on?'\u2713':'')+'</i>'+esc(c.v[j].n)+'</div>';H+='</div>'}
 $('oz').innerHTML=H;$('ozt').innerHTML='<b>'+esc(cur.name)+'</b>'+(q>=0?esc(p[q].t):'');$('ozh').innerHTML=esc(OC[oc].v[or].d)}
function muoviOpz(x,y){if(x){var n=Math.max(0,Math.min(OC.length-1,oc+x));if(n!==oc){oc=n;or=scelta(OC[oc])}}else or=Math.max(0,Math.min(OC[oc].v.length-1,or+y));disOpz()}
function okOpz(){var x=OC[oc]&&OC[oc].v[or];if(!x)return;x.fa();if(aperto==='opz'){disOpz();setTimeout(function(){if(aperto==='opz')disOpz()},150)}}

/* ---- Impostazioni: una riga per cosa, con scritto com'e' adesso e che cosa fa OK ---- */
var IL=[],ir=0;
function righeImp(){var R=[],a,o=conWifi()?netStato():null,av=appVecchia(),nv;
 function riga(k,t,s,b,fa,on){R.push({k:k,t:t,s:s,b:b,fa:fa,on:on})}
 if(zonaI==='app'){righeApp(riga);return R}
 if(o&&o.m!=='n')riga('rete','Rete',reNome()||'Collegata','Cambia rete Wi-Fi',function(){if(netStato().m==='s'){chiudi();netSistema()}else apriNet('reti')});else riga('rete','Rete',reNome()||'Collegata');
 if(window.NAT&&NAT.avvio){a=NAT.avvio();
  riga('acc','Apri TV Italia quando accendi il box',a===2?'Manca un permesso: premi OK per darlo.':a===3?'Il box ha bloccato l\u2019apertura: premi OK per risolvere.':a===4?'TV Italia \u00e8 la schermata iniziale del box.':a===1?'Quando accendi il box parte da sola.':'Adesso va aperta a mano.',a===2||a===3?'Sistema':'',function(){if(a===2||a===3)return mostraPasso(a);if(a===4){NAT.casa(false);return toast('TV Italia non \u00e8 pi\u00f9 la schermata iniziale')}NAT.impostaAvvio(a===0)},a===1||a===4);
  if(a===4)riga('app','Altre app del box','Per aprire le altre app installate.','Apri',function(){NAT.altreApp()})}
 else if(!window.NAT)riga('acc','Apri TV Italia quando accendi la TV','Si attiva dalla TV: Impostazioni, Sistema, Impostazioni avanzate, Esecuzione automatica ultima applicazione.');
 riga('agg','Aggiornamenti',agg?'Controllo in corso\u2026':'Versione '+(window.TVI_V||'')+quando()+'. Si aggiorna da sola.','Controlla ora',aggiornaTutto);
 if(window.NAT&&NAT.installa&&NAT.versione&&(window.NEG||!conBrowser())){nv=NAT.versione();riga('apk','App del box (APK)',instE?'Android non l\u2019ha installata (errore '+instE+'). La TV continua a funzionare con la '+nomeApp(nv)+'.':av?'C\u2019\u00e8 la '+nomeApp(LETTORE)+', tu hai la '+nomeApp(nv)+'. Installala quando vuoi: la TV si ferma un minuto.':'Hai la '+nomeApp(nv)+', l\u2019ultima. Puoi reinstallarla se qualcosa non va.',av?'Installa':'Reinstalla',lettoreNuovo);R[R.length-1].da=av}
 if(!window.NEG&&conBrowser())righeVecchia(riga);
 if(window.NEG)riga('app','App per il box','Browser, telecamere e YouTube. Sono a parte dalla TV: installi solo quelle che ti servono.','Apri',function(){apriImp('app')});
 if(window.NEG&&NEG.versione('it.tvitalia.box'))riga('via','Togli la TV Italia vecchia','Si chiama TV Italia Box. Toglila quando qui funziona tutto.','Togli',function(){NEG.togli()});
 riga('info','Dettagli tecnici',dett?(guidaE?'Guida TV: '+guidaE:guidaB?'Guida TV presa alle '+hm(guidaB):'Guida TV in arrivo')+'. Interruzioni '+blocchi+', cambi di qualit\u00e0 '+cambi+(h&&h.bandwidthEstimate?', rete '+(h.bandwidthEstimate/1e6).toFixed(1)+' Mb/s':'')+(window.NAT&&NAT.box?'. '+NAT.box():''):'Servono solo se qualcosa non va.',dett?'Nascondi':'Mostra',function(){dett=!dett});
 return R}
function apriImp(z){chiudi();zonaI=z==='app'?z:'';aperto='imp';dett=false;IL=righeImp();ir=0;while(ir<IL.length-1&&!IL[ir].fa)ir++;disImp();show('imp',1)}
function disImp(){var i,x,H='<h1>'+(zonaI?'App per il box':'Impostazioni')+'</h1>';IL=righeImp();ir=Math.min(ir,IL.length-1);
 for(i=0;i<IL.length;i++){x=IL[i];H+='<div class="im'+(i===ir?' f':'')+(x.fa?'':' no')+'" data-i="'+i+'">'+oIc(x.k)+(x.da?'<q></q>':'')+(x.fa?'<em'+(x.on===undefined||x.b?'':' class="sw'+(x.on?' on':'')+'"')+'>'+(x.on===undefined||x.b?x.b:'<s></s>')+'</em>':'')+'<b>'+esc(x.t)+'</b><span>'+esc(x.s)+'</span></div>'}
 $('imp').innerHTML=H+(IL.length>6?'':'<p>Indietro: torna '+(zonaI?'alle impostazioni':'alla TV')+'</p>');$('imp').className=IL.length>6?'fi':''}
function muoviImp(d){var n=ir;do n+=d;while(IL[n]&&!IL[n].fa);if(IL[n]){ir=n;disImp()}}
function okImp(){var x=IL[ir];if(!x||!x.fa)return;x.fa();if(aperto==='imp'){disImp();setTimeout(function(){if(aperto==='imp')disImp()},250)}}

/* ---- schermo ---- */
var mondoE=0,aperto='',col='li',gi=0,sel=0,L=[],barT=0,tT=0,gs=0;
function toast(s,ms){$('toast').innerHTML=esc(s);show('toast',1);clearTimeout(tT);tT=setTimeout(function(){show('toast',0)},ms||5000)}
function chiudi(){aperto='';MM=false;show('pan',0);show('gui',0);show('gv',0);show('opz',0);show('tmp',0);show('bar',0);show('pas',0);show('net',0);show('imp',0);show('siti',0);NV='';clearTimeout(barT);subPosto()}
var fpsN=0,fpsT=0;
/* risoluzione dal video, fps contati nei pezzi ricevuti (o dichiarati dal canale), velocita' dichiarata */
function qualita(){var o=[],l=null,f=0;try{if(motore&&h){l=h.levels&&h.levels[h.currentLevel];if(v.videoHeight)o.push(v.videoWidth+'\u00d7'+v.videoHeight);
  f=fpsT?fpsN/fpsT:(l&&l.attrs?parseFloat(l.attrs['FRAME-RATE'])||0:0);if(f>1)o.push(Math.round(f)+' fps');if(l&&l.bitrate)o.push((l.bitrate/1e6).toFixed(1).replace('.',',')+' Mb/s')}}catch(e){}
 var re=ritardo();if(re>12)o.unshift('Stai guardando '+durata(re)+' fa');
 $('qual').innerHTML=o.join(', ')}
setInterval(function(){if(aperto==='bar'){qualita();if(MM)disMenu()}},700);
function barra(){qualita();var t=Date.now()-ritardo()*1000,p=prog(cur),i=ora(cur,t);$('bar').className=(cur.num?'n'+String(cur.num).length:'')+(MM?' me':'');$('bn').innerHTML=(cur.num?'<i>'+cur.num+'</i>':'')+'<span>'+esc(cur.name)+(cur.p?', '+esc(nomeP(cur.p)):'')+(fav[cur.k]?'  \u2605':'')+'</span>';$('ora').innerHTML=hm(Date.now());
 if(i<0){$('bt').innerHTML=t<Date.now()-12000?'In differita':'In diretta';$('bf').style.width='0';$('bx').innerHTML=cur.p||cur.r?'':guidaOk?'Programmi non disponibili per questo canale':'Carico i programmi\u2026';return}
 $('bt').innerHTML=esc(p[i].t);$('bf').style.width=((t-p[i].s)/(p[i].f-p[i].s)*100)+'%';
 $('bx').innerHTML=hm(p[i].s)+' \u2013 '+hm(p[i].f)+(p[i+1]?'. Dopo: '+esc(p[i+1].t):'')}
function apriBarra(){if(!cur)return;chiudi();aperto='bar';barra();show('bar',1);subPosto();corregge([cur],18e4);barT=setTimeout(function(){if(aperto==='bar')chiudi()},5000)}
/* ---- il menu: OK sul canale apre la barra con un tasto per ogni cosa, sempre nello stesso ordine. Un tasto c'e' solo se il canale ha quella cosa ---- */
var MM=false,MV=[],mi=0,mH='',mDa=false,MT={riv:'Rivedi',sub:'Sottotitoli',aud:'Audio',qua:'Qualit\u00e0'};
function vociMenu(){var o=[],K=motore?colonne():[],i;function v(k,t,fa){o.push({k:k,t:t,fa:fa})}
 v('can','Canali',apriPan);v('gui','Guida TV',function(){apriGuida()});for(i=0;i<K.length;i++)(function(k){v(k,MT[k],function(){apriOpz(k)})})(K[i].k);
 if(window.SITI)v('siti','Siti',function(){apriSiti()});v('fav','Preferito',function(){preferito(cur)});v('imp','Impostazioni',function(){apriImp()});return o}
function disMenu(){var k=MV[mi]&&MV[mi].k,i,H='';MV=vociMenu();for(i=0;i<MV.length;i++)if(MV[i].k===k)mi=i;mi=Math.max(0,Math.min(mi,MV.length-1));
 for(i=0;i<MV.length;i++)H+='<div class="mv'+(i===mi?' f':'')+(MV[i].k==='fav'&&fav[cur.k]?' si':'')+'" data-m="'+i+'">'+oIc(MV[i].k)+(MV[i].k==='imp'&&mDa?'<q></q>':'')+MV[i].t+'</div>';if(H!==mH)$('bm').innerHTML=mH=H}
function apriMenu(){if(!cur)return apriPan();apriBarra();MM=true;MV=[];mi=0;mDa=daFare();disMenu();barra();subPosto();attesaMenu()}
function attesaMenu(){clearTimeout(barT);barT=setTimeout(function(){if(aperto==='bar')chiudi()},15000)}
function muoviMenu(d){mi=(mi+d+MV.length)%MV.length;disMenu();attesaMenu()}
function okMenu(){var x=MV[mi];attesaMenu();if(x)x.fa();if(aperto==='bar'&&MM)disMenu()}
function apriPan(){chiudi();aperto='pan';col='li';if(GRUPPI[gi]==='Locali'&&cur&&cur.g==='Locali'&&!paese&&zona(cur))paese='z:'+zona(cur).split('/')[0];else if(GRUPPI[gi]==='Locali'&&paese&&(!cur||cur.g!=='Locali'||!inZona(cur,paese)))paese='';L=lista(GRUPPI[gi]);if(cur&&L.indexOf(cur)<0&&!(L[0]&&L[0].paese)){if(cur.r)gi=GRUPPI.indexOf('Radio');else if(cur.p){gi=GRUPPI.indexOf('Mondo');paese=cur.p}else gi=0;L=lista(GRUPPI[gi])}sel=Math.max(0,L.indexOf(cur));disegna();show('pan',1);corregge(C,6e5)}
function radioRai(c){return/^rai /i.test(c.name)}
function disegna(){if(GRUPPI[gi]==='Radio')corregge(RA.filter(radioRai),6e5);if(GRUPPI[gi]==='Mondo'&&!W.length&&!mondoIn&&Date.now()-mondoE>20000){mondoE=Date.now();mondo()}var h='',i,c,p,o,k=L[sel]&&L[sel].k;L=lista(GRUPPI[gi]);for(i=0;i<L.length;i++)if(L[i].k===k){sel=i;break}
 sel=Math.max(0,Math.min(sel,L.length-1));
 for(i=0;i<GRUPPI.length;i++)h+='<div class="'+(i===gi?(col==='gr'?'f':'on'):'')+'">'+GRUPPI[i]+'</div>';$('gr').innerHTML=h;h='';
 var a=Math.max(0,Math.min(sel-4,L.length-RIGHE));
 for(i=a;i<Math.min(a+RIGHE,L.length);i++){c=L[i];p=prog(c);o=ora(c);
  h+='<div class="r'+(c===cur?' on':'')+(morto(c)?' x':'')+(i===sel&&col==='li'?' f':'')+'"><i>'+(c.num||'')+'</i><b>'+esc(c.name)+(fav[c.k]?' \u2605':'')+'</b><span>'+(c.paese?c.n+(c.n===1?' canale':' canali'):c.p&&!morto(c)?(c.s[0].geo?'Potrebbe funzionare solo dal suo paese':GRUPPI[gi]==='Mondo'?'In diretta':esc(nomeP(c.p))):morto(c)?'Ora non disponibile':sotto(c,o,p))+'</span>'+(o>=0&&!morto(c)&&!c.paese?'<u style="width:'+Math.round((Date.now()-p[o].s)/(p[o].f-p[o].s)*560)+'px"></u>':'')+'</div>'}
 dettaglio();
 $('li').innerHTML=(dentro()?'<div class="pt">'+esc(nomeP(paese))+'</div>':'')+h||'<div class="vuoto">'+(GRUPPI[gi]==='Preferiti'?'Nessun preferito. Tieni premuto OK su un canale per aggiungerlo.':GRUPPI[gi]==='Mondo'?(mondoIn?'Carico i canali dal mondo\u2026':'Canali non disponibili. Controlla la connessione.'):'Nessun canale.')+'</div>'}
/* il canale su cui ci si ferma, raccontato in grande a destra */
function dettaglio(){var c=col==='li'?L[sel]:null,p,o,h='';if(!c){$('det').innerHTML='';return}
 if(c.paese)h='<div><h1>'+esc(c.name)+'</h1><p>'+c.n+(c.n===1?' canale gratuito':' canali gratuiti')+'</p></div>';
 else{p=prog(c);o=ora(c);h=(c.num?'<i>'+c.num+'</i>':'')+'<div><p class="q">'+esc(c.name)+'</p><h1>'+(o<0?(morto(c)?'Ora non disponibile':'In diretta'):esc(p[o].t))+'</h1>'+(o<0?(c.p?'<p>'+esc(nomeP(c.p))+'</p>':''):'<p>'+hm(p[o].s)+' \u2013 '+hm(p[o].f)+'</p>'+(p[o+1]?'<p>Dopo: '+esc(p[o+1].t)+'</p>':''))+'</div>'}
 $('det').innerHTML=h}
/* ---- guida TV completa: canali in riga, ore in colonna, una settimana ---- */
var GC=[],gv={t:0,r:0,x:0,d:-1},GW=9e6,GL=1500,GR=7,GIORNI=['Domenica','Luned\u00ec','Marted\u00ec','Mercoled\u00ec','Gioved\u00ec','Venerd\u00ec','Sabato'];
function mezz(t){return Math.floor(t/18e5)*18e5}
function giorno(t){var a=ita(Date.now()),b=ita(t),n=Math.floor(b.getTime()/864e5)-Math.floor(a.getTime()/864e5);return n===0?'Oggi':n===1?'Domani':n===-1?'Ieri':GIORNI[b.getUTCDay()]+' '+b.getUTCDate()}
function giorni(){var o=[{n:'Adesso',t:Date.now()}],m=0,i,p,d;for(i=0;i<GC.length;i++){p=prog(GC[i]);if(p.length)m=Math.max(m,p[p.length-1].f)}
 for(i=0;i<8;i++){d=alleOre(Date.now(),i,21,10);if(d<Date.now())continue;if(d>m)break;o.push({n:i===0?'Stasera':giorno(d),t:d})}return o}
function alle(c,t){var p=prog(c),i;for(i=0;i<p.length;i++)if(p[i].f>t)return i;return p.length-1}
/* la guida mostra i canali della categoria in cui si e' (Bambini, Musica, Campania, Radio...), a partire da quello evidenziato o acceso */
var GSR=[],GNO='';
function sorgente(da){var g=GRUPPI[gi],l=da?L:lista(g);if(!da&&cur&&cur.r){g='Radio';l=RA}else if(!da&&(!l.length||l[0].paese||l.indexOf(cur)<0)){g='Tutti';l=lista(g)}GSR=l.slice();GNO=(g==='Locali'||g==='Mondo')&&paese?nomeP(paese):g}
/* tutti i canali dell'elenco, anche quelli di cui nessuno pubblica i programmi */
function apriGuida(da){var c=da?L[sel]:cur,i,n=0;sorgente(da);for(i=0;i<GSR.length;i++)if(prog(GSR[i]).length)n++;if(!GSR.length||!n&&!guidaOk&&!guidaB)return toast('Carico la guida TV, un momento\u2026');GC=GSR;
 if(GNO==='Radio')corregge(GSR,6e5);
 chiudi();aperto='guida';gv={t:mezz(Date.now()),r:Math.max(0,GC.indexOf(c)),x:Date.now(),d:-1,m:0,c:c};disGuida();show('gv',1);if(GNO!=='Radio')corregge(GSR.concat(C),6e5)}
function disGuida(){var c=GC[gv.r],p=prog(c),fi=alle(c,gv.x),q=p[fi],n=Date.now(),h='',i,j,a,l,s,f,G=giorni(),on=q&&q.s<=n&&q.f>n,k0;if(!q||q.f<=gv.t||q.s>=gv.t+GW)q=null;
 h=!q?'<div id="g1">'+esc(c.name)+'</div><div id="g2">'+(p.length?'Programmi non ancora pubblicati per '+giorno(gv.t+36e5).toLowerCase():'Programmi non disponibili per questo canale')+'</div><div id="g4">'+hm(n)+'</div><div id="g5">'+(p.length?'':'OK: guarda ora')+'</div><div id="g6">':'<div id="g1">'+esc(q.t)+'</div><div id="g2">'+(c.num?c.num+'  ':'')+esc(c.name)+', '+giorno(q.s).toLowerCase()+' '+hm(q.s)+' \u2013 '+hm(q.f)+(q.c?', '+esc(q.c.toLowerCase()):'')+'</div><div id="g3">'+(q.e?esc(q.e)+'. ':'')+esc(q.d||'')+'</div><div id="g4">'+hm(n)+'</div><div id="g5">'+(gv.d>=0?'Destra e sinistra: giorno. Gi\u00f9: programmi':on?'OK: guarda ora':q.f<=n?'Gi\u00e0 andato in onda':'Inizia '+giorno(q.s).toLowerCase()+' alle '+hm(q.s))+'</div><div id="g7" class="re'+(RE.t==='niente'?' ko':'')+'">'+reHtml()+'</div><div id="g6">';
 j=0;for(i=0;i<G.length;i++)if(gv.t+GW*.35>=G[i].t-6e5&&(i>0||gv.t<n+36e5))j=i;if(gv.t<=n&&gv.t+GW>n)j=0;for(i=0;i<G.length;i++)h+='<span class="'+(i===gv.d?'f':i===j?'on':'')+'">'+G[i].n+'</span>';h+='</div>';

 h+='<div class="gn">'+esc(GNO)+'</div>'; for(i=0;i<5;i++)h+='<div class="gt" style="left:'+(348+i*GL/5)+'px">'+hm(gv.t+i*18e5)+'</div>';
 a=Math.max(0,Math.min(gv.r-3,GC.length-GR));for(i=a;i<Math.min(a+GR,GC.length);i++){l=GC[i];h+='<div class="gr" style="top:'+(424+(i-a)*88)+'px"><i>'+(l.num||'')+'</i><em>'+esc(l.name)+'</em>';p=prog(l);k0=0;
  for(j=Math.max(0,alle(l,gv.t));j<p.length&&p[j].s<gv.t+GW;j++){if(p[j].f<=gv.t)continue;s=Math.max(0,(p[j].s-gv.t)/GW*GL);f=Math.min(GL,(p[j].f-gv.t)/GW*GL);if(f-s<14)continue;k0++;h+='<div class="gc'+(i===gv.r&&j===fi&&gv.d<0?' f':p[j].s<=n&&p[j].f>n?' on':'')+'" style="left:'+Math.round(348+s)+'px;width:'+Math.round(f-s-6)+'px">'+(f-s>70?'<b>'+esc(p[j].t)+'</b>'+(f-s>150?'<u>'+hm(p[j].s)+'</u>':''):'')+'</div>'}if(!k0)h+='<div class="gc no'+(i===gv.r&&gv.d<0?' f':'')+'" style="left:348px;width:'+(GL-6)+'px"><b>'+(p.length?'Programmi non ancora pubblicati':'Programmi non disponibili')+'</b></div>';h+='</div>'}
 if(n>gv.t&&n<gv.t+GW)h='<div id="gn" style="left:'+Math.round(348+(n-gv.t)/GW*GL)+'px"></div>'+h;$('gv').innerHTML=h}
function muoviGuida(dx,dy){gv.m=1;var c=GC[gv.r],p=prog(c),G,i;
 if(gv.d>=0){if(dx){G=giorni();gv.d=Math.max(0,Math.min(G.length-1,gv.d+dx));gv.x=G[gv.d].t;gv.t=mezz(gv.x)-(gv.d?18e5:0)}else if(dy>0)gv.d=-1;return disGuida()}
 if(dy){if(gv.r+dy<0){gv.d=0;G=giorni();for(i=0;i<G.length;i++)if(gv.x>=G[i].t-6*36e5)gv.d=i;if(gv.x<Date.now()+36e5)gv.d=0}else gv.r=Math.min(GC.length-1,gv.r+dy);gv.x=Math.max(gv.x,gv.t+6e4);return disGuida()}
 if(!p.length){gv.t=Math.max(mezz(Date.now()),Math.min(Date.now()+6*864e5,gv.t+dx*36e5));gv.x=Math.max(gv.t+6e4,Date.now());return disGuida()}
 i=alle(c,gv.x);if(p[i].f<=gv.t&&dx<0)dx=0;i+=dx;if(i<0||i>=p.length)return;gv.x=p[i].s+6e4;if(p[i].s<gv.t){if(p[i].f>gv.t&&dx<0&&gv.t>p[i].s)gv.t=mezz(p[i].s)}if(p[i].f<=gv.t||p[i].s<gv.t)gv.t=mezz(p[i].s);if(p[i].s>=gv.t+GW-24e5)gv.t=mezz(p[i].s)-36e5;disGuida()}
function okGuida(){if(gv.d>=0){gv.d=-1;return disGuida()}var c=GC[gv.r],q=prog(c)[alle(c,gv.x)],n=Date.now();if(!q){chiudi();if(c!==cur||!motore)vai(c);else apriBarra();return}if(q.f<=gv.t||q.s>=gv.t+GW)return;if(q.s<=n&&q.f>n){chiudi();if(c!==cur||!motore)vai(c);else apriBarra()}else toast(q.f<=n?'Questo programma \u00e8 gi\u00e0 finito':q.t+': '+giorno(q.s).toLowerCase()+' alle '+hm(q.s)+' su '+c.name)}
setInterval(function(){if(aperto==='guida')disGuida()},6e4);
function apriGui(){if(!cur)return;chiudi();aperto='gui';gs=Math.max(0,ora(cur));disGui();show('gui',1)}
function disGui(){var p=prog(cur),h='',i,a,t=Date.now();$('gh').innerHTML=esc(cur.name);gs=Math.max(0,Math.min(gs,p.length-1));a=Math.max(0,Math.min(gs-3,p.length-GRIGHE));
 for(i=a;i<Math.min(a+GRIGHE,p.length);i++)h+='<div class="p'+(i===gs?' f':'')+'"><i>'+hm(p[i].s)+'</i><b>'+esc(p[i].t)+'</b><span>'+(p[i].s<=t&&p[i].f>t?'In onda, fino alle ':'Fino alle ')+hm(p[i].f)+'</span></div>';
 $('gl').innerHTML=h||'<div class="vuoto">Programmi non disponibili per questo canale.</div>'}
function preferito(c){if(!c)return;if(fav[c.k])delete fav[c.k];else fav[c.k]=1;save('fav',fav);toast(c.name+(fav[c.k]?' aggiunto ai preferiti':' tolto dai preferiti'));if(aperto==='pan')disegna();if(aperto==='bar')barra()}
function salta(d){var l=cur&&cur.r?RA:cur&&cur.p?diPaese(cur.p):lista(GRUPPI[gi]),i,n;if(l.indexOf(cur)<0)l=lista('Tutti');if(!l.length)return;i=l.indexOf(cur);for(n=0;n<l.length;n++){i=(i+d+l.length)%l.length;if(!morto(l[i]))break}vai(l[i])}

/* ---- Siti: il foglio Google di chi gestisce la TV, i link mandati dal telefono, quelli salvati qui. Li apre il browser interno ---- */
var SD={},SL=[],siS=0,avvT=0,avvDa=0,AV=null;
function vociSiti(){var R=[];function gr(g,l,x,s){for(var i=0;l&&i<l.length;i++)(function(y){R.push({g:i?'':g,t:y.n,s:s?s(y):y.u.replace(/^https?:\/\/(www\.)?/,'').replace(/\/$/,''),u:y.u,x:x,fa:function(){SITI.apri(y.u,y.n)}})})(l[i])}
 gr('Mandati dal telefono',(SD.mandati||[]).slice(0,4),1,function(y){return(y.da?'Da '+y.da+', ':'')+giorno(y.d).toLowerCase()+' alle '+hm(y.d)});gr('I tuoi siti',SD.siti);gr('Aggiunti qui',SD.aggiunti,1);
 R.push({g:'Altro',t:'Scrivi un indirizzo',s:'Oppure una parola da cercare',fa:function(){SITI.scrivi()}});
 R.push({t:'Adblock '+(SD.adblock?'acceso':'spento'),s:SD.adblock?'La pubblicit\u00e0 \u00e8 bloccata. I popup restano bloccati sempre':'I popup restano bloccati lo stesso',fa:function(){SITI.adblock(!SD.adblock);leggiSiti()}});
 if((SD.aggiunti||[]).length+(SD.mandati||[]).length)R.push({t:'Togli tutti i preferiti',s:SD.siti&&SD.siti.length?'Quelli aggiunti qui e mandati dal telefono. Il foglio Google non cambia':'Quelli aggiunti qui e mandati dal telefono',fa:togliTutti});
 if(SITI.nomeTv)R.push({t:SD.nome?'Questa TV si chiama '+SD.nome:'Dai un nome a questa TV',s:'Si legge sul telefono, per non sbagliare TV',fa:function(){SITI.nomeTv()}});
 R.push({t:'Scollega i telefoni',s:'Cambia il QR: chi l\u2019ha inquadrato prima non manda pi\u00f9 niente',fa:function(){if(Date.now()-scT>4000){scT=Date.now();return toast('Premi ancora OK per cambiare il QR')}scT=0;SITI.nuovoCodice();leggiSiti();toast('QR nuovo. Inquadralo di nuovo dal telefono')}});return R}
var scT=0,tuT=0;
function leggiSiti(){try{SD=JSON.parse(SITI.siti())}catch(e){SD={}}disSiti()}
function telefoni(){var t=SD.telefoni||[],n=t.map(function(x){return x.n||'un telefono'});return n.length?'<i>'+(n.length>1?'Telefoni abbinati: ':'Abbinato: ')+esc(n.slice(0,3).join(', '))+(n.length>3?' e altri '+(n.length-3):'')+'</i>':''}
function apriSiti(){chiudi();aperto='siti';siS=0;leggiSiti();show('siti',1);SITI.rileggi()}
function disSiti(){var i,x,H='<h1>Siti</h1><div id="sl"><div id="sm">',k=SL[siS]&&SL[siS].t,y=0,sy=0;SL=vociSiti();siS=Math.max(0,Math.min(siS,SL.length-1));
 for(i=0;i<SL.length;i++){x=SL[i];if(x.g){H+='<h2>'+x.g+'</h2>';y+=i?92:62}if(i===siS)sy=y;H+='<div class="sr'+(i===siS?' f':'')+'" data-s="'+i+'"><b>'+esc(x.t)+'</b><span>'+esc(x.s)+'</span></div>';y+=112}
 $('siti').innerHTML=H+'</div></div><div id="sq"><div id="sqr">'+(SD.qr||'')+'</div><b>'+(SD.nome?'Abbina a '+esc(SD.nome):'Abbina il telefono')+'</b><span>Inquadra il QR con la fotocamera. Quello che mandi arriva solo a questa TV, anche da fuori casa.</span>'+telefoni()+(SD.guasto?'<em>Ultima chiusura da sola: '+esc(SD.guasto)+'</em>':'')+(SD.errore?'<em>'+esc(SD.errore)+'</em>':SD.foglio?'<i>Foglio collegato</i>':'')+'</div><p>'+(SL[siS].x?'Tieni premuto OK per toglierlo dalla lista':'Indietro: torna alla TV')+'</p>';
 var a=812;$('sm').style.top=-Math.max(0,Math.min(sy-300,y-a))+'px'}
function muoviSiti(d){siS=(siS+d+SL.length)%SL.length;disSiti()}
function okSiti(){var x=SL[siS];if(x)x.fa()}
function togliTutti(){if(Date.now()-tuT>4000){tuT=Date.now();return toast('Premi ancora OK per toglierli tutti')}tuT=0;(SD.aggiunti||[]).concat(SD.mandati||[]).forEach(function(y){SITI.togli(y.u)});siS=0;leggiSiti();toast('Preferiti tolti')}
function togliSito(){var x=SL[siS];if(!x||!x.x)return;SITI.togli(x.u);leggiSiti();toast('Tolto dalla lista')}
/* un sito mandato dal telefono: un riquadro piccolo in un angolo, il canale continua. Si apre solo con OK */
function avviso(){var x;if(!window.SITI)return;try{x=JSON.parse(SITI.avviso()||'null')}catch(e){x=null}if(!x)return avvVia();if(AV&&AV.i===x.i)return;AV=x;avvDa=Date.now();$('avv').innerHTML='<span>'+(x.da?esc(x.da)+' ti manda':'Ti hanno mandato')+'</span><b>'+esc(x.n)+'</b><i>OK: apri. Indietro: dopo</i>';show('avv',1);clearTimeout(avvT);avvT=setTimeout(function(){avvVia(1)},180000)}
function avvVia(visto){if(!AV)return false;AV=null;clearTimeout(avvT);show('avv',0);if(visto)SITI.visto();return true}
function avvOk(){if(!AV||aperto&&!(aperto==='bar'&&!MM)||Date.now()-avvDa<800)return false;var x=AV;avvVia(1);chiudi();SITI.apri(x.u,x.n);return true}
/* NATS e' anche il segnale del lettore del box (nativo.js), che porta sempre i suoi numeri: quello va lasciato passare, senno' il canale sembra fermo e lo schermo resta nero */
var STATO=window.NATS;window.NATS=function(o){if(o)return STATO&&STATO(o);if(aperto==='siti')leggiSiti();avviso()};
if(window.SITI){setTimeout(avviso,4000);setInterval(function(){if(!document.hidden)SITI.rileggi()},36e5)}

/* ---- telecomando ---- */
var cifre='',nT=0;
function cifra(n){cifre=(cifre+n).slice(-3);$('num').innerHTML=cifre;show('num',1);clearTimeout(nT);nT=setTimeout(function(){var n=+cifre,i,c=null;cifre='';show('num',0);
 for(i=0;i<C.length;i++)if(C[i].num===n&&(!c||(spento(c)&&!spento(C[i]))))c=C[i];if(c){chiudi();vai(c)}else toast('Nessun canale con il numero '+n)},1500)}
function ok(){if(avvOk())return;if(aperto==='siti')okSiti();else if(aperto==='pan'){if(col==='gr'){col='li';sel=0;disegna()}else if(L[sel]&&L[sel].paese){paese=L[sel].paese;sel=0;L=[];disegna()}else if(L[sel]){var c=L[sel];chiudi();if(c!==cur||!motore)vai(c);else apriBarra()}}
 else if(aperto==='guida')okGuida();else if(aperto==='gui')chiudi();else if(aperto==='opz')okOpz();else if(aperto==='imp')okImp();else if(aperto==='tempo')daQui();else if(aperto==='passo')passoOk();else if(aperto==='rete')netOk();else if(aperto==='bar'&&MM)okMenu();else apriMenu()}
function suPaesi(){var p='p:'+paese,i;paese='';L=lista(GRUPPI[gi]);sel=0;for(i=0;i<L.length;i++)if(L[i].k===p)sel=i;disegna()}
function muovi(d){if(col==='gr'){paese='';gi=(gi+d+GRUPPI.length)%GRUPPI.length;sel=0;L=[]}else if(L.length)sel=(sel+d+L.length)%L.length;disegna()}
var chiT=0;
var okT=0,okGiu=false,okLungo=false;
document.addEventListener('keydown',function(e){var k=e.keyCode;
 if(k===13){if(!okGiu){okGiu=true;okLungo=false;okT=setTimeout(function(){if(aperto==='rete'||aperto==='opz'||aperto==='imp')return;okLungo=true;if(aperto==='siti')return togliSito();var c=aperto==='pan'&&col==='li'?L[sel]:cur;if(!c||!c.paese)preferito(c)},800)}e.preventDefault();return}
 if(aperto==='rete'){netTasto(k);e.preventDefault();return}
 if(aperto==='passo'&&k!==10009&&k!==27&&k!==8)return;
 if((k===48||k===96)&&aperto==='imp'){dett=!dett;disImp();if(e.preventDefault)e.preventDefault();return}
 if(k>=48&&k<=57){cifra(k-48);return}
 if(k>=96&&k<=105){cifra(k-96);return}
 var usato=true;
 if(k===38||k===40){var d=k===38?-1:1;if(aperto==='pan')muovi(d);else if(aperto==='siti')muoviSiti(d);else if(aperto==='guida')muoviGuida(0,d);else if(aperto==='gui'){gs+=d;disGui()}else if(aperto==='opz')muoviOpz(0,d);else if(MM)attesaMenu();else if(aperto==='imp')muoviImp(d);else if(aperto==='tempo'){if(d>0){clearTimeout(tmpT);tmpP=0;inDiretta();riposo()}}else salta(d)}
 else if((k===427||k===428)&&aperto==='guida'){gv.r=Math.max(0,Math.min(GC.length-1,gv.r+(k===427?GR:-GR)));disGuida()}
 else if(k===427)salta(1);else if(k===428)salta(-1);
 else if(MM&&(k===37||k===39))muoviMenu(k===37?-1:1);
 else if(aperto==='guida'&&(k===37||k===39))muoviGuida(k===37?-1:1,0);
 else if(aperto==='tempo'&&(k===37||k===39))passoTempo(k===37?-1:1);
 else if(aperto==='siti'&&(k===37||k===39));
 else if(aperto==='opz'&&(k===37||k===39))muoviOpz(k===37?-1:1,0);else if(aperto==='imp'&&(k===37||k===39));
 else if(k===37){if(aperto==='pan'){if(col==='li'&&dentro())suPaesi();else{col='gr';disegna()}}else if(aperto==='gui')chiudi();else apriPan()}
 else if(k===39){if(aperto==='pan'){if(col==='gr'){col='li';disegna()}else if(L[sel]&&L[sel].paese)ok();else if(L[sel])apriGuida(1);else chiudi()}else if(aperto!=='gui')apriGuida()}
 else if(k===10073)apriPan();else if(k===457)apriBarra();else if(k===458)aperto==='guida'?chiudi():apriGuida(aperto==='pan'&&L[sel]&&!L[sel].paese);
 else if(k===404||k===10135)aperto==='opz'||aperto==='imp'||aperto==='siti'||MM?chiudi():apriMenu();
 else if(k===405)sposta(-0.1);else if(k===406)sposta(0.1);
 else if(k===403){if(!(aperto==='pan'&&col==='li'&&L[sel]&&L[sel].paese))preferito(aperto==='pan'&&col==='li'?L[sel]:cur)}
 else if(k===10009||k===27||k===8){if(!aperto&&avvVia(1));else if(aperto==='pan'&&dentro()&&col==='li')suPaesi();else if(aperto==='passo')apriImp();else if(aperto==='imp'&&zonaI){apriImp();while(IL[ir+1]&&IL[ir].t!=='App per il box')ir++;disImp()}else if(aperto){chiudi();chiT=Date.now()}else if(Date.now()-chiT<1500);else if(prima)vai(prima);else esci()}
 else usato=false;
 if(usato)e.preventDefault()});
document.addEventListener('keyup',function(e){if(e.keyCode!==13)return;clearTimeout(okT);if(okGiu&&!okLungo)ok();okGiu=false});
function esci(){try{ferma();tizen.application.getCurrentApplication().exit()}catch(e){}}
var T=['0','1','2','3','4','5','6','7','8','9','ChannelUp','ChannelDown','ChannelList','Info','Guide','ColorF0Red','ColorF1Green','Tools','ColorF2Yellow','ColorF3Blue'],i;
for(i=0;i<T.length;i++)try{tizen.tvinputdevice.registerKey(T[i])}catch(e){}
try{webapis.appcommon.setScreenSaver(webapis.appcommon.AppCommonScreenSaverState.SCREEN_SAVER_OFF)}catch(e){}
function vis(){if(document.hidden||document.webkitHidden)ferma();else if(cur&&!motore){tentati=0;avvia(si);if(Date.now()-listeT>36e5)aggiorna();if(!guidaB||Date.now()-guidaB>6*36e5)guida()}}
document.addEventListener('visibilitychange',vis);document.addEventListener('webkitvisibilitychange',vis);
setInterval(function(){if(Date.now()-listeT>6*36e5)aggiorna();if(Date.now()-guidaT>12*36e5)guida()},30*6e4);

applica();cur=trova(load('last',''))||C[0];if(cur)vai(cur);
(function(){var n=window.TVI_V||0,x=load('vers',2);if(n>x)setTimeout(function(){toast('TV Italia si \u00e8 aggiornata: versione '+n)},5000);if(n!==x){save('vers',n);save('versd',Date.now())}})();
aggiorna();setTimeout(guida,Date.now()-guidaB<20*36e5?45000:8000);setTimeout(controlla,12e4);setTimeout(function(){if(Date.now()-mondoT>12*36e5)mondo()},25000);
})();
