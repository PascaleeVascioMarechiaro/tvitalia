/* Avvio di TV Italia: apre la versione piu' nuova che ha gia' in casa e intanto cerca su GitHub la prossima.
   Se una versione scaricata non parte, la scarta e torna a quella di prima. Questo pezzo non si aggiorna da solo: tenerlo semplice. */
(function(){
var P='@P@',V=@V@,DENTRO=@DENTRO@,VOCE=@VOCE@,CASA=window.TVI_CASA||'https://raw.githubusercontent.com/PascaleeVascioMarechiaro/tvitalia/main/',W=window,D=document;
function L(k){try{return JSON.parse(localStorage.getItem('tvi.agg.'+k))}catch(e){return null}}
function S(k,x){try{if(x===null)localStorage.removeItem('tvi.agg.'+k);else localStorage.setItem('tvi.agg.'+k,JSON.stringify(x));return true}catch(e){return false}}
function buona(a){return !!(a&&a.v>V&&typeof a.t==='string'&&a.t.length>5000)}
/* solo numeri piccoli: qualche vecchio motore sbaglia i conti oltre i 32 bit */
function firma(t){var a=1,b=0,i;for(i=0;i<t.length;i++){a=(a+t.charCodeAt(i))%65521;b=(b+a)%65521}return b+'.'+a}
function scarta(v){S('rotta',v);S('prova',null);var p=L('prec');S('ora',buona(p)&&p.v<v?p:null);S('prec',null)}
var ora=L('ora'),pr=L('prova'),pronta=false,cerco=false;
if(buona(ora)&&pr&&pr.v===ora.v&&pr.n>=3){scarta(ora.v);ora=L('ora')}
if(!buona(ora))ora=null;
var v=ora?ora.v:V;
if(ora&&L('ok')!==v)S('prova',{v:v,n:pr&&pr.v===v?pr.n+1:1});
W.TVI_VIVA=false;W.TVI_V=v;
function vai(){D.open();D.write((ora?ora.t:DENTRO).split('@@VO'+'CE@@').join(VOCE));D.close();
 function bene(){S('ok',v);S('prova',null)}
 if(ora){setTimeout(function(){if(W.TVI_VIVA)bene()},6000);setTimeout(function(){if(W.TVI_VIVA)bene();else{scarta(v);location.reload()}},15000)}
 setTimeout(cerca,20000);setInterval(cerca,30*6e4);
 function visto(){if(!D.hidden&&!D.webkitHidden&&pronta)location.reload()}
 D.addEventListener('visibilitychange',visto);D.addEventListener('webkitvisibilitychange',visto)}
function get(u,f){var x=new XMLHttpRequest(),fatto=false;function fine(t){if(!fatto){fatto=true;f(t)}}
 x.onload=function(){var t=x.responseText||'';@TOGLI@fine(x.status===200||x.status===0?t:'')};x.onerror=x.ontimeout=function(){fine('')};
 try{x.open('GET',@URL@,true);x.timeout=60000;x.send()}catch(e){fine('')}}
/* prende la versione nuova; vale dalla prossima apertura, o subito se chi pubblica lo chiede */
function cerca(){if(cerco)return;cerco=true;get(CASA+'versione.json?'+Date.now(),function(t){var x=null;try{x=JSON.parse(t)[P]}catch(e){}
 if(!x||!(x.v>V)||x.v<=Math.max(v,(L('ora')||{v:0}).v)||x.v===L('rotta')){cerco=false;return}
 get(CASA+x.f,function(p){cerco=false;if(p.length!==x.n||firma(p)!==x.a)return;
  var q=ora&&L('ok')===v?ora:null;if(q)S('prec',q);if(!S('ora',{v:x.v,t:p})){S('prec',null);if(!S('ora',{v:x.v,t:p}))return}
  pronta=true;if(x.subito)location.reload()})})}
W.TVI_CERCA=cerca;
if(D.readyState==='complete')vai();else W.addEventListener('load',function(){setTimeout(vai,0)});
})();
