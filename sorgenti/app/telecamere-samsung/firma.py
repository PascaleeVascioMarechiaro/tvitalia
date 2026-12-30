#!/usr/bin/env python3
"""Firma un'app Tizen (.wgt) come fa Tizen Studio: autore + distributore pubblico dell'SDK.
uso: firma.py cartella uscita.wgt autore.p12 password_autore distributore.p12 ca_distributore.cer
     firma.py --verifica file.wgt"""
import base64,hashlib,os,re,sys,urllib.parse,zipfile
from cryptography import x509
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.asymmetric import padding
from cryptography.hazmat.primitives.serialization import pkcs12,Encoding
NS='http://www.w3.org/2000/09/xmldsig#'
def b64(b): s=base64.b64encode(b).decode(); return '\n'.join(s[i:i+76] for i in range(0,len(s),76))
def sha(b): return b64(hashlib.sha512(b).digest())
def prop(ruolo):
    t='#AuthorSignature' if ruolo=='author' else '#DistributorSignature'; u='http://www.w3.org/ns/widgets-digsig#'
    p=lambda i,x:f'<SignatureProperty Id="{i}" Target="{t}">{x}</SignatureProperty>'
    return ('<Object Id="prop"><SignatureProperties xmlns:dsp="http://www.w3.org/2009/xmldsig-properties">'+p('profile',f'<dsp:Profile URI="{u}profile"></dsp:Profile>')
        +p('role',f'<dsp:Role URI="{u}role-{ruolo}"></dsp:Role>')+p('identifier','<dsp:Identifier></dsp:Identifier>')+'</SignatureProperties></Object>')
canon=lambda t:re.sub(r'^<(\w+)',rf'<\1 xmlns="{NS}"',t,count=1).encode()
def firma(file,ruolo,chiave,certi):
    ref=lambda u,d,x='':f'<Reference URI="{u}">\n{x}<DigestMethod Algorithm="http://www.w3.org/2001/04/xmlenc#sha512"></DigestMethod>\n<DigestValue>{d}</DigestValue>\n</Reference>\n'
    o=prop(ruolo)
    si=('<SignedInfo>\n<CanonicalizationMethod Algorithm="http://www.w3.org/2001/10/xml-exc-c14n#"></CanonicalizationMethod>\n<SignatureMethod Algorithm="http://www.w3.org/2001/04/xmldsig-more#rsa-sha512"></SignatureMethod>\n'
        +''.join(ref(urllib.parse.quote(n,safe=''),sha(d)) for n,d in sorted(file.items()))
        +ref('#prop',sha(canon(o)),'<Transforms>\n<Transform Algorithm="http://www.w3.org/2006/12/xml-c14n11"></Transform>\n</Transforms>\n')+'</SignedInfo>')
    v=b64(chiave.sign(canon(si),padding.PKCS1v15(),hashes.SHA512()))
    c=''.join(f'<X509Certificate>\n{b64(x.public_bytes(Encoding.DER))}\n</X509Certificate>\n' for x in certi)
    i='AuthorSignature' if ruolo=='author' else 'DistributorSignature'
    return f'<Signature xmlns="{NS}" Id="{i}">\n{si}\n<SignatureValue>\n{v}\n</SignatureValue>\n<KeyInfo>\n<X509Data>\n{c}</X509Data>\n</KeyInfo>\n{o}\n</Signature>'.encode()
def verifica(w):
    z=zipfile.ZipFile(w); n=set(z.namelist())
    for f,fuori in(('author-signature.xml',{'author-signature.xml','signature1.xml'}),('signature1.xml',{'signature1.xml'})):
        t=z.read(f).decode(); si=re.search(r'<SignedInfo>.*</SignedInfo>',t,re.S)[0]; visti=set()
        for u,d in re.findall(r'<Reference URI="([^"]*)">.*?<DigestValue>(.*?)</DigestValue>',si,re.S):
            dati=canon(re.search(r'<Object Id="prop">.*</Object>',t,re.S)[0]) if u=='#prop' else z.read(urllib.parse.unquote(u))
            assert d.split()==sha(dati).split(),(f,u); visti.add(urllib.parse.unquote(u))
        assert visti-{'#prop'}==n-fuori,(f,n-fuori-visti)
        c=[x509.load_der_x509_certificate(base64.b64decode(x)) for x in re.findall(r'<X509Certificate>(.*?)</X509Certificate>',t,re.S)]
        c[0].public_key().verify(base64.b64decode(re.search(r'<SignatureValue>(.*?)</SignatureValue>',t,re.S)[1]),canon(si),padding.PKCS1v15(),hashes.SHA512())
        print('firma valida:',f,'-',c[0].subject.rfc4514_string())
if __name__=='__main__':
    if sys.argv[1]=='--verifica': verifica(sys.argv[2]); sys.exit()
    d,out,ap,pw,dp,dca=sys.argv[1:]
    F={}
    for r,_,ff in os.walk(d):
        for f in ff: p=os.path.join(r,f); F[os.path.relpath(p,d).replace(os.sep,'/')]=open(p,'rb').read()
    F.pop('author-signature.xml',None);F.pop('signature1.xml',None)
    k,c,ca=pkcs12.load_key_and_certificates(open(ap,'rb').read(),pw.encode()); F['author-signature.xml']=firma(F,'author',k,[c]+list(ca))
    k,c,_=pkcs12.load_key_and_certificates(open(dp,'rb').read(),b'tizenpkcs12passfordsigner'); F['signature1.xml']=firma(F,'distributor',k,[c]+x509.load_pem_x509_certificates(open(dca,'rb').read())[:1])
    with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
        for n in sorted(F): z.writestr(n,F[n])
    verifica(out)
