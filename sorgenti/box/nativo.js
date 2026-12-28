/* Fa vedere all'interfaccia il lettore nativo del box con gli stessi comandi che usava per hls.js */
(function(){var S={t:0,b:0,r:0,w:0,h:0,f:0,l:-1},att=null;
window.NATVID={pause:function(){},play:function(){},load:function(){},removeAttribute:function(){}};
function g(o,n,f,s){Object.defineProperty(o,n,{get:f,set:s||function(){},configurable:true})}
g(NATVID,'currentTime',function(){return S.t});g(NATVID,'paused',function(){return false});g(NATVID,'readyState',function(){return S.r});g(NATVID,'videoWidth',function(){return S.w});g(NATVID,'videoHeight',function(){return S.h});
g(NATVID,'buffered',function(){return{length:1,start:function(){return S.t},end:function(){return S.t+S.b}}});
var E={FRAG_PARSING_DATA:'fp',LEVEL_SWITCHED:'ls',ERROR:'er',MANIFEST_PARSED:'mp',CUES_PARSED:'cp',LEVEL_LOADED:'ll',FRAG_LOADED:'fl',BUFFER_APPENDED:'ba',BUFFER_CREATED:'bc'};
function H(){var me=this,sv=-1,sa=-1,ss=-1;me.e={};me.levels=[];me.audioTracks=[];me.subtitleTracks=[];me.noto=false;
 g(me,'currentLevel',function(){return S.l},function(i){sv=i;NAT.traccia('v',i)});g(me,'loadLevel',function(){return S.l},function(i){NAT.traccia('v',i)});g(me,'autoLevelEnabled',function(){return sv<0});
 g(me,'audioTrack',function(){return sa},function(i){sa=i;NAT.traccia('a',i)});g(me,'subtitleTrack',function(){return ss},function(i){if(i===ss)return;ss=i;NAT.traccia('s',i)});me.sa=function(i){sa=i};
 if(NAT.sposta){me.tempo=function(){return S.d>30?{a:Math.min(6,S.d*.1),z:S.z,t:S.p}:null};me.sposta=function(x){NAT.sposta(x)}}}
H.prototype={on:function(n,f){this.e[n]=f},em:function(n,d){if(this.e[n])this.e[n](n,d)},loadSource:function(u){S={t:0,b:0,r:0,w:0,h:0,f:0,l:-1};att=this;NAT.apri(u)},attachMedia:function(){},recoverMediaError:function(){},destroy:function(){if(att===this){att=null;NAT.ferma()}}};
H.Events=E;H.ErrorTypes={MEDIA_ERROR:'media'};window.Hls=H;
window.NATS=function(o){var l=S.l;S=o;if(!att)return;if(o.f)att.em('fp',{type:'video',nb:o.f*10,startDTS:0,endDTS:10});if(l!==o.l)att.em('ls',{})};
window.NATT=function(v,a,s){if(!att)return;var i;att.levels=v;att.audioTracks=a;att.subtitleTracks=s;for(i=0;i<a.length;i++)if(a[i].on)att.sa(i);if(!att.noto){att.noto=true;att.em('mp',{})}};
window.NATC=function(t){if(window.TVI)TVI.testo(t)};
window.NATE=function(n,c){if(att)att.em('er',{fatal:true,type:'rete',details:n+(c?' '+c:'')})};
window.TASTO=function(t,k){var e=document.createEvent('Event');e.initEvent(t,true,true);e.keyCode=k;document.dispatchEvent(e)};
window.NATV=function(si){if(window.TVI)TVI.vita(si)};
})();
