# rinomina.py <manifest binario> <uscita>: il browser cambia nome per Android (stessa lunghezza), le classi restano quelle
import sys
b=open(sys.argv[1],'rb').read(); V='it.provaadblock.app'; N='it.tvitalia.surfing'; assert len(V)==len(N)
tot=0
for cod in ('utf-8','utf-16le'):
    for coda in ('\0','.DYNAMIC','.androidx','.clipboard'):
        x=(V+coda).encode(cod); y=(N+coda).encode(cod); n=b.count(x); tot+=n; b=b.replace(x,y); print(cod,repr(coda),n)
    x='Prova Adblock\0'.encode(cod); print('nome',b.count(x)); b=b.replace(x,'Browser da TV\0'.encode(cod))
assert tot>=4; open(sys.argv[2],'wb').write(b)
