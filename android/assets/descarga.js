((url,key,copy,binary=false)=>{
  const state=window[key]={data:null};
  const limit=256*1024*1024,chunk=196608;
  const controller=new AbortController();
  let reader,stopped=false;
  state.cancel=()=>{stopped=true;controller.abort();if(reader)reader.cancel().catch(()=>{})};
  let seq=0;
  // 42 ASCII bytes of per-transfer ID + a big-endian sequence number.
  function send(bytes){
    if(!binary)return false;
    try{
      const frame=new Uint8Array(46+bytes.length);
      frame.set(new TextEncoder().encode(key));
      new DataView(frame.buffer).setUint32(42,seq++);
      frame.set(bytes,46);
      window.docaiBytes.postMessage(frame.buffer);
      return true;
    }catch{binary=false;return false}
  }
  const fail=reason=>{state.data="!"+reason;send(new Uint8Array(0));state.cancel()};
    state.legacy=()=>{
      binary=false;
      if(state.saved&&state.data===null){
        const f=new FileReader();
        f.onload=()=>{state.data=f.result.split(",")[1]};
        f.onerror=()=>fail("read");
        f.readAsDataURL(new Blob([state.saved]));
      }
    };
  const web=url.startsWith("https:");
  if(!copy&&web&&new URL(url).origin!==location.origin){fail("origin");return}
  const local=url.startsWith("blob:")&&!copy;
  const held=copy||local&&window.__docaiTakeFile?.(url);
  let readingObject=false;
  (async()=>{
    if(local&&window.__docaiTakeFile&&!url.startsWith("blob:"+location.origin+"/")){fail("frame");return}
    let source=held?await held:null;
    if(!source)source=await fetch(url,{credentials:web?"same-origin":"omit",cache:"no-store",signal:controller.signal});
    readingObject=local&&!!source;
    if(!source){fail("network");return}
    const headers=source.headers;
    state.info=[headers?source.status:0,headers?"Web GET":window.__docaiSource?.(source)||"Blob"];
    if(headers&&source.status===206){
      const size=Number(headers.get("content-length"));
      if(!Number.isSafeInteger(size)||size<=0||headers.get("content-range")?.trim().toLowerCase()!=="bytes 0-"+(size-1)+"/"+size){fail("partial");return}
    }
    if(headers&&!source.ok){fail(String(source.status));return}
    const mime=headers?headers.get("content-type")||"":source.type||"";
    const length=headers?Number(headers.get("content-length")):source.size;
    if(length>limit){fail("large");return}
    state.meta=[headers?(headers.get("content-disposition")||"").slice(0,2048):"",mime,source.name||"",length||0,(!headers||(!headers.get("content-encoding")&&source.type!=="cors"))?length||0:0];
    // Slice the original directly, including Blobs inherited from a removed frame.
    const localBlob=headers?null:new Blob([source]);
    let offset=0;
    const stream=headers?source.body:{getReader:()=>({
      cancel:async()=>{},
      read:async()=>{
        if(offset>=source.size)return {done:true};
        const slice=localBlob.slice(offset,offset+chunk);
        const value=new Uint8Array(await slice.arrayBuffer());
        if(!value.length)throw Error("empty slice");
        offset+=value.length;return {done:false,value};
      }
    })};
    if(!stream){fail("empty");return}
    reader=stream.getReader();
    if(stopped){state.cancel();return}
    let rest,total=0,eof=false;
    state.next=async()=>{
      state.data=null;state.saved=null;
      try{
        const buf=new Uint8Array(chunk);let used=0;
        while(used<chunk&&!stopped&&!eof){
          if(!rest?.length){
            const part=await reader.read();
            if(part.done){eof=true;break}
            rest=part.value;
          }
          const size=Math.min(rest.length,chunk-used);
          buf.set(rest.subarray(0,size),used);used+=size;rest=rest.subarray(size);
        }
        if(stopped)return;
        total+=used;
        if(total>limit){fail("large");return}
        if(!total){fail("empty");return}
        if(!used){state.data="";send(new Uint8Array(0));return}
        if(binary){
          state.saved=buf.subarray(0,used);
          if(send(state.saved))return;
        }
        const file=new FileReader();
        file.onload=()=>{if(!stopped)state.data=file.result.split(",")[1]};
        file.onerror=file.onabort=()=>fail("read");
        file.readAsDataURL(new Blob([buf.subarray(0,used)]));
      }catch(e){if(!stopped)fail(readingObject?"blobread":local&&window.__docaiTakeFile?"expired":"network")}
    };
    state.next();
  })().catch(()=>{if(!stopped)fail(readingObject?"blobread":local&&window.__docaiTakeFile?"expired":"network")});
})
