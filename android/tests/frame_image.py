"""Simulate Gemini JPEG downloads with removed and cross-origin frames."""
from pathlib import Path
import os,base64,sys
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/'assets'
read=(Path(sys.argv[2]) if len(sys.argv)>2 else assets/'descarga.js').read_text()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 p.route('**/*',lambda r:r.fulfill(body='<body>Chat</body>',content_type='text/html'))
 p.add_init_script(path=Path(sys.argv[1]) if len(sys.argv)>1 else assets/'retain.js')
 p.goto('https://gemini.google.com/app/test')
 p.evaluate("""async()=>{
  const canvas=document.createElement('canvas');canvas.width=1024;canvas.height=1024;
  const c=canvas.getContext('2d'),im=c.createImageData(1024,1024);
  for(let i=0;i<im.data.length;i+=65536)crypto.getRandomValues(im.data.subarray(i,i+65536));
  c.putImageData(im,0,0);
  window.photo=await new Promise(r=>canvas.toBlob(r,'image/jpeg',.95));
  const frame=document.createElement('iframe');frame.src='/same';document.body.appendChild(frame);
  await new Promise(r=>frame.onload=r);
  const w=frame.contentWindow;
  window.file=w.URL.createObjectURL(new w.Blob([photo],{type:'image/jpeg'}));
  frame.remove();__docaiPinFile(file);
 }""")
 result=p.evaluate("""async()=>{const read="""+read+""";
 read(file,'s');const parts=[];
 for(;;){
   for(let i=0;s.data===null;i++){if(i>500)throw Error('timeout');await new Promise(r=>setTimeout(r,5))}
   if(s.data==='')break;
   if(s.data.startsWith('!'))return s.data;
   parts.push(Uint8Array.from(atob(s.data),x=>x.charCodeAt(0)));s.next();
 }
 const a=new Uint8Array(await photo.arrayBuffer()),d=new Uint8Array(await new Blob(parts).arrayBuffer());
 return a.length===d.length&&a.every((v,i)=>v===d[i]);
 }""")
 print("Detached JPEG",result)
 assert result is True
 p.evaluate("""()=>{let f=document.createElement("iframe");f.src='https://images.googleusercontent.com/one';document.body.appendChild(f);return new Promise(r=>f.onload=()=>r(true))}""")
 f=p.frames[-1]
 f.evaluate('''()=>{window.sent=[];window.docaiFrame={postMessage:m=>sent.push(m)}}''')
 f.evaluate((assets/'frame-download.js').read_text())
 result=f.evaluate("""async()=>{
  const a=document.createElement('a'),raw=new Uint8Array(610005).fill(98);
  a.href=URL.createObjectURL(new Blob([raw],{type:'image/jpeg'}));a.download='photo.jpg';
  a.onclick=e=>e.preventDefault();a.click();URL.revokeObjectURL(a.href);
  if(!sent.length||sent[0]!==a.href)return false;
  const id='docai_'+crypto.randomUUID();let count=0;
  for(let i=0;i<6;i++){
    await docaiFrame.onmessage({data:JSON.stringify([a.href,id,i])});
    const frame=sent.pop();
    if(new DataView(frame).getUint32(42)!==i)return false;
    if(new DataView(frame).getUint32(46)!==610005)return false;const block=new Uint8Array(frame,50);
    if(!block.length)return count===raw.length;
    if(!block.every(x=>x===98))return false;
    count+=block.length;
  }
 }""")
 print("Frame proxy",result);assert result is True
 b.close()
