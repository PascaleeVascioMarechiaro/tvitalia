/* Collegamenti TCP e immagini delle miniature: li fa il pezzo nativo (ponte.nexe), qui c'e' solo il dialogo. */
var Ponte=(function(){'use strict';
var P={stato:'attesa',errore:''},el,cod=0,prese={},vetri={},attese=[];
function spedisci(){el.postMessage(Array.prototype.slice.call(arguments))}
function stato(s,e){if(P.stato==='rotto')return;P.stato=s;P.errore=e||'';var a=attese,i;if(s==='attesa')return;attese=[];for(i=0;i<a.length;i++)a[i]();
 if(s==='rotto'){a=prese;prese={};for(i in a)a[i].chiuso('Il collegamento della TV si \u00e8 fermato');if(P.rotto)P.rotto()}}
P.quando=function(f){if(P.stato==='attesa')attese.push(f);else f()};
P.ricevi=function(m){
 var c=m[0],s;
 if(c==='pronto'){stato('pronto');return}
 if(c==='img'){s=vetri[m[1]];if(s)s(m[2],m[3],m[4]);return}
 s=prese[m[1]];if(!s)return;
 if(c==='aperto')s.aperto();
 else if(c==='dati')s.dati(new Uint8Array(m[2]));
 else if(c==='chiuso'){delete prese[m[1]];s.chiuso(m[2]?'':'fine',m[2])}
};
P.avvia=function(dove){
 if(window.PONTE_PROVA){el=window.PONTE_PROVA(P.ricevi);return}
 dove.addEventListener('message',function(e){P.ricevi(e.data)},true);
 dove.addEventListener('error',function(){stato('rotto','modulo non caricato: '+(el.lastError||'?'))},true);
 dove.addEventListener('crash',function(){stato('rotto','modulo fermo, codice '+el.exitStatus)},true);
 el=document.createElement('embed');el.setAttribute('type','application/x-nacl');el.setAttribute('src','ponte.nmf');el.setAttribute('width','2');el.setAttribute('height','2');
 dove.appendChild(el);
 setTimeout(function(){if(P.stato==='attesa')stato('rotto',el.postMessage?'il modulo non risponde ('+(el.lastError||'stato '+el.readyState)+')':'questa TV non accetta il modulo')},40000);
};
/* s: {aperto(), dati(Uint8Array), chiuso(motivo,codice)}. Chi riceve deve dire letto(n), altrimenti il DVR aspetta. */
P.apri=function(host,porta,s){
 var id=++cod;prese[id]=s;
 P.quando(function(){if(!prese[id])return;if(P.stato!=='pronto'){delete prese[id];s.chiuso(P.errore);return}spedisci('apri',id,host,porta)});
 return{manda:function(u){if(prese[id])spedisci('manda',id,u.buffer.byteLength===u.length?u.buffer:u.buffer.slice(u.byteOffset,u.byteOffset+u.length))},
  letto:function(n){if(prese[id])spedisci('letto',id,n)},
  chiudi:function(){if(prese[id]){delete prese[id];if(P.stato==='pronto')spedisci('chiudi',id)}}};
};
/* Decoder software per le miniature: f(largo,alto,ArrayBuffer RGBA) */
P.vetro=function(w,h,f){
 var id=++cod;vetri[id]=f;if(P.stato==='pronto')spedisci('dec+',id,w,h);
 return{metti:function(k,u){if(vetri[id])spedisci('dec',id,k?1:0,u.buffer.byteLength===u.length?u.buffer:u.buffer.slice(u.byteOffset,u.byteOffset+u.length))},
  chiudi:function(){if(vetri[id]){delete vetri[id];if(P.stato==='pronto')spedisci('dec-',id)}}};
};
P.risponde=function(host,porta,ms,f){
 var fatto=false,s;function fine(v){if(fatto)return;fatto=true;clearTimeout(t);s.chiudi();f(v)}
 var t=setTimeout(function(){fine(false)},ms);
 s=P.apri(host,porta,{aperto:function(){fine(true)},dati:function(){},chiuso:function(){setTimeout(function(){fine(false)},0)}});
};
return P})();
