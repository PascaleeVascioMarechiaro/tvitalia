import socket,struct,threading,re,json,hashlib,sys,time,random
def carica(f):
    AU=[];cur=[]
    for n in re.split(b'\0\0\0\1|\0\0\1',open(f,'rb').read())[1:]:
        if n[0]&31 in(1,5) and n[1]&128: # prima fetta di un'immagine nuova
            if any(x[0]&31 in(1,5) for x in cur): AU.append((any(x[0]&31==5 for x in cur),cur));cur=[]
        elif n[0]&31 in(6,7,8,9) and any(x[0]&31 in(1,5) for x in cur): AU.append((any(x[0]&31==5 for x in cur),cur));cur=[]
        cur.append(n)
    AU.append((any(x[0]&31==5 for x in cur),cur)); return AU
SUB=carica('sub.h264');AU=MAIN=carica('main.h264');FILM=[(k,a) for _ in range(30) for k,a in MAIN]
def giri(A):
    t0=time.time();i=0
    while 1:
        k,a=A[i%len(A)];d=t0+i/12-time.time()
        if d>0: time.sleep(d)
        yield i,(k,a);i+=1
def ann(a): return b''.join(b'\0\0\0\1'+x for x in a)
T='0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz'
def sofia(p): d=hashlib.md5(p.encode()).digest(); return ''.join(T[(d[2*i]+d[2*i+1])%62] for i in range(8))
PW='segreta'
def xm(i,k,a,base=(2026,12,30,10,0,0)):
    if k:
        s=base[5]+i//12; m=base[4]+s//60; H=base[3]+m//60; m%=60; v=s%60|m<<6|H<<12|base[2]<<17|base[1]<<22|(base[0]-2000)<<26
        return struct.pack('<4BBBBBII',0,0,1,0xfc,2,12,88,72,v,len(a))+a
    return b'\0\0\1\xfd'+struct.pack('<I',len(a))+a
