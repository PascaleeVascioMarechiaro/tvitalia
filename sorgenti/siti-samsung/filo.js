/* MQTT 3.1.1 su WebSocket, come sul telefono. Una TV del 2016 puo' non fidarsi dei certificati di oggi: se wss non va si passa a ws, tanto i messaggi sono gia' cifrati */
function Filo(indirizzi,entro,arriva,su){'use strict';
var w,buf=new Uint8Array(0),ping,pausa=2000,quale=0,io={su:false,fine:false},attesa;
function t(s){var b=Cifra.testo(s);return[b.length>>8,b.length&255].concat(Array.prototype.slice.call(b))}
function pacco(tipo,c){var n=c.length,h=[tipo],x;do{x=n&127;n>>=7;h.push(n?x|128:x)}while(n);var r=new Uint8Array(h.length+c.length);r.set(h);r.set(c,h.length);w.send(r.buffer)}
function dati(b){var j=new Uint8Array(buf.length+b.length),i,n,m,x,c,k,l,d;j.set(buf);j.set(b,buf.length);buf=j;for(;;){i=1;n=0;m=0;do{if(i>=buf.length)return;x=buf[i++];n|=(x&127)<<m;m+=7}while(x&128);if(buf.length<i+n)return;c=buf.subarray(i,i+n);k=buf[0];buf=buf.subarray(i+n);
 if(k>>4===2){if(c[1])return w.close();pacco(0x82,[0,1].concat(t(entro+'/t'),[1],t(entro+'/u'),[1]))}else if(k>>4===9){io.su=true;pausa=2000;su()}
 else if(k>>4===3){l=c[0]<<8|c[1];d=Cifra.daTesto(c.subarray(2,2+l));l+=2;if(k>>1&3){pacco(0x40,[c[l],c[l+1]]);l+=2}if(c.length-l>28){arriva(new Uint8Array(c.subarray(l)));if(d===entro+'/u')pacco(0x31,t(d))}}}}
function parti(){if(io.fine)return;try{w=new WebSocket(indirizzi[quale],'mqtt')}catch(e){return dopo()}w.binaryType='arraybuffer';attesa=setTimeout(function(){if(!io.su)w.close()},15000);
 w.onopen=function(){pacco(0x10,t('MQTT').concat([4,2,0,60],t('tvi'+Cifra.esa(Cifra.caso(8)))));ping=setInterval(function(){if(w.readyState===1)pacco(0xC0,[])},40000)};w.onmessage=function(e){dati(new Uint8Array(e.data))};w.onclose=function(){clearInterval(ping);clearTimeout(attesa);if(!io.su)quale=(quale+1)%indirizzi.length;io.su=false;buf=new Uint8Array(0);dopo()}}
function dopo(){if(!io.fine){setTimeout(parti,pausa);pausa=Math.min(pausa*1.6,60000)}}
io.pubblica=function(d,b){if(!io.su||w.readyState!==1)return false;pacco(0x30,t(d).concat(Array.prototype.slice.call(b)));return true};io.chiudi=function(){io.fine=true;try{w.close()}catch(e){}};parti();return io}
