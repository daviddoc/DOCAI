(()=>{
  if(window.__docaiTakeFile || location.protocol!=="https:")return;
  if(location.origin==="null")return;
  const child=window!==window.top;
  if(child){
    try{if(window.top.location.origin!==location.origin)return;}catch(e){return;}
  }
  const clean=url=>String(url).split("#",1)[0];
  const nativeFetch=window.fetch.bind(window);
  // Start the read in the creator's document, even for an object URL made by a worker.
  function resolveLocal(url){
    const c=new AbortController();
    const task=nativeFetch(url,{signal:c.signal,credentials:"omit"}).then(r=>r.ok?r:null).catch(()=>null);
    return {task,controller:c};
  }
  const active=new Map(), pending=new Map(), limit=256*1024*1024;
  const create=URL.createObjectURL, revoke=URL.revokeObjectURL;
  function forget(url){
    const entry=pending.get(url);
    if(entry){clearTimeout(entry.timer);pending.delete(url);entry.controller?.abort()}
  }
  // Keep the exact object briefly even for synthetic downloads with no anchor click.
  const revoked=new Map();
  function drop(url){
    const old=revoked.get(url);
    if(old){clearTimeout(old.timer);revoked.delete(url);}
  }
  function keep(url,blob){
    url=clean(url);
    if(!blob||blob.size>32*1024*1024)return;
    const queued=pending.get(url);
    if(queued?.blob){
      if(queued.controller){queued.controller.abort();queued.controller=null;queued.blob=blob}
      return;
    }
    if(child){window.top.__docaiKeepBlob?.(url,blob);return;}
    drop(url);
    if(revoked.size>=2)drop(revoked.keys().next().value);
    revoked.set(url,{blob,timer:setTimeout(()=>drop(url),15000)});
  }
  if(!child)Object.defineProperty(window,"__docaiKeepBlob",{value:(url,b,name)=>{
    if(typeof url==="string"&&url.startsWith("blob:"+location.origin+"/")&&/\[object (Blob|File)\]/.test(Object.prototype.toString.call(b))){
      if(name&&typeof name==="string"&&b.size<=limit){
        forget(url);
        if(pending.size>=2)forget(pending.keys().next().value);
        pending.set(url,{blob:b,name:name.slice(0,512),timer:setTimeout(()=>forget(url),120000)});
      }else keep(url,b);
    }
  }});
  // Only keep actual attachments or explicitly downloaded blobs. Never guess by image size or URL.
  const originals=new Map(), sources=new WeakMap();
  function removeOriginal(id){
    clearTimeout(originals.get(id)?.timer);originals.delete(id);
  }
  function capture(blob,name,cd,kind,link){
    if(!blob||!(blob.size>0&&blob.size<=32*1024*1024)||!/^\[object (Blob|File)\]$/.test(Object.prototype.toString.call(blob)))return;
    if(child){window.top.__docaiCapture?.(blob,name,cd,kind,link);return}
    const old=[...originals.values()].find(x=>x.blob===blob);
    if(old){if(link)old.link=link;if(name)old.name=name.slice(0,512);if(cd)old.cd=cd.slice(0,2048);return}
    if(originals.size>=2)removeOriginal(originals.keys().next().value);
    const id=create.call(URL,blob);
    revoke.call(URL,id);
    originals.set(id,{blob,link,name:String(name||'').slice(0,512),cd:String(cd||'').slice(0,2048),kind,time:Date.now(),page:location.href,timer:setTimeout(()=>removeOriginal(id),60000)});
  }
  if(!child){
    Object.defineProperty(window,"__docaiCapture",{value:capture});
    Object.defineProperty(window,"__docaiOriginals",{value:()=>[...originals].reverse().filter(([,x])=>x.page===location.href&&Date.now()-x.time<60000)
      .map(([id,x])=>[id,x.blob.type,x.name,x.cd,x.blob.size,Math.floor((Date.now()-x.time)/1000)])});
    window.addEventListener("pagehide",()=>{for(const id of originals.keys())removeOriginal(id)});
  }
  // Observe only a body already requested by the site. No clone, replay or new network request.
  function observe(blob,cd,kind){
    if(!blob)return;
    sources.set(blob,kind);
    if(/^\s*attachment\b/i.test(cd||""))capture(blob,"",cd,kind);
  }
  if(typeof Response!=="undefined"){
    const read=Response.prototype.blob;
    Response.prototype.blob=function(){
      return read.apply(this,arguments).then(blob=>{
        try{if(this.status===200)observe(blob,this.headers.get("content-disposition"),"fetch")}catch{}
        return blob;
      });
    };
  }
  if(typeof XMLHttpRequest!=="undefined"){
    const send=XMLHttpRequest.prototype.send;
    const watched=new WeakSet();
    XMLHttpRequest.prototype.send=function(){
      if(!watched.has(this)){
        watched.add(this);
        this.addEventListener("readystatechange",()=>{
          try{if(this.readyState===4&&this.status===200&&this.responseType==="blob")
            observe(this.response,this.getResponseHeader("content-disposition"),"XHR")}catch{}
        });
      }
      return send.apply(this,arguments);
    };
  }
  Object.defineProperty(window,"__docaiSource",{value:blob=>sources.get(blob)||"Blob"});
  function pin(url){
    url=clean(url);
    const recovered=originals.get(url)||(!pending.has(url)&&[...originals.values()].find(x=>x.link===url));
    if(recovered&&recovered.page===location.href&&Date.now()-recovered.time<60000){
      active.set(url,recovered.blob);removeOriginal(url);
    }
    if(!url.startsWith("blob:"+location.origin+"/"))return;
    const entry=pending.get(url);
    const blob=entry?.blob||active.get(url)||revoked.get(url)?.blob;
    drop(url);
    if(entry?.blob)return;
    const name=entry?.name||blob?.name||"";
    forget(url);
    if(pending.size>=2)forget(pending.keys().next().value);
    // Begin resolving a local blob immediately, before the save dialog opens.
    const {controller,task}=blob?{controller:null,task:blob}:resolveLocal(url);
    active.delete(url);
    pending.set(url,{blob:task,name,controller,timer:setTimeout(()=>forget(url),120000)});
  }
  Object.defineProperty(window,"__docaiPinFile",{value:pin});
  Object.defineProperty(window,"__docaiReleaseFile",{value:url=>{url=clean(url);forget(url);drop(url)}});
  let last=null, recent=null;
  function remember(a){
    if(!(a instanceof HTMLAnchorElement))return;
    const url=clean(a.href), blob=active.get(url)||pending.get(url)?.blob||revoked.get(url)?.blob;
    const label=(a.textContent || a.title || a.getAttribute("aria-label") || "").trim().replace(/^(descargar?|download)\s+/i,"");
    const visible=/^[^/\\\n]{1,220}\.[a-z0-9]{2,8}$/i.test(label)?label:"";
    if(visible && a.isConnected && (a.hasAttribute("download") || /\.(wav|apk)$/i.test(visible)))recent={name:visible,time:Date.now()};
    let name=a.download||blob?.name||"";
    if(!name||/^(content|archivo|download|file)\.(txt|bin)$|\.bin$/i.test(name))name=visible||blob?.name||name;
    if(url.startsWith("blob:") && recent && Date.now()-recent.time<10000 &&
        (!name || /^(content|archivo|download|file)\.txt$|\.bin$/i.test(name))){
      name=recent.name;recent=null;
    }
    if(!blob && !url.startsWith("blob:")){
      if(url.startsWith("https:") && name)last={url,name:name.slice(0,512),time:Date.now()};
      return;
    }
    if(a.hasAttribute?.("download")&&blob){
      try{capture(blob,name,"",sources.get(blob)||"Blob",url)}catch{}
    }
    if(url.startsWith("blob:"+location.origin+"/")&&
       (a.hasAttribute?.("download")||/\.apk$/i.test(name)||blob?.type==="application/vnd.android.package-archive")){
      try{window.top.docaiDownloadPulse?.postMessage(url)}catch{}
    }
    if(child){
      if(blob)window.top.__docaiKeepBlob?.(url,blob,name);
      else if(url.startsWith("blob:"+location.origin+"/"))window.top.__docaiPinFile?.(url);
      return;
    }
    if(pending.get(url)?.controller)return;
    forget(url);
    if(pending.size>=2)forget(pending.keys().next().value);
    pending.set(url,{blob,name:name.slice(0,512),timer:setTimeout(()=>forget(url),120000)});
    if(!blob&&url.startsWith("blob:"))pin(url);
  }
  Object.defineProperty(window,"__docaiFileName",{value:raw=>{const url=clean(raw);return pending.get(url)?.name || active.get(url)?.name || (last?.url===url && Date.now()-last.time<30000?last.name:"")}});
  Object.defineProperty(window,"__docaiTakeFile",{value:url=>{
    url=clean(url);
    const entry=pending.get(url);
    if(entry)entry.controller=null;
    forget(url);
    const blob=entry?.blob || active.get(url) || revoked.get(url)?.blob;
    drop(url);return blob;
  }});
  URL.createObjectURL=function(value){
    const url=create.apply(this,arguments);
    if((value instanceof Blob || /\[object (Blob|File)\]/.test(Object.prototype.toString.call(value))) && value.size<=limit){
      let bytes=value.size;
      for(const b of active.values())bytes+=b.size;
      while(active.size&&(active.size>=16||bytes>64*1024*1024)){
        const oldest=active.keys().next().value;
        bytes-=active.get(oldest).size;active.delete(oldest);
      }
      active.set(url,value);
      // A child may be removed immediately without revoking its URL or dispatching a click.
      if(child&&value.size<=32*1024*1024)window.top.__docaiKeepBlob?.(url,value);
    }
    return url;
  };
  URL.revokeObjectURL=function(url){
    const key=clean(url);
    const known=active.get(key);
    if(!known&&!pending.has(key)&&!revoked.has(key)&&key.startsWith("blob:"+location.origin+"/")){
      if(child)window.top.__docaiPinFile?.(key);
      else if(pending.size<2)pin(key);
    }
    const result=revoke.apply(this,arguments);
    keep(key,known);
    active.delete(key);
    return result;
  };
  // Detached anchors are invisible to window listeners.
  const click=HTMLAnchorElement.prototype.click;
  HTMLAnchorElement.prototype.click=function(){
    remember(this);
    return click.apply(this,arguments);
  };
  window.addEventListener("click",event=>remember(event.composedPath().find(x=>x instanceof HTMLAnchorElement)),true);
})();
