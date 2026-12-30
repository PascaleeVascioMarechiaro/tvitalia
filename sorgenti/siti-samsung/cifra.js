/* SHA-256 e AES-256-GCM scritti a mano: il motore della TV del 2016 non li ha. Gli stessi conti del telefono e del box */
var Cifra=(function(){'use strict';
var K=[],R=[],S=[],i,j,n=2,p=1,q=1,x;
function pr(m){for(var f=2;f*f<=m;f++)if(m%f===0)return false;return true}
function fr(v){return(v-Math.floor(v))*4294967296|0}
var H0=[];while(K.length<64){if(pr(n)){if(H0.length<8)H0.push(fr(Math.sqrt(n)));K.push(fr(Math.pow(n,1/3)))}n++}
function sha(b){var l=b.length,N=((l+8>>6)+1)*64,m=new Uint8Array(N),h=H0.slice(),w=[],o,t,a,c,d,e,f,g,k,s0,s1,t1,t2,r;m.set(b);m[l]=128;for(t=0;t<4;t++)m[N-1-t]=l*8>>>8*t&255;
 for(o=0;o<N;o+=64){a=h.slice();for(t=0;t<64;t++){if(t<16)w[t]=m[o+4*t]<<24|m[o+4*t+1]<<16|m[o+4*t+2]<<8|m[o+4*t+3];else{s0=w[t-15];s0=(s0>>>7|s0<<25)^(s0>>>18|s0<<14)^s0>>>3;s1=w[t-2];s1=(s1>>>17|s1<<15)^(s1>>>19|s1<<13)^s1>>>10;w[t]=w[t-16]+s0+w[t-7]+s1|0}
   e=a[4];t1=a[7]+((e>>>6|e<<26)^(e>>>11|e<<21)^(e>>>25|e<<7))+(e&a[5]^~e&a[6])+K[t]+w[t]|0;c=a[0];t2=((c>>>2|c<<30)^(c>>>13|c<<19)^(c>>>22|c<<10))+(c&a[1]^c&a[2]^a[1]&a[2])|0;a=[t1+t2|0,a[0],a[1],a[2],a[3]+t1|0,a[4],a[5],a[6]]}
  for(t=0;t<8;t++)h[t]=h[t]+a[t]|0}
 r=new Uint8Array(32);for(t=0;t<32;t++)r[t]=h[t>>2]>>>24-8*(t&3)&255;return r}
/* tabella S dell'AES */
do{p=p^p<<1^(p&128?0x11b:0);p&=255;q^=q<<1;q^=q<<2;q^=q<<4;q&=255;if(q&128)q^=9;x=q^(q<<1|q>>7)^(q<<2|q>>6)^(q<<3|q>>5)^(q<<4|q>>4);S[p]=(x^0x63)&255}while(p!==1);S[0]=0x63;
function chiave(k){var w=[],t,r=1,i;for(i=0;i<8;i++)w[i]=[k[4*i],k[4*i+1],k[4*i+2],k[4*i+3]];for(;i<60;i++){t=w[i-1].slice();if(i%8===0){t=[S[t[1]]^r,S[t[2]],S[t[3]],S[t[0]]];r=r<<1^(r&128?0x11b:0)}else if(i%8===4)t=[S[t[0]],S[t[1]],S[t[2]],S[t[3]]];w[i]=[w[i-8][0]^t[0],w[i-8][1]^t[1],w[i-8][2]^t[2],w[i-8][3]^t[3]]}return w}
function blocco(w,b){var s=[],g,i,c,t,a,y;for(i=0;i<16;i++)s[i]=b[i]^w[i>>2][i&3];for(g=1;g<15;g++){t=[];for(i=0;i<16;i++)t[i]=S[s[(i+4*(i&3))&15]];if(g<14)for(c=0;c<16;c+=4){a=t.slice(c,c+4);y=a[0]^a[1]^a[2]^a[3];for(i=0;i<4;i++){x=a[i]^a[i+1&3];t[c+i]=a[i]^y^(x<<1^(x&128?0x11b:0))&255}}for(i=0;i<16;i++)s[i]=t[i]^w[g*4+(i>>2)][i&3]}return s}
/* GHASH a quattro bit per volta: una tabella piccola per chiave */
function tavola(h){var T=[],z=[0,0,0,0],v=[p4(h,0),p4(h,4),p4(h,8),p4(h,12)],i,j;for(i=0;i<128;i++){T.push(v.slice());j=v[3]&1;v=[v[0]>>>1,v[1]>>>1|v[0]<<31,v[2]>>>1|v[1]<<31,v[3]>>>1|v[2]<<31];if(j)v[0]^=0xe1000000}
 var M=[],n,m,k,a;for(n=0;n<32;n++){M[n]=[];for(m=0;m<16;m++){a=[0,0,0,0];for(k=0;k<4;k++)if(m&8>>k)for(j=0;j<4;j++)a[j]^=T[n*4+k][j];M[n][m]=a}}return M}
function p4(b,o){return b[o]<<24|b[o+1]<<16|b[o+2]<<8|b[o+3]}
function ghash(M,parti){var y=new Uint8Array(16),z,o,i,k,d,a,b;for(k=0;k<parti.length;k++){d=parti[k];for(o=0;o<d.length;o+=16){for(i=0;i<16&&o+i<d.length;i++)y[i]^=d[o+i];z=[0,0,0,0];for(i=0;i<16;i++){a=M[2*i][y[i]>>4];b=M[2*i+1][y[i]&15];z[0]^=a[0]^b[0];z[1]^=a[1]^b[1];z[2]^=a[2]^b[2];z[3]^=a[3]^b[3]}for(i=0;i<16;i++)y[i]=z[i>>2]>>>24-8*(i&3)&255}}return y}
function gcm(k,iv,d,aad,apre){var w=chiave(k),M=tavola(blocco(w,[0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0])),c=Array.prototype.slice.call(iv).concat([0,0,0,1]),e0=blocco(w,c),n=apre?d.length-16:d.length,o=new Uint8Array(n),i,g,l=new Uint8Array(16),t,s=0;if(n<0)return null;
 var corpo=d.subarray(0,n),cif=apre?corpo:o;function lun(a,v){l[a+4]=v>>>21&255;l[a+4]=v*8>>>24&255;l[a+5]=v*8>>>16&255;l[a+6]=v*8>>>8&255;l[a+7]=v*8&255}lun(0,aad.length);lun(8,n);
 function segno(){t=ghash(M,[aad,cif,l]);for(var i=0;i<16;i++)t[i]^=e0[i]}
 if(apre){segno();for(i=0;i<16;i++)s|=t[i]^d[n+i];if(s)return null}
 for(i=0;i<n;i++){if(i%16===0){for(g=15;g>11;g--){c[g]=c[g]+1&255;if(c[g])break}e=blocco(w,c)}o[i]=d[i]^e[i%16]}
 if(apre)return o;segno();var r=new Uint8Array(n+16);r.set(o);r.set(t,n);return r}
var e;
function testo(t){t=unescape(encodeURIComponent(t));var b=new Uint8Array(t.length),i;for(i=0;i<b.length;i++)b[i]=t.charCodeAt(i);return b}
function daTesto(b){var s='',i;for(i=0;i<b.length;i+=4096)s+=String.fromCharCode.apply(null,Array.prototype.slice.call(b,i,i+4096));return decodeURIComponent(escape(s))}
function caso(n){var b=new Uint8Array(n),i,c=window.crypto||window.webkitCrypto;if(c&&c.getRandomValues)c.getRandomValues(b);else throw new Error('manca il caso');return b}
function esa(b){var s='',i;for(i=0;i<b.length;i++)s+=(b[i]<16?'0':'')+b[i].toString(16);return s}
return{sha:sha,testo:testo,daTesto:daTesto,caso:caso,esa:esa,chiudi:function(k,verso,t){var iv=caso(12),c=gcm(k,iv,testo(t),testo(verso)),r=new Uint8Array(12+c.length);r.set(iv);r.set(c,12);return r},apri:function(k,verso,b){var r=b.length<29?null:gcm(k,b.subarray(0,12),b.subarray(12),testo(verso),true);if(!r)throw new Error('non e\' per noi');return daTesto(r)}}
})();
