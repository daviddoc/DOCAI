(()=>{
 // Only in embedded frames. Offer a handle, never expose bytes to the parent.
 if(location.hostname==="challenges.cloudflare.com"||location.pathname.startsWith("/cdn-cgi/"))return;
 const port=window.docaiFrame;
 if(window===window.top||!port||window.__docaiFrameInstalled)return;
 Object.defineProperty(window,"__docaiFrameInstalled",{value:true});
 try{if(self.origin===top.location.origin)return}catch{}
 const keepImages=false;
 const files=new Map(),create=URL.createObjectURL,revoke=URL.revokeObjectURL;
 const key=u=>String(u).split("#",1)[0];
 const limit=32*1024*1024;
 const local=u=>u.startsWith("blob:null/")||u.startsWith("blob:"+self.origin+"/");
 const valid=b=>b&&b.size>0&&b.size<=limit;
 function drop(u){
   clearTimeout(files.get(u)?.timer);files.delete(u);
 }
 function remember(u,b,clicked){
   if(!local(u)||u.length>300)return;
   const old=files.get(u);
   if(old&&(!clicked||old.clicked))return;
   if(old)drop(u);
   if(files.size>=4){
     const idle=[...files].find(([,v])=>!v.clicked);
     if(!idle&&!clicked)return;
     drop(idle?idle[0]:files.keys().next().value);
   }
   files.set(u,{blob:b,clicked,timer:setTimeout(()=>drop(u),clicked?120000:20000)});
   port.postMessage(u);
 }
 URL.createObjectURL=function(b){
   const u=create.apply(this,arguments);
   try{if(valid(b)&&b.type.startsWith("image/")&&keepImages)remember(u,b,false)}catch{}
   return u;
 };
 const localFetch=window.fetch.bind(window);
 function offer(a){
   if(!(a instanceof HTMLAnchorElement))return;
   const u=key(a.href);
   if(!local(u)||files.get(u)?.clicked)return;
   const b=files.get(u)?.blob||localFetch(u).then(r=>r.ok?r.blob():null).catch(()=>null);
   remember(u,b,true);
   if(a.download)port.postMessage(JSON.stringify([u,a.download.slice(0,512)]));
 }
 const click=HTMLAnchorElement.prototype.click;
 HTMLAnchorElement.prototype.click=function(){try{offer(this)}catch{}return click.apply(this,arguments)};
 addEventListener("click",e=>offer(e.composedPath().find(x=>x instanceof HTMLAnchorElement)),true);
 port.onmessage=async e=>{
   const [u,id,i]=JSON.parse(e.data),item=files.get(u);
   if(!item||id.length!==42||!Number.isInteger(i)||i<0)return;
   try{
     const b=await item.blob;
     if(!valid(b))throw Error();
     if(!item.clicked)remember(u,b,true);
     const part=new Uint8Array(await b.slice(i*196608,(i+1)*196608).arrayBuffer());
     const packet=new Uint8Array(50+part.length);
     packet.set(new TextEncoder().encode(id));new DataView(packet.buffer).setUint32(42,i);
     new DataView(packet.buffer).setUint32(46,b.size);
     packet.set(part,50);port.postMessage(packet.buffer);
     if(!part.length)drop(u);
   }catch{port.postMessage("!"+id)}
 };
})();
