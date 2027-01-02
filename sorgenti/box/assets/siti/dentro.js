/* gira in ogni pagina e in ogni riquadro del browser interno: nasconde la pubblicita', dice dove porta il link premuto e mette il video in primo piano */
(function(){'use strict';
var T='@T@',P=window['@P@'];if(!P||window[T])return;try{delete window['@P@']}catch(e){}
var D=document,IO=Math.random().toString(36).slice(2),RAD=[],su=null,salvati=[],fogli=[],alto=window.top===window,detto='',tic=0;
Object.defineProperty(window,T,{value:comando,enumerable:false});

/* ---- i formati che questo box sa leggere solo col processore vanno a scatti: il sito crede che non ci siano e manda H.264 ---- */
(function(){var NO='@NO@'.split(' ').filter(Boolean);if(!NO.length)return;var R=new RegExp('('+NO.join('|')+')','i'),M=window.MediaSource,K=window.ManagedMediaSource,H=window.HTMLMediaElement,C=navigator.mediaCapabilities,f;
 [M,K].forEach(function(X){if(!X||!X.isTypeSupported)return;var v=X.isTypeSupported;X.isTypeSupported=function(t){return R.test(t)?false:v.call(X,t)}});
 if(H){f=H.prototype.canPlayType;H.prototype.canPlayType=function(t){return R.test(t)?'':f.call(this,t)}}
 if(C&&C.decodingInfo){var d=C.decodingInfo.bind(C);C.decodingInfo=function(o){return o&&o.video&&R.test(o.video.contentType||'')?Promise.resolve({supported:false,smooth:false,powerEfficient:false,keySystemAccess:null}):d(o)}}})();

/* ---- pubblicita' nascosta ---- */
var foglio=null;
function regole(t){if(!t)return;var r=t.split('\n'),i;try{if(!foglio)foglio=new CSSStyleSheet();for(i=0;i<r.length;i++)if(r[i])try{foglio.insertRule(r[i],foglio.cssRules.length)}catch(e){}attacca(D,foglio)}
 catch(e){var s=D.createElement('style');s.textContent=t;(D.head||D.documentElement).appendChild(s)}}
function attacca(d,f){if(d.adoptedStyleSheets&&d.adoptedStyleSheets.indexOf(f)<0)d.adoptedStyleSheets=[].concat.apply([],[Array.prototype.slice.call(d.adoptedStyleSheets),[f]])}
function stacca(d,f){if(d.adoptedStyleSheets)d.adoptedStyleSheets=Array.prototype.filter.call(d.adoptedStyleSheets,function(x){return x!==f})}
var noti=Object.create(null),nuovi=[],attesa=0;
function nome(x){if(!noti[x]){noti[x]=1;if(/^[.#][\w-]+$/.test(x))nuovi.push(x)}}
function guarda(e){var i,c;if(e.id)nome('#'+e.id);c=e.classList;if(c)for(i=0;i<c.length;i++)nome('.'+c[i])}
function manda(){attesa=0;if(!nuovi.length)return;var n=nuovi;nuovi=[];try{regole(P.nomi(location.href,JSON.stringify(n)))}catch(e){}}
function tutti(n){if(n.nodeType!==1)return;guarda(n);var l=n.getElementsByTagName('*'),i;for(i=0;i<l.length;i++)guarda(l[i])}
function poi(){if(!attesa&&nuovi.length)attesa=setTimeout(manda,250)}
try{regole(P.stile(location.href))}catch(e){}
new MutationObserver(function(m){var i,j;if(su)return;for(i=0;i<m.length;i++){if(m[i].type==='attributes')guarda(m[i].target);else for(j=0;j<m[i].addedNodes.length;j++)tutti(m[i].addedNodes[j])}poi()}).observe(D,{childList:true,subtree:true,attributes:true,attributeFilter:['class','id']});
if(D.documentElement){tutti(D.documentElement);poi()}

/* ---- il link premuto davvero: un rinvio verso un altro sito che non era quel link si ferma ---- */
window.addEventListener('click',function(e){if(!e.isTrusted)return;var p=e.composedPath?e.composedPath():[],i,h='';for(i=0;i<p.length;i++)if(p[i].tagName==='A'&&p[i].href){h=String(p[i].href);break}try{P.clic(h)}catch(x){}},true);

/* ---- riquadri che scorrono dentro la pagina: si dice al telecomando se sotto il puntatore ce n'e' uno che puo' ancora andare su o giu'.
   1 su e 2 giu': il puntatore e' vicino a quel bordo. 4 e 8: e' proprio sul bordo ---- */
var px=-1,py=-1,sotto=null,rq=0,rt=0;
function riquadro(){rt=0;var n=0,e=sotto,R=D.scrollingElement||D.documentElement,b,r,a,z,k,o,su1,giu1;
 for(;e&&px>=0;e=e===R?null:genitore(e)){var q=e===R;if(!q&&e===D.body&&getComputedStyle(D.documentElement).overflowY==='visible')continue;if(q&&alto)break;
  k=e.scrollHeight-e.clientHeight;if(k<4)continue;o=getComputedStyle(e).overflowY;if(q?o==='hidden':!/auto|scroll|overlay/.test(o))continue;
  r=q?{top:0,bottom:innerHeight}:e.getBoundingClientRect();a=Math.max(0,r.top);b=Math.min(innerHeight,r.bottom);z=Math.min(70,(b-a)/4);su1=e.scrollTop>1;giu1=e.scrollTop<k-1;
  if(!(n&1)&&su1&&py<a+z)n|=1|(py<a+18?4:0);if(!(n&2)&&giu1&&py>b-z)n|=2|(py>b-18?8:0);if(n)break}
 if(n!==rq){rq=n;try{P.riquadro(IO,n)}catch(x){}}}
function ripensa(){if(!rt)rt=setTimeout(riquadro,60)}
window.addEventListener('mousemove',function(e){if(!e.isTrusted||su)return;px=e.clientX;py=e.clientY;sotto=e.composedPath?e.composedPath()[0]:e.target;if(sotto&&sotto.nodeType!==1)sotto=null;riquadro()},true);
window.addEventListener('scroll',function(){if(px>=0)ripensa()},true);
D.addEventListener('mouseleave',function(e){if(e.target===D||e.target===D.documentElement){px=-1;sotto=null;riquadro()}},true);

/* ---- i video, anche quelli dentro i componenti chiusi ---- */
try{var as=Element.prototype.attachShadow;Element.prototype.attachShadow=function(){var r=as.apply(this,arguments);RAD.push(r);if(foglio)try{attacca(r,foglio)}catch(e){}return r}}catch(e){}
function cerca(q){var o=Array.prototype.slice.call(D.querySelectorAll(q)),i;for(i=0;i<RAD.length;i++)if(RAD[i].host.isConnected)o=o.concat(Array.prototype.slice.call(RAD[i].querySelectorAll(q)));return o}
function va(v){return !v.paused&&!v.ended&&v.readyState>1}
function conta(v){var r=v===su?{width:innerWidth,height:innerHeight}:v.getBoundingClientRect(),d=v.duration;return{a:Math.round(r.width*r.height),l:Math.round(r.width),v:va(v),m:v.muted||v.volume===0,d:d===Infinity?-1:isNaN(d)?0:Math.round(d),g:v.loop,s:v===su}}
function punti(c){return(c.v?4:0)+(c.v&&!c.m?3:0)+(c.d<0||c.d>600?1.5:0)+(c.g?-2:0)+Math.min(1,c.a/4e5)}
function meglio(){var l=cerca('video'),b=null,p=-9,i,c,x;for(i=0;i<l.length;i++){c=conta(l[i]);if(c.a<2e4&&!c.v)continue;x=punti(c);if(x>p){p=x;b=l[i]}}return b}
/* la domanda sui cookie, dei servizi piu' usati: finche' c'e' non si copre */
var COOKIE='.fc-consent-root .fc-dialog,#onetrust-banner-sdk,#onetrust-pc-sdk,#didomi-popup,.didomi-popup-container,#didomi-notice,#iubenda-cs-banner,.qc-cmp2-container,#qc-cmp2-container,#CybotCookiebotDialog,[id^="sp_message_container"],#usercentrics-root,#cmpbox,#cmpwrapper,#sd-cmp,.cmp-root-container,#gdpr-consent-tool-wrapper,#rai-cookie-policy,.cky-consent-container,#cookiescript_injected,#CXQnmb,form[action*="consent.google"],form[action*="consent.youtube"]';
function domanda(){if(!alto||su)return false;var l=cerca(COOKIE),i,r,s;for(i=0;i<l.length;i++){s=getComputedStyle(l[i]);if(s.display==='none'||s.visibility==='hidden'||+s.opacity===0)continue;if(l[i].id==='usercentrics-root'||l[i].id==='cmpwrapper')return !!l[i].shadowRoot&&l[i].shadowRoot.childElementCount>0;r=l[i].getBoundingClientRect();if(r.width>150&&r.height>40&&r.bottom>0&&r.top<innerHeight)return true}return false}
/* immagini al secondo, quante se ne perdono e quante volte il video resta senza dati: serve per l'uscita a 50 Hz, e si legge tenendo premuto OK */
var mis=null;
function misura(v){var q=v.getVideoPlaybackQuality&&v.getVideoPlaybackQuality(),t=performance.now(),n;if(!q)return'';if(!mis||mis.v!==v){mis={v:v,n:0,d:'',f:0};v.addEventListener('waiting',function(){if(mis&&mis.v===v&&!v.seeking){mis.f++;mis.n=0}})}
 n=q.totalVideoFrames-mis.n;if(!mis.n||n<0){mis.n=q.totalVideoFrames;mis.p=q.droppedVideoFrames;mis.t=t;return mis.d}
 if(t-mis.t>9000&&n>0){mis.d=v.videoWidth+'x'+v.videoHeight+' '+Math.round((q.droppedVideoFrames-mis.p)*100/n)+' '+mis.f+' '+(n*1000/(t-mis.t)/(v.playbackRate||1)).toFixed(1);mis.n=0}return mis.d}
function giro(){tic++;
 /* col video gia' davanti si tocca la pagina il meno possibile, perche' ogni ricerca puo' costare uno scatto */
 if(su&&su.isConnected&&su.tagName==='VIDEO'&&va(su)){if(tic%4===0){var w=conta(su);w.i=IO;w.f=true;w.q=misura(su);detto=JSON.stringify(w);try{P.video(detto)}catch(e){}}return}
 if(su&&su.isConnected&&su.tagName!=='VIDEO'&&tic%4)return;
 if(foglio)attacca(D,foglio);if(su&&!su.isConnected)via(1);else if(su&&su.tagName==='VIDEO'&&!va(su)){var o=meglio();if(o&&o!==su&&va(o)&&!o.muted)metti(o)}
 var v=meglio(),q=domanda(),c,t;if(!v&&!q&&!detto)return;c=v?conta(v):{a:0};if(q)c.c=true;c.i=IO;c.f=!!su;t=JSON.stringify(c);if(t!==detto||tic%4===0){detto=v||q?t:'';try{P.video(t)}catch(e){}}}
setInterval(giro,1200);

/* ---- primo piano: il video riempie lo schermo, tutto il resto diventa invisibile. Vale lungo tutta la catena, riquadro dentro riquadro ---- */
var SOPRA={transform:'none',filter:'none',perspective:'none',contain:'none','container-type':'normal','will-change':'auto','clip-path':'none','backdrop-filter':'none',mask:'none',opacity:'1',overflow:'visible','content-visibility':'visible',animation:'none',transition:'none'},
 PIENO={position:'fixed',left:'0',top:'0',right:'auto',bottom:'auto',width:'100vw',height:'100vh','max-width':'none','max-height':'none','min-width':'0','min-height':'0',margin:'0',padding:'0',border:'0',transform:'none',filter:'none','clip-path':'none',opacity:'1',visibility:'visible',display:'block','object-fit':'contain',background:'#000','z-index':'2147483647',animation:'none',transition:'none','pointer-events':'auto'};
function stile(e,s){var k,o={};for(k in s){o[k]=[e.style.getPropertyValue(k),e.style.getPropertyPriority(k)];e.style.setProperty(k,s[k],'important')}salvati.push([e,o])}
function genitore(n){if(n.assignedSlot)return n.assignedSlot;var p=n.parentNode;return p&&p.host?p.host:p&&p.nodeType===1?p:null}
function radici(n){var r=[],x=n,q;while((q=x.getRootNode())&&q.host){r.push(q);x=q.host}return r}
function metti(e){via();su=e;stile(e,PIENO);for(var p=genitore(e);p;p=genitore(p))if(p!==D.documentElement)stile(p,SOPRA);
 try{var f=new CSSStyleSheet();f.replaceSync('*{visibility:hidden!important;animation:none!important;transition:none!important;backdrop-filter:none!important}html,body{overflow:hidden!important;background:#000!important}');[D].concat(RAD,radici(e)).forEach(function(d){attacca(d,f);fogli.push([d,f])})}catch(x){}
 if(e.tagName==='VIDEO'){try{e.controls=false;if(e.muted)e.muted=false;if(e.volume===0)e.volume=1;suona(e)}catch(x){}}
 if(!alto)parent.postMessage(msg('su'),'*')}
function via(solo){var i,k,o;fogli.forEach(function(x){stacca(x[0],x[1])});fogli=[];for(i=0;i<salvati.length;i++){o=salvati[i][1];for(k in o)if(o[k][0])salvati[i][0].style.setProperty(k,o[k][0],o[k][1]);else salvati[i][0].style.removeProperty(k)}salvati=[];su=null;if(solo&&!alto)parent.postMessage(msg('giu'),'*')}
function suona(v){var p=v.play();if(p&&p.catch)p.catch(function(){v.muted=true;var q=v.play();if(q&&q.catch)q.catch(function(){})})}
var TASTI='.vjs-big-play-button,.jw-icon-display,.jw-display-icon-container,.plyr__control--overlaid,.fp-play,.bmpui-ui-hugeplaybacktogglebutton,.shaka-play-button,.clappr-style .play-wrapper,[data-testid*="play" i],button[aria-label*="riproduci" i],button[aria-label^="play" i],button[title^="play" i],button[class*="play" i],[role="button"][class*="play" i]';
/* se nessun video va, prova a farlo partire: prima il video, poi il suo tasto */
function avvia(){var l=cerca('video'),i,v=meglio(),r;for(i=0;i<l.length;i++)if(va(l[i]))return;if(v&&(v.currentSrc||v.src||v.srcObject)){suona(v);return}
 l=cerca(TASTI);for(i=0;i<l.length;i++){r=l[i].getBoundingClientRect();if(r.width>20&&r.height>20&&r.top<innerHeight*1.2&&r.bottom>0&&!l[i].closest('a[target=_blank]')&&getComputedStyle(l[i]).visibility==='visible'){l[i].click();return}}}
function msg(c,x){var o={};o[T]=c;o.x=x;return o}
function giuPer(c,x){for(var i=0;i<window.frames.length;i++)try{window.frames[i].postMessage(msg(c,x),'*')}catch(e){}}
function comando(c,x){if(c==='primo'){if(x===IO){var v=meglio();if(v)metti(v)}}else if(c==='via')via();else if(c==='avvia')avvia();else if(c==='pausa'){var q=su&&su.tagName==='VIDEO'?su:x===IO?meglio():null;if(q){if(q.paused)suona(q);else q.pause()}}giuPer(c,x)}
window.addEventListener('message',function(e){var d=e.data,c=d&&typeof d==='object'&&d[T],l,i;if(!c)return;e.stopImmediatePropagation();
 if(c==='su'||c==='giu'){l=cerca('iframe,frame');for(i=0;i<l.length;i++)if(l[i].contentWindow===e.source){if(c==='su')metti(l[i]);else if(su===l[i])via(1);return}return}
 if(e.source===parent&&!alto)comando(c,d.x)},true)
})();
