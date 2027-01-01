"""Simulate Gemini's foreign and opaque frames, with a stub for Android's reply proxy."""
import os,sys
from pathlib import Path
from playwright.sync_api import sync_playwright
js=(Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).resolve().parents[1]/'assets/frame-download.js').read_text()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 p.route('**/*',lambda r:r.fulfill(body='<body>Chat</body>',content_type='text/html'))
 p.goto('https://gemini.google.com/app/test')
 for opaque in (False,True):
  p.evaluate("""opaque=>{let f=document.createElement("iframe");if(opaque)f.sandbox="allow-scripts allow-downloads";f.src="https://other.invalid/image";document.body.appendChild(f);return new Promise(r=>f.onload=()=>r(true))}""",opaque)
  frame=p.frames[-1]
  frame.evaluate("()=>{window.sent=[];window.docaiFrame={postMessage:m=>sent.push(m)}}")
  frame.evaluate(js)
  result=frame.evaluate("""async()=>{
    const c=document.createElement("canvas");c.width=880;c.height=880;
    const ctx=c.getContext('2d'),im=ctx.createImageData(c.width,c.height);
    for(let i=0;i<im.data.length;i+=65536)crypto.getRandomValues(im.data.subarray(i,i+65536));
    ctx.putImageData(im,0,0);
    const b=await new Promise(r=>c.toBlob(r,'image/jpeg',.95));
    const a=document.createElement('a');a.href=URL.createObjectURL(b);
    const u=a.href;a.download='gemini.jpg';a.onclick=e=>e.preventDefault();a.click();URL.revokeObjectURL(u);
    if(!sent.includes(u))return [self.origin,'no handle'];
    const id='docai_'+crypto.randomUUID(),expected=new Uint8Array(await b.arrayBuffer());
    let offset=0;
    for(let i=0;i<32;i++){
      await docaiFrame.onmessage({data:JSON.stringify([u,id,i])});
      const packet=sent.pop(),v=new DataView(packet),chunk=new Uint8Array(packet,50);
      if(v.getUint32(42)!==i||v.getUint32(46)!==b.size||!chunk.every((x,j)=>x===expected[offset+j]))throw Error('wrong bytes');
      if(!chunk.length)return [self.origin,offset===b.size,offset,u.startsWith("blob:null/")];
      offset+=chunk.length;
    }
  }""")
  assert frame.evaluate("""async()=>{
    sent.length=0;
    const a=document.createElement('a'),raw='Texto ñ'.repeat(50000);
    a.download='Informe de prueba.md';
    a.href=URL.createObjectURL(new Blob([raw],{type:'text/markdown'}));
    a.onclick=e=>e.preventDefault();a.click();URL.revokeObjectURL(a.href);
    if(sent[0]!==a.href||JSON.parse(sent[1])[1]!==a.download)return false;
    const id='docai_'+crypto.randomUUID(),parts=[];
    for(let i=0;i<5;i++){
      await docaiFrame.onmessage({data:JSON.stringify([a.href,id,i])});
      const part=new Uint8Array(sent.pop(),50);
      if(!part.length)return await new Blob(parts).text()===raw;
      parts.push(part);
    }
    return false;
  }""")
  print(result)
  if len(sys.argv)==1: assert result[1] is True and result[3]==opaque
 b.close()
