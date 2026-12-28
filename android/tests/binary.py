"""Simulate WebMessage ArrayBuffer delivery, fallback and backpressure in Chromium."""
import os,sys,hashlib
from pathlib import Path
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/'assets'
apk=Path(sys.argv[1]).read_bytes()
reader=(assets/'descarga.js').read_text()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 p.route('**/*',lambda r:r.fulfill(body=apk,content_type='application/vnd.android.package-archive') if r.request.url.endswith('file') else r.fulfill(body='<body>Chat</body>',content_type='text/html'))
 p.add_init_script(path=assets/'retain.js')
 p.goto('https://chatgpt.com/c/abc')
 for fallback in [False,True]:
  value=p.evaluate("""async fallback=>{
    const key='docai_'+crypto.randomUUID();
    let packets=[],pieces=[],seq=0;
    window.docaiBytes={postMessage(a){packets.push(a)}};
    const url=URL.createObjectURL(await (await fetch('/file')).blob());
    __docaiPinFile(url);URL.revokeObjectURL(url);
    const read="""+reader+""";
    read(url,key,null,true);
    const s=window[key],pause=()=>new Promise(r=>setTimeout(r,1));
    let binary=true;
    for(;;){
      if(binary){
        for(let n=0;!packets.length;n++){if(n>800)throw Error("binary timeout "+s.data?.slice(0,20)+" seq "+seq);await pause()}
        if(packets.length!==1)throw Error('No backpressure');
        const a=packets.shift();
        if(!(a instanceof ArrayBuffer)||a.byteLength>196608+46||new TextDecoder().decode(new Uint8Array(a,0,42))!==key||new DataView(a).getUint32(42)!==seq++)throw Error("Invalid packet");
        if(a.byteLength===46){if(s.data!=="")throw Error(s.data);break}
        if(fallback&&seq===70){s.legacy();binary=false;continue}
        pieces.push(new Uint8Array(a,46));
      }else{
        for(let n=0;s.data===null;n++){if(n>800)throw Error("legacy timeout");await pause()}
        if(s.data==='')break;
        pieces.push(Uint8Array.from(atob(s.data),c=>c.charCodeAt(0)));
      }
      s.next();
    }
    const hash=await crypto.subtle.digest('SHA-256',await new Blob(pieces).arrayBuffer());
    return [Array.from(new Uint8Array(hash),x=>x.toString(16).padStart(2,'0')).join(''),seq];
  }""",fallback)
  assert value[0]==hashlib.sha256(apk).hexdigest()
  print("Binary frames",value[1],"automatic fallback",fallback,"APK identical",len(apk))
 b.close()