def dvrip(c):
    sid=0x1f; q=0
    def rx():
        h=b''
        while len(h)<20:
            x=c.recv(20-len(h)); 
            if not x: raise EOFError
            h+=x
        n=struct.unpack('<I',h[16:])[0]; b=b''
        while len(b)<n: b+=c.recv(n-len(b))
        return struct.unpack('<H',h[14:16])[0],b.rstrip(b'\n\0').decode()
    def tx(m,b): c.sendall(b'\xff\0\0\0'+struct.pack('<IIHHI',sid,0,0,m,len(b))+b)
    try:
        while 1:
            m,b=rx()
            if m==1000: j=json.loads(b); ok=j['PassWord']==sofia(PW); tx(1001,json.dumps({'Ret':100 if ok else 203,'SessionID':'0x0000001F'}).encode()+b'\n\0')
            elif m==1440:
                j=json.loads(b)['OPFileQuery']; f=int(j['BeginTime'][11:13])*60+int(j['BeginTime'][14:16]); L=[{'BeginTime':'2026-12-30 %02d:%02d:00'%(t//60,t%60),'EndTime':'2026-12-30 %02d:%02d:00'%((t+10)//60,(t+10)%60),'FileName':'/idea0/%04d.h264'%t,'FileLength':'0x00000400'} for t in range(f//10*10,1000,10)][:64]
                tx(1441,json.dumps({'Ret':100 if L else 119,'OPFileQuery':L}).encode()+b'\n\0')
            elif m in(1413,1424):
                j=json.loads(b); x=j.get('OPMonitor') or j['OPPlayBack']; A=SUB if x['Parameter']['StreamType']=='Extra1' else MAIN; da=x.get('StartTime'); print('richiesta',m,da or x['Parameter']['Channel'],flush=True); tx(m+1,b'{"Ret":100}\n\0')
            elif m==1410:
                for i,(k,a) in giri(A): tx(1412,xm(i,k,ann(a)))
            elif m==1420:
                h,mi,se=map(int,da[11:].split(':')); base=(2026,12,30,h,mi,se); fi=json.loads(b)['OPPlayBack']['EndTime'][11:].split(':'); quanti=min(len(FILM),((int(fi[0])-h)*3600+(int(fi[1])-mi)*60+int(fi[2])-se)*12)
                for i,(k,a) in enumerate(FILM[:quanti]): tx(1426,xm(i,k,ann(a),base)+b'\0\0\1\xfa\x0e\x02\x04\0abcd')
                tx(1426,b''); print('film finito',flush=True)
            elif 0:
                S=b'\0\0\1\xfa\x0e\x02\x04\0abcd'.join(xm(i,k,ann(a)) for i,(k,a) in enumerate(AU)); o=0
                while o<len(S): n=random.randint(1,8000); tx(1412 if m==1410 else 1426,S[o:o+n]); o+=n
                tx(1412 if m==1410 else 1426,b'')
    except (EOFError,OSError): pass
def rtsp(c):
    f=c.makefile('rb'); seq=0
    def rep(cs,x='',b='',code='200 OK'): c.sendall(f'RTSP/1.0 {code}\r\nCSeq: {cs}\r\n{x}{"Content-Length: %d"%len(b)+chr(13)+chr(10) if b else ""}\r\n{b}'.encode())
    def pk(p,m,ts):
        nonlocal seq; seq+=1; h=struct.pack('>BBHII',0x80,96|(m<<7),seq&65535,ts,7); c.sendall(b'$\0'+struct.pack('>H',len(h+p))+h+p)
    try:
        while 1:
            l=f.readline().decode()
            if not l: return
            H={}; 
            while (x:=f.readline().decode().strip()): k,v=x.split(':',1);H[k]=v.strip()
            me,u,_=l.split(); a=H.get('Authorization','')
            if 'Digest' not in a: rep(H['CSeq'],'WWW-Authenticate: Digest realm="dvr", nonce="abc", algorithm="MD5"\r\n',code='401 Unauthorized'); continue
            md=lambda s:hashlib.md5(s.encode()).hexdigest(); r=re.search('response="(.*?)"',a)[1]; ur=re.search('uri="(.*?)"',a)[1]
            if r!=md(md('admin:dvr:'+PW)+':abc:'+md(me+':'+ur)): rep(H['CSeq'],code='401 Unauthorized'); continue
            if me=='DESCRIBE': U0=u; rep(H['CSeq'],'Content-Base: '+u.split('?')[0]+'/\r\n','v=0\r\nm=video 0 RTP/AVP 96\r\na=control:trackID=3\r\na=rtpmap:96 H264/90000\r\nm=audio 0 RTP/AVP 8\r\na=control:trackID=4\r\n')
            elif me=='SETUP': assert u.endswith('trackID=3'),u; rep(H['CSeq'],'Session: 123;timeout=60\r\n')
            elif me=='PLAY':
                rep(H['CSeq']);A=SUB if 'stream=1' in u or 'stream=1' in U0 else MAIN
                for i,(k,a) in giri(A):
                    ts=i*7500
                    small=[x for x in a if len(x)<1000]; 
                    if k and len(small)>1: pk(b'\x18'+b''.join(struct.pack('>H',len(x))+x for x in small),0,ts); a=[x for x in a if len(x)>=1000]
                    for j,x in enumerate(a):
                        last=j==len(a)-1
                        if len(x)<1300: pk(x,last,ts)
                        else:
                            y=x[1:]
                            for o in range(0,len(y),1300): pk(bytes([x[0]&0xe0|28,(0x80 if o==0 else 0)|(0x40 if o+1300>=len(y) else 0)|x[0]&31])+y[o:o+1300],last and o+1300>=len(y),ts)
                c.close(); return
    except OSError: pass
def srv(p,fn):
    s=socket.socket(); s.setsockopt(1,2,1); s.bind(('127.0.0.1',p)); s.listen(20)
    while 1: threading.Thread(target=fn,args=(s.accept()[0],),daemon=True).start()
if len(sys.argv)>1: print('senza rtsp')
print(len(AU),len(SUB),flush=True)
len(sys.argv)>1 or threading.Thread(target=srv,args=(5554,rtsp),daemon=True).start(); srv(34567,dvrip)
