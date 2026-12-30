/* Prova sul PC: serve le pagine e fa da "pezzo nativo" via WebSocket, con il decoder vero (vetro). uso: node server.js cartella-tv vetro */
const http=require('http'),net=require('net'),fs=require('fs'),path=require('path'),{spawn}=require('child_process');const {WebSocketServer}=require(process.env.WS);
const [,,dir,vetro]=process.argv,FINTO=`<script>window.webapis={network:{getIp:function(){return'127.0.0.77'}}};
window.PONTE_PROVA=function(ric){var w=new WebSocket('ws://'+location.host),q=[];w.binaryType='arraybuffer';
w.onmessage=function(e){var u=new Uint8Array(e.data),n=u[0]|u[1]<<8,m=JSON.parse(String.fromCharCode.apply(null,u.subarray(2,2+n)));if(u.length>2+n)m.push(e.data.slice(2+n));ric(m)};
w.onopen=function(){q.forEach(function(x){w.send(x)});q=null;ric(['pronto'])};
return{postMessage:function(m){var b=m[m.length-1] instanceof ArrayBuffer?new Uint8Array(m.pop()):new Uint8Array(0),h=new TextEncoder().encode(JSON.stringify(m)),u=new Uint8Array(2+h.length+b.length);u[0]=h.length;u[1]=h.length>>8;u.set(h,2);u.set(b,2+h.length);q?q.push(u):w.send(u)}}}</script>`;
const s=http.createServer((q,r)=>{const f=path.join(dir,q.url==='/'?'index.html':path.basename(q.url));if(!fs.existsSync(f)){r.writeHead(404);return r.end()}let b=fs.readFileSync(f);if(f.endsWith('.html'))b=String(b).replace(/<script src="\$WEBAPIS[^>]*><\/script>/,FINTO);r.writeHead(200,{'content-type':f.endsWith('.html')?'text/html':f.endsWith('.js')?'text/javascript':'image/png','cache-control':'no-store'});r.end(b)}).listen(8099);
new WebSocketServer({server:s}).on('connection',w=>{const P={},V={};
 const di=(m,b)=>{const h=Buffer.from(JSON.stringify(m));w.send(Buffer.concat([Buffer.from([h.length&255,h.length>>8]),h,b||Buffer.alloc(0)]))};
 w.on('message',u=>{const n=u[0]|u[1]<<8,m=JSON.parse(u.subarray(2,2+n)),b=u.subarray(2+n),[c,id]=m;
  if(c==='apri'){const p=P[id]=net.connect({host:m[2],port:m[3]});let sosp=0;p.on('connect',()=>di(['aperto',id]));p.letto=k=>{sosp-=k;if(sosp<1<<20)p.resume()};
   p.on('data',d=>{sosp+=d.length;if(sosp>=1<<20)p.pause();di(['dati',id],d)});p.on('error',()=>{});p.on('close',()=>{if(P[id]){delete P[id];di(['chiuso',id,p.bytesRead?0:-102])}})}
  else if(c==='manda')P[id]&&P[id].write(Buffer.from(b));else if(c==='letto')P[id]&&P[id].letto(m[2]);else if(c==='chiudi'){const p=P[id];delete P[id];p&&p.destroy()}
  else if(c==='dec+'){const v=V[id]=spawn(vetro,[m[2],m[3]],{stdio:['pipe','pipe','inherit']});let a=[],l=0,N=m[2]*m[3]*4;v.stdin.on('error',()=>{});v.stdout.on('data',d=>{a.push(d);l+=d.length;while(l>=N){const x=Buffer.concat(a);if(V[id])di(['img',id,m[2],m[3]],x.subarray(0,N));a=[x.subarray(N)];l-=N}})}
  else if(c==='dec'&&V[id]){const h=Buffer.alloc(4);h.writeUInt32LE(b.length);V[id].stdin.write(Buffer.concat([h,b]))}
  else if(c==='dec-'&&V[id]){V[id].stdin.end();delete V[id]}});
 w.on('close',()=>{Object.values(P).forEach(p=>p.destroy());Object.values(V).forEach(v=>v.kill())})});
