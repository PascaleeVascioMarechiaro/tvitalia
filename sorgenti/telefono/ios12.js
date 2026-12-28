/* quello che manca a Safari 12 */
(function(){var h=window.webkit&&webkit.messageHandlers&&webkit.messageHandlers.tvi;if(!h||window.TVI_R)return;var n=0,q={};
window.TVI_R=function(i,s,t){var r=q[i];if(!r)return;if(!s){r.t.push(t);return}delete q[i];r.t.push(t);var x=r.t.join('');
if(s!==200&&r.op==='get')r.no(Error(x||('HTTP '+s)));else r.si({ok:s===200,status:s,text:function(){return Promise.resolve(x)},json:function(){return Promise.resolve().then(function(){return JSON.parse(x)})}})};
window.fetch=function(p){var m=/^\/(get|check)\?u=(.*)$/.exec(p);return new Promise(function(si,no){if(!m)return no(Error('richiesta'));var i=++n;q[i]={si:si,no:no,t:[],op:m[1]};h.postMessage({id:i,op:m[1],u:decodeURIComponent(m[2])})})}})();
if(!Promise.allSettled)Promise.allSettled=function(a){return Promise.all(a.map(function(p){return Promise.resolve(p).then(function(v){return{status:'fulfilled',value:v}},function(e){return{status:'rejected',reason:e}})}))};
if(!String.prototype.matchAll)String.prototype.matchAll=function(r){var o=[],m,x=new RegExp(r.source,r.flags);while((m=x.exec(this)))o.push(m);return o};
(function(){var d=document.getElementById('d');if(!d||d.showModal)return;
Object.defineProperty(d,'open',{get:function(){return d.hasAttribute('open')}});
d.showModal=function(){d.setAttribute('open','')};d.close=function(){d.removeAttribute('open')};
})();
