/* Dialogo col DVR: diretta RTSP, diretta e registrazioni DVRIP (XMEye). Dalla stessa app per il box;
   il dialogo DVRIP viene da Noneawe/xmeye-nvr-tools (licenza MIT). Un'immagine e' in formato Annex B. */
var Dvr=(function(){'use strict';
function u8(t){t=unescape(encodeURIComponent(t));var u=new Uint8Array(t.length),i;for(i=0;i<t.length;i++)u[i]=t.charCodeAt(i);return u}
function testo(u){var s='',i;for(i=0;i<u.length;i+=8192)s+=String.fromCharCode.apply(null,u.subarray(i,i+8192));try{return decodeURIComponent(escape(s))}catch(e){return s}}
function md5(t){
 var m=u8(t),n=m.length,N=((n+8>>6)+1)*16,x=new Int32Array(N),i,j,a=0x67452301,b=0xefcdab89|0,c=0x98badcfe|0,d=0x10325476,K=md5.K,S=[7,12,17,22,5,9,14,20,4,11,16,23,6,10,15,21],o=new Uint8Array(16);
 if(!K){K=md5.K=[];for(i=0;i<64;i++)K[i]=Math.floor(Math.abs(Math.sin(i+1))*4294967296)|0}
 for(i=0;i<n;i++)x[i>>2]|=m[i]<<i%4*8;x[n>>2]|=128<<n%4*8;x[N-2]=n*8;
 for(i=0;i<N;i+=16){var A=a,B=b,C=c,D=d,f,g,r;
  for(j=0;j<64;j++){r=j>>4;
   if(r===0){f=B&C|~B&D;g=j}else if(r===1){f=D&B|~D&C;g=(5*j+1)%16}else if(r===2){f=B^C^D;g=(3*j+5)%16}else{f=C^(B|~D);g=7*j%16}
   f=f+A+K[j]+x[i+g]|0;A=D;D=C;C=B;r=S[r*4+j%4];B=B+(f<<r|f>>>32-r)|0}
  a=a+A|0;b=b+B|0;c=c+C|0;d=d+D|0}
 [a,b,c,d].forEach(function(v,i){for(j=0;j<4;j++)o[i*4+j]=v>>>j*8});return o}
function esa(t){var u=md5(t),s='',i;for(i=0;i<16;i++)s+=(u[i]<16?'0':'')+u[i].toString(16);return s}
function sofia(p){var T='0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz',d=md5(p),s='',i;for(i=0;i<8;i++)s+=T.charAt((d[i*2]+d[i*2+1])%62);return s}
function due(n){return(n<10?'0':'')+n}
/* ore del DVR in secondi, come se fossero UTC */
function ora(t){var m=/(\d+)-(\d+)-(\d+) (\d+):(\d+):(\d+)/.exec(t);return m?Date.UTC(+m[1],m[2]-1,+m[3],+m[4],+m[5],+m[6])/1000:-1}
function scrivi(s){var d=new Date(s*1000);return d.getUTCFullYear()+'-'+due(d.getUTCMonth()+1)+'-'+due(d.getUTCDate())+' '+due(d.getUTCHours())+':'+due(d.getUTCMinutes())+':'+due(d.getUTCSeconds())}
function le(b,i){return(b[i]|b[i+1]<<8|b[i+2]<<16|b[i+3]<<24)>>>0}

/* Byte in arrivo: si accodano e si leggono a pezzi */
function Coda(){this.b=new Uint8Array(65536);this.a=0;this.z=0}
Coda.prototype.metti=function(d){
 if(this.z+d.length>this.b.length){var n=this.z-this.a,v=this.b;if(n+d.length>v.length)v=new Uint8Array(Math.max(v.length*2,n+d.length));v.set(this.b.subarray(this.a,this.z));this.b=v;this.a=0;this.z=n}
 this.b.set(d,this.z);this.z+=d.length};
Coda.prototype.n=function(){return this.z-this.a};
Coda.prototype.togli=function(n){var r=this.b.subarray(this.a,this.a+n);this.a+=n;return r}; /* vale fino al prossimo metti */

/* Contenitore Xiongmai: 00 00 01 FC/FE immagine chiave, FD altre, FA/F9 audio e dati */
function Xm(cb){this.q=new Coda();this.cb=cb;this.ok=false}
Xm.prototype.metti=function(d){
 var q=this.q,b,i,f,t,h,c;q.metti(d);b=q.b;i=q.a;f=q.z;
 while(i+16<=f){
  t=b[i+3];if(b[i]||b[i+1]||b[i+2]!==1||t<0xf9){i++;continue}
  h=8;if(t===0xfc||t===0xfe){h=16;c=le(b,i+12)}else if(t===0xfd)c=le(b,i+4);else if(t===0xfa||t===0xf9)c=b[i+6]|b[i+7]<<8;else{i+=3;continue}
  if(c>8388608){i+=3;continue}
  if(i+h+c>f)break;
  if(h===16){var v=le(b,i+8),se=v&63,mi=v>>>6&63,o=v>>>12&31,g=v>>>17&31,m=v>>>22&15,k=m>=1&&m<=12&&g>=1&&o<24&&mi<60&&se<60,q2=b[i+5];
   this.ok=true;this.cb({chiave:true,ora:k?Date.UTC(2000+(v>>>26),m-1,g,o,mi,se)/1000:-1,fps:q2>=1&&q2<=60?q2:0,d:new Uint8Array(b.subarray(i+16,i+16+c))})}
  else if(t===0xfd&&this.ok)this.cb({chiave:false,ora:-1,fps:0,d:new Uint8Array(b.subarray(i+8,i+8+c))});
  i+=h+c}
 q.a=i};

/* Pacchetti RTP H.264 -> immagini intere */
function Rtp(cb){this.cb=cb;this.p=[];this.n=0;this.vcl=this.chiave=this.viva=this.fu=false;this.ts=-1}
Rtp.prototype.agg=function(u){this.p.push(new Uint8Array(u));this.n+=u.length};
Rtp.prototype.nal=function(t){if(t>=1&&t<=5)this.vcl=true;if(t===5)this.chiave=true;this.agg([0,0,0,1])};
Rtp.prototype.fine=function(){
 if(!this.n||!this.vcl)return;var u,i,o=0,p=this.p;
 if(this.chiave)this.viva=true;
 if(this.viva){u=new Uint8Array(this.n);for(i=0;i<p.length;i++){u.set(p[i],o);o+=p[i].length}this.cb({chiave:this.chiave,ora:-1,fps:0,rtp:this.ts,d:u})}
 this.p=[];this.n=0;this.vcl=this.chiave=this.fu=false};
Rtp.prototype.metti=function(p){
 var l=p.length,o,ts,t,i,k;if(l<12||p[0]>>6!==2)return;o=12+4*(p[0]&15);ts=(p[4]<<24|p[5]<<16|p[6]<<8|p[7])>>>0;
 if(p[0]&16){if(o+4>l)return;o+=4+4*(p[o+2]<<8|p[o+3])}
 if(p[0]&32)l-=p[l-1];if(o>=l)return;
 if(this.ts>=0&&ts!==this.ts)this.fine();
 this.ts=ts;t=p[o]&31;
 if(t>=1&&t<=23){this.nal(t);this.agg(p.subarray(o,l))}
 else if(t===24)for(i=o+1;i+2<=l;){k=p[i]<<8|p[i+1];i+=2;if(!k||i+k>l)break;this.nal(p[i]&31);this.agg(p.subarray(i,i+k));i+=k}
 else if(t===28&&l-o>2){if(p[o+1]&128){this.nal(p[o+1]&31);this.agg([p[o]&0xe0|p[o+1]&31]);this.fu=true}if(this.fu)this.agg(p.subarray(o+2,l));if(p[o+1]&64)this.fu=false}
 if(p[1]&128)this.fine()};

function presa(host,porta,g){ /* g: apre(), arriva(coda), finita(errore) */
 var s={q:new Coda(),via:false},vivo,t;
 function finita(e){if(s.via)return;s.via=true;clearInterval(t);r.chiudi();g.finita(e)}
 s.finita=finita;s.attesa=12000;s.aperta=false;
 var r=Ponte.apri(host,porta,{
  aperto:function(){s.aperta=true;vivo=Date.now();try{g.apre()}catch(e){finita(e.message)}},
  dati:function(d){if(s.via)return;vivo=Date.now();s.q.metti(d);try{g.arriva(s.q)}catch(e){finita(e.message);return}if(!s.via){if(s.trattieni)s.trattieni(d.length);else r.letto(d.length)}},
  chiuso:function(m,c){finita(!s.aperta?(m&&m!=='fine'?m:'Il DVR non risponde alla porta '+porta+(c?' ('+c+')':'')):'Il DVR ha chiuso il collegamento')}});
 vivo=Date.now();t=setInterval(function(){if(s.ferma)vivo=Date.now();else if(Date.now()-vivo>s.attesa)finita(s.aperta?'Il DVR non invia dati':'Il DVR non risponde alla porta '+porta);else if(s.battito)s.battito()},1000);
 s.manda=function(u){r.manda(u)};s.letto=function(n){r.letto(n)};
 s.chiudi=function(){if(!s.via){s.via=true;clearInterval(t);r.chiudi()}};
 return s}

/* ---- DVRIP ---- */
function motivo(r,che){return che+': '+(r===106||r===203||r===205?'utente o password errati':r===107?'utente senza permesso':r===122||r===103?'il DVR rifiuta, forse ci sono troppi collegamenti':r===102?'funzione non supportata':'rifiutato dal DVR')+' (codice '+r+')'}
function sessione(c,g){ /* g: dentro(), risposta(ret,json), finita(errore) ; video: s.dati, s.xm */
 var id=0,seq=0,s,dentro=false;
 s=presa(c.host,c.dvr,{
  apre:function(){s.attesa=20000;s.msg(1000,{EncryptType:'MD5',LoginType:'DVRIP-Web',PassWord:sofia(c.password),UserName:c.utente})},
  arriva:function(q){
   var h,n,tipo,b,j,r;
   while(!s.via&&q.n()>=20){
    h=q.b;n=le(h,q.a+16);if(h[q.a]!==0xff||n>33554432)throw new Error('Risposta del DVR non valida');
    if(q.n()<20+n)return;
    tipo=h[q.a+14]|h[q.a+15]<<8;q.togli(20);b=q.togli(n);
    if(tipo===1007)continue;
    if(s.dati&&tipo===s.dati){if(n)s.xm.metti(b);else{g.fineVideo?g.fineVideo():s.finita('Il video si \u00e8 interrotto')}continue}
    if(!n){if(s.aspetta){s.aspetta=false;g.risposta(119,{})}continue}
    if(b[0]!==123)continue;
    try{j=JSON.parse(testo(b).replace(/[\0\n\r]+$/,''))}catch(e){throw new Error('Risposta del DVR non valida')}
    r=+j.Ret;
    if(!dentro){if(r!==100){var x=motivo(r,'Accesso');s.rifiuto=true;s.finita(x);return}dentro=true;id=parseInt(j.SessionID,16)||0;g.dentro();continue}
    if(s.aspetta){s.aspetta=false;g.risposta(r,j)}else if(s.dati&&j.Ret!==undefined&&r!==100){s.finita(motivo(r,'Video'));return}
   }},
  finita:g.finita});
 s.id=function(){var x=id.toString(16).toUpperCase();return'0x'+('00000000'+x).slice(-8)};
 s.msg=function(m,o){var b=u8(JSON.stringify(o)),h=new Uint8Array(22+b.length),l=b.length+2,i;h[0]=255;for(i=0;i<4;i++){h[4+i]=id>>>8*i;h[8+i]=seq>>>8*i;h[16+i]=l>>>8*i}h[14]=m;h[15]=m>>8;seq++;h.set(b,20);h[20+b.length]=10;s.manda(h)};
 s.op=function(m,nome,o){var x={Name:nome,SessionID:s.id()};x[nome]=o;s.msg(m,x)};
 s.video=function(tipo,cb){s.dati=tipo;s.xm=new Xm(cb);var v=Date.now();s.battito=function(){if(Date.now()-v>15000){v=Date.now();s.msg(1006,{Name:'KeepAlive',SessionID:s.id()})}}};
 return s}

/* Tutte tornano un oggetto con chiudi(). fine(errore) arriva una volta sola, mai dopo chiudi(). */
function diretta(c,canale,leggera,cb,fine){
 var o={Action:'Claim',Parameter:{Channel:canale,CombinMode:'NONE',StreamType:leggera?'Extra1':'Main',TransMode:'TCP'}},s;
 s=sessione(c,{dentro:function(){s.aspetta=true;s.op(1413,'OPMonitor',o)},risposta:function(r){if(r!==100){s.finita(motivo(r,'Diretta'));return}o.Action='Start';s.attesa=12000;s.video(1412,cb);s.op(1410,'OPMonitor',o)},finita:fine});
 return s}
function cerca(c,canale,da,a,fatto){
 var L=[],dal=da,s;
 function chiedi(){s.aspetta=true;s.op(1440,'OPFileQuery',{BeginTime:dal,EndTime:a,Channel:canale,DriverTypeMask:'0x0000FFFF',Event:'*',StreamType:'0x00000000',Type:'h264'})}
 function via(e){s.chiudi();fatto(e,L)}
 s=sessione(c,{dentro:chiedi,finita:function(e){fatto(e,L)},risposta:function(r,j){
  var v=j.OPFileQuery||[],i,x,nuove=0,ultimo='';if(r===119||r===109)return via(null);if(r!==100)return via(motivo(r,'Ricerca'));
  for(i=0;i<v.length;i++){x=v[i];if(!x.FileName||!x.BeginTime||!x.EndTime)continue;ultimo=x.BeginTime;
   if(!L.some(function(y){return y.file===x.FileName&&y.inizio===x.BeginTime})){L.push({file:x.FileName,inizio:x.BeginTime,fine:x.EndTime,mb:Math.max(1,Math.round((Number(x.FileLength)||0)/1024))});nuove++}}
  if(v.length<64||!nuove||ultimo===dal)return via(null);dal=ultimo;chiedi()}});
 return s}
/* Registrazione da un certo secondo. finito(errore|null). s.pausa(si) ferma e riprende lo scarico. */
function scarica(c,rec,da,cb,finito){
 var o={Action:'Claim',Parameter:{PlayMode:'ByName',FileName:rec.file,StreamType:0,Value:0,TransMode:'TCP'},StartTime:scrivi(da),EndTime:rec.fine},s,avuto=0,sospesi=0;
 s=sessione(c,{dentro:function(){s.aspetta=true;s.op(1424,'OPPlayBack',o)},risposta:function(r){if(r!==100){s.finita(motivo(r,'Riproduzione'));return}o.Action='DownloadStart';s.attesa=60000;s.video(1426,function(f){avuto++;cb(f)});s.op(1420,'OPPlayBack',o)},
  fineVideo:function(){s.chiudi();finito(avuto?null:'Il DVR non ha inviato video per questo orario')},finita:finito});
 s.trattieni=function(n){if(s.ferma)sospesi+=n;else s.letto(n)};
 s.pausa=function(si){s.ferma=si;if(!si&&sospesi){s.letto(sospesi);sospesi=0}};
 return s}

/* ---- RTSP su TCP. canale da 0 ---- */
function riga(h,n){var m=new RegExp('^'+n+':[ ]*([^\\r\\n]*)','im').exec(h);return m?m[1]:''}
function rtsp(c,canale,leggera,cb,fine){
 var s,cs=0,prova=0,regno,nonce,qop,ses='',passo=0,base,ult,rtp=new Rtp(cb),ogni=25,v;
 var u='rtsp://'+c.host+':'+c.video+'/user='+c.utente+'&password='+c.password+'&channel='+(canale+1)+'&stream='+(leggera?1:0)+'.sdp?';
 function attr(d,k){var m=new RegExp(k+'="?([^",]*)','i').exec(d);return m?m[1]:''}
 function chiedi(m,url,altro){
  var a='',n=++cs,h1,h2,nc;ult=[m,url,altro];
  if(prova===1)a='Authorization: Basic '+btoa(unescape(encodeURIComponent(c.utente+':'+c.password)))+'\r\n';
  else if(prova===2){h1=esa(c.utente+':'+regno+':'+c.password);h2=esa(m+':'+url);nc=('0000000'+n.toString(16)).slice(-8);
   a='Authorization: Digest username="'+c.utente+'", realm="'+regno+'", nonce="'+nonce+'", uri="'+url+'", response="'+esa(qop?h1+':'+nonce+':'+nc+':c1a2b3d4:auth:'+h2:h1+':'+nonce+':'+h2)+'"'+(qop?', qop=auth, nc='+nc+', cnonce="c1a2b3d4"':'')+'\r\n'}
  s.manda(u8(m+' '+url+' RTSP/1.0\r\nCSeq: '+n+'\r\nUser-Agent: Telecamere\r\n'+a+(ses?'Session: '+ses+'\r\n':'')+altro+'\r\n'))}
 function risposta(h,corpo){
  var k=parseInt(h.slice(9,12),10),m,i,l,ctl='',video=false,h264=false;
  if(passo===3)return; /* battito */
  if(k===401&&!prova){m=/^WWW-Authenticate:[ ]*Digest ([^\r\n]*)/im.exec(h);if(m){regno=attr(m[1],'realm');nonce=attr(m[1],'nonce');qop=/qop=/i.test(m[1]);prova=2}else prova=1;chiedi.apply(null,ult);return}
  if(k===401||k===403){s.rifiuto=true;s.finita('Utente o password errati');return}
  if(k!==200){s.finita('Il DVR rifiuta il video (RTSP '+k+')');return}
  if(passo===0){
   base=riga(h,'Content-Base')||u;l=corpo.split(/\r?\n/);
   for(i=0;i<l.length;i++){if(!l[i].indexOf('m=')){if(video)break;video=!l[i].indexOf('m=video')}else if(video&&!l[i].indexOf('a=control:'))ctl=l[i].slice(10).trim();else if(video&&!l[i].indexOf('a=rtpmap:'))h264=/H264/i.test(l[i])}
   if(!video){s.finita('Nessun video su questo canale');return}
   if(!h264){s.finita('Formato video non supportato (serve H.264)');return}
   passo=1;chiedi('SETUP',/^rtsp:/i.test(ctl)?ctl:!ctl||ctl==='*'?base:base+(/\/$/.test(base)?'':'/')+ctl,'Transport: RTP/AVP/TCP;unicast;interleaved=0-1\r\n')}
  else if(passo===1){m=riga(h,'Session');if(m){i=/timeout=(\d+)/.exec(m);if(i&&+i[1]>=10)ogni=i[1]/2;ses=m.split(/[; ]/)[0]}passo=2;chiedi('PLAY',base,'Range: npt=0.000-\r\n')}
  else{passo=3;v=Date.now();s.battito=function(){if(Date.now()-v>ogni*1000){v=Date.now();chiedi('OPTIONS',base,'')}}}}
 s=presa(c.host,c.video,{apre:function(){chiedi('DESCRIBE',u,'Accept: application/sdp\r\n')},finita:fine,arriva:function(q){
  var b,i,n,h,f,ch;
  while(!s.via&&q.n()>0){b=q.b;i=q.a;
   if(b[i]===36){if(q.n()<4)return;n=b[i+2]<<8|b[i+3];if(q.n()<4+n)return;ch=b[i+1];q.togli(4);h=q.togli(n);if(ch===0)rtp.metti(h);continue}
   if(b[i]===13||b[i]===10){q.togli(1);continue}
   for(f=i+3;f<q.z&&!(b[f]===10&&b[f-1]===13&&b[f-2]===10&&b[f-3]===13);f++);
   if(f>=q.z){if(q.n()>16384)throw new Error('Risposta RTSP non valida');return}
   h=testo(b.subarray(i,f+1));n=parseInt(riga(h,'Content-Length'),10)||0;if(n>1048576)throw new Error('Risposta RTSP non valida');
   if(q.z-f-1<n)return;q.togli(f+1-i);h.slice(0,5)==='RTSP/'?risposta(h,testo(q.togli(n))):q.togli(n)}}});
 return s}

return{ora:ora,scrivi:scrivi,due:due,diretta:diretta,rtsp:rtsp,cerca:cerca,scarica:scarica,esa:esa,sofia:sofia}})();
