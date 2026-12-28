/* Scarica e legge la guida TV a pezzi, fuori dal filo principale */
if(typeof pako==='undefined')importScripts('pako.js');
var ALIAS={mediaset20:'20',mediaset27twentyseven:'27twentyseven',tgcom24:'tgcom',rainews:'rainews24',raisport1:'raisport',discovery:'discoverychannel',discoveryturbo:'motortrend',giallo:'giallotv',la7d:'la7cinema',virginradio:'virginradiotv',rmc:'radiomontecarlotv',solocalcio:'sportitaliasolocalcio',rairadio2:'rairadio2visual'};
function key(s){return s.split('@')[0].toLowerCase().replace(/\.(it|va|sm)$/,'').replace(/[^a-z0-9]/g,'').replace(/hd$/,'')}
function dec(s){return s.replace(/<!\[CDATA\[|\]\]>/g,'').replace(/&(#x?[\da-f]+|\w+);/gi,function(m,e){
 if(e.charAt(0)==='#'){var n=/^#x/i.test(e)?parseInt(e.slice(2),16):+e.slice(1);return n<65536?String.fromCharCode(n):''}
 return {amp:'&',lt:'<',gt:'>',quot:'"',apos:"'"}[e]||m}).replace(/^\s+|\s+$/g,'')}
function uno(x,k,n){var m=new RegExp('<'+k+'[^>]*>([\\s\\S]*?)</'+k+'>').exec(x),t=m?dec(m[1]).replace(/\s+/g,' '):'';return t.length>n?t.slice(0,n).replace(/\s+\S*$/,'')+'\u2026':t}
function tempo(s){var m=/^(\d{4})(\d\d)(\d\d)(\d\d)(\d\d)(?:\d\d)?\s*([+-])?(\d\d)?(\d\d)?/.exec(s);if(!m)return 0;
 var z=m[6]?(m[6]==='-'?-1:1)*((+m[7])*60+(+m[8])):0;return Date.UTC(+m[1],m[2]-1,+m[3],+m[4],+m[5])-z*6e4}
function at(h,k){var m=new RegExp(k+'="([^"]*)"').exec(h);return m?m[1]:''}
function leggi(buf,want){var out={},a=Date.now()-6*3600e3,b=Date.now()+8*864e5,rest='',u8=new Uint8Array(buf);
 function pezzo(t){rest+=t;var i=0,e,he,h,k,s,f,x,m;
  while((i=rest.indexOf('<programme',i))>=0){e=rest.indexOf('</programme>',i);if(e<0)break;
   he=rest.indexOf('>',i);h=rest.slice(i,he);k=key(dec(at(h,'channel')));if(!want[k]&&ALIAS[k])k=ALIAS[k];
   if(want[k]){s=tempo(at(h,'start'));f=tempo(at(h,'stop'));
    if(s&&f>a&&s<b&&f-s<36e6){x=rest.slice(he+1,e);m=/<title[^>]*>([\s\S]*?)<\/title>/.exec(x);(out[k]=out[k]||[]).push({s:s,f:f,t:m?dec(m[1]):'Programma',d:uno(x,'desc',230),e:uno(x,'sub-title',70),c:uno(x,'category',30)})}}
   i=e+12;rest=rest.slice(i>200000?i:0);if(i>200000)i=0}
  if(i<0)rest=rest.length>20?rest.slice(Math.max(0,rest.lastIndexOf('</programme>'))):rest;else rest=rest.slice(i)}
 if(u8[0]===31&&u8[1]===139){var inf=new pako.Inflate({to:'string',chunkSize:16384});inf.onData=pezzo;inf.onEnd=function(){};inf.push(u8,true);if(inf.err)throw new Error('gzip '+inf.err)}
 else throw new Error('formato');
 for(var k in out)out[k].sort(function(p,q){return p.s-q.s});return out}
onmessage=function(ev){var base=ev.data.base||'',urls=ev.data.urls,want=ev.data.want,i=0;
 function next(){if(i>=urls.length){postMessage({fine:1});return}
  var x=new XMLHttpRequest();x.open('GET',base?base+'/get?u='+encodeURIComponent(urls[i++]):urls[i++],true);x.responseType='arraybuffer';
  x.onreadystatechange=function(){if(x.readyState!==4)return;
   try{if(x.status===200&&x.response&&x.response.byteLength>20)postMessage({epg:leggi(base?x.response.slice(3):x.response,want)})}catch(e){postMessage({err:String(e&&e.message||e)})}
   next()};
  x.send()}
 next()};
