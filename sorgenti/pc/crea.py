"""Mette pagina e lettore dentro programma.py.  python3 pc/crea.py pagina.html hls.js uscita.pyw"""
import sys,base64,zlib,os
q=os.path.dirname(os.path.abspath(__file__));z=lambda f:base64.b64encode(zlib.compress(open(f,'rb').read(),9)).decode()
t=open(q+'/programma.py',encoding='utf8').read().replace('@PAGINA@',z(sys.argv[1])).replace('@HLS@',z(sys.argv[2]));open(sys.argv[3],'w',encoding='utf8',newline='\r\n').write(t);print(os.path.getsize(sys.argv[3]))
