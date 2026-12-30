/* H.264 Annex B -> MP4 a frammenti, per il video della TV. Tempi in millesimi. */
var Mp4=(function(){'use strict';
function pezzi(d){ /* NAL senza prefisso */
 var L=[],i=0,n=d.length,a=-1,f;
 while(i+2<n){if(d[i+2]>1){i+=3;continue}if(d[i]===0&&d[i+1]===0&&d[i+2]===1){if(a>=0){f=i;while(f>a&&d[f-1]===0)f--;if(f>a)L.push(d.subarray(a,f))}a=i+3;i+=3}else i++}
 if(a>=0&&n>a)L.push(d.subarray(a,n));return L}
function misura(s){
 var r=[],i,p=0,x,pr,cr=1,sep=0,k,j,u,y,w,h,fo,l=0,d=0,su=0,giu=0;for(i=1;i<s.length;i++)if(!(i>2&&s[i]===3&&!s[i-1]&&!s[i-2]))r.push(s[i]);
 function n(q){var v=0;while(q--){v=v*2+(r[p>>3]>>7-(p&7)&1);p++}return v}
 function ue(){var z=0;while(z<31&&p<r.length*8&&!n(1))z++;return Math.pow(2,z)-1+n(z)}
 function se(){var v=ue();return v&1?(v+1)/2:-v/2}
 pr=n(8);n(16);ue();
 if([100,110,122,244,44,83,86,118,128].indexOf(pr)>=0){cr=ue();if(cr===3)sep=n(1);ue();ue();n(1);if(n(1))for(i=0;i<(cr===3?12:8);i++)if(n(1)){u=8;x=8;for(j=0;j<(i<6?16:64);j++){if(x)x=(u+se()+256)%256;u=x||u}}}
 ue();x=ue();if(!x)ue();else if(x===1){n(1);se();se();k=ue();while(k--)se()}
 ue();n(1);w=ue()+1;h=ue()+1;fo=n(1);if(!fo)n(1);n(1);if(n(1)){l=ue();d=ue();su=ue();giu=ue()}
 x=!cr||cr===3||sep?1:2;y=(cr===1?2:1)*(2-fo);w=w*16-x*(l+d);h=(2-fo)*h*16-y*(su+giu);
 return w>0&&h>0&&w<8192&&h<8192?[w,h]:[704,576]}
function b4(n){return[n>>>24,n>>>16&255,n>>>8&255,n&255]}
function box(t){var a=[].slice.call(arguments,1),n=8,i,o=8,u;for(i=0;i<a.length;i++)n+=a[i].length;u=new Uint8Array(n);u.set(b4(n));for(i=0;i<4;i++)u[4+i]=t.charCodeAt(i);for(i=0;i<a.length;i++){u.set(a[i],o);o+=a[i].length}return u}
function z(n){return new Uint8Array(n)}
var M=[0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,64,0,0,0];
function testa(sps,pps){
 var m=misura(sps),w=[m[0]>>8,m[0]&255],h=[m[1]>>8,m[1]&255];
 var avcC=box('avcC',[1,sps[1],sps[2],sps[3],255,225,sps.length>>8,sps.length&255],sps,[1,pps.length>>8,pps.length&255],pps);
 var avc1=box('avc1',[0,0,0,0,0,0,0,1],z(16),w,h,[0,72,0,0,0,72,0,0,0,0,0,0,0,1],z(32),[0,24,255,255],avcC);
 var stbl=box('stbl',box('stsd',[0,0,0,0,0,0,0,1],avc1),box('stts',z(8)),box('stsc',z(8)),box('stsz',z(12)),box('stco',z(8)));
 var minf=box('minf',box('vmhd',[0,0,0,1],z(8)),box('dinf',box('dref',[0,0,0,0,0,0,0,1],box('url ',[0,0,0,1]))),stbl);
 var mdia=box('mdia',box('mdhd',z(12),b4(1000),z(4),[85,196,0,0]),box('hdlr',z(8),[118,105,100,101],z(12),[86,0]),minf);
 var tkhd=box('tkhd',[0,0,0,3],z(8),[0,0,0,1],z(8),z(8),z(8),M,w,[0,0],h,[0,0]);
 return{init:(function(a,b){var u=new Uint8Array(a.length+b.length);u.set(a);u.set(b,a.length);return u})(box('ftyp',[105,115,111,53,0,0,0,1,105,115,111,53,97,118,99,49]),
  box('moov',box('mvhd',z(12),b4(1000),z(4),[0,1,0,0,1,0],z(10),M,z(24),[0,0,0,2]),box('trak',tkhd,mdia),box('mvex',box('trex',z(4),[0,0,0,1,0,0,0,1],z(12))))),
  tipo:'video/mp4; codecs="avc1.'+[sps[1],sps[2],sps[3]].map(function(x){return(x<16?'0':'')+x.toString(16)}).join('')+'"',largo:m[0],alto:m[1]}}
/* L: [{k,t,dur,n:[NAL]}] */
function pezzo(L,seq){
 var i,j,tot=0,S,o,q,T=[],moof,mdat,u;
 for(i=0;i<L.length;i++){S=0;for(j=0;j<L[i].n.length;j++)S+=4+L[i].n[j].length;L[i].s=S;tot+=S;T=T.concat(b4(Math.max(1,Math.round(L[i].dur))),b4(S),L[i].k?[2,0,0,0]:[1,1,0,0])}
 var t=Math.round(L[0].t),tf=box('tfdt',[1,0,0,0],b4(Math.floor(t/4294967296)),b4(t)),n=8+16+8+(16)+20+(20+T.length);
 function trun(d){return box('trun',[0,0,7,1],b4(L.length),b4(d),T)}
 function fai(d){return box('moof',box('mfhd',z(4),b4(seq)),box('traf',box('tfhd',[0,2,0,0,0,0,0,1]),tf,trun(d)))}
 moof=fai(0);moof=fai(moof.length+8);
 u=new Uint8Array(moof.length+8+tot);u.set(moof);o=moof.length;u.set(b4(8+tot),o);u.set([109,100,97,116],o+4);o+=8;
 for(i=0;i<L.length;i++)for(j=0;j<L[i].n.length;j++){q=L[i].n[j];u.set(b4(q.length),o);u.set(q,o+4);o+=4+q.length}
 return u}
return{pezzi:pezzi,misura:misura,testa:testa,pezzo:pezzo}})();
