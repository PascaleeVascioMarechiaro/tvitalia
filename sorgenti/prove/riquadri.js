const {chromium}=require(process.env.PW),fs=require('fs');(async()=>{const b=await chromium.launch({executablePath:'/usr/bin/google-chrome',args:['--no-sandbox']});const p=await b.newPage({viewport:{width:1280,height:720}});const L=[];let ult=0,di='';p.on('pageerror',e=>console.log('ERRORE',e.message));
await p.exposeFunction('__r',(d,n)=>{if(n||d===di){ult=n;di=d}});
const src=fs.readFileSync('/home/claude/tvitalia/sorgenti/box/assets/siti/dentro.js','utf8').replace('@T@','tt1').replace(/@P@/g,'pp1').replace('@NO@','');
await p.addInitScript("window.pp1={stile:()=>'',nomi:()=>'',clic(){},video(){},riquadro:(d,n)=>window.__r(d,n)};\n"+src);
const menu='<div id=m style="position:absolute;left:400px;top:150px;width:300px;height:250px;overflow-y:auto;background:#222">'+Array.from({length:20},(_,i)=>'<p>Voce '+i+'</p>').join('')+'</div>';
await p.route('**/*',r=>r.fulfill({contentType:'text/html',body:r.request().url().includes('dentro')?'<body style="height:1500px">'+menu:'<body style="height:2000px;margin:0">'+menu+'<iframe src="https://b.test/dentro" style="position:absolute;left:800px;top:100px;width:400px;height:300px"></iframe>'}));
await p.goto('https://a.test/');await p.waitForTimeout(500);
// come Navigatore.freccia: una freccia giu' alla volta, col puntatore che parte in cima al riquadro
const giro=async(nome,x,y0,el,dir)=>{let y=y0,mosse=0,sc=0;await p.mouse.move(x,y);for(let i=0;i<60;i++){await p.waitForTimeout(90);if(dir>0?ult&2:ult&1){await p.mouse.wheel(0,dir*64);sc++}else{y+=dir*19;mosse++;if(y>715||y<5)break;await p.mouse.move(x,y)}}const s=await el();console.log(nome,'scorri',sc,'mosse',mosse,'y',y,JSON.stringify(s))};
const m=()=>p.evaluate(()=>({menu:m.scrollTop,max:m.scrollHeight-m.clientHeight,pagina:scrollY}));
await giro('giu',500,160,m,1);await giro('su',500,390,m,-1);
const f=p.frames()[1];await giro('riquadro esterno giu',1000,110,()=>f.evaluate(()=>({y:scrollY,max:document.documentElement.scrollHeight-innerHeight})),1);
await p.mouse.move(100,300);await p.waitForTimeout(200);console.log('fuori',ult);await p.mouse.move(500,395);await p.waitForTimeout(200);console.log('bordo',ult);await b.close()})().catch(e=>{console.log(e);process.exit(1)})
