"""Simulación local en Chromium. No requiere cuenta ni acceso a Gemini."""
import base64,os
from pathlib import Path
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/"assets"
read=(assets/"descarga.js").read_text()
copy="((readBlob)=>("+(assets/"image-copy.js").read_text()+"))("+read+")"
def consume(p,fn):
    p.evaluate(fn+"(window.url,'chunks')")
    buf=bytearray()
    while True:
        p.wait_for_function("chunks.data!==null",timeout=3000)
        data=p.evaluate("chunks.data")
        assert not data.startswith("!"),data
        if not data:return bytes(buf)
        buf.extend(base64.b64decode(data,validate=True))
        p.evaluate("chunks.next()")
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
    p=browser.new_page()
    p.route("**/*",lambda r:r.fulfill(content_type="text/html",body="<body></body>"))
    p.add_init_script(path=assets/"retain.js")
    p.goto("https://gemini.google.com/app/test")
    p.evaluate("""async()=>{
      const c=document.createElement('canvas');c.width=640;c.height=480;
      c.getContext('2d').fillRect(5,5,50,50);
      window.photo=await new Promise(r=>c.toBlob(r,'image/png'));
      window.url=URL.createObjectURL(photo);
      const img=new Image();img.src=url;document.body.appendChild(img);await img.decode();
      URL.revokeObjectURL(url);
    }""")
    raw=base64.b64decode(p.evaluate("async()=>btoa(String.fromCharCode(...new Uint8Array(await photo.arrayBuffer())))"))
    p.evaluate("__docaiPinFile(url)")
    p.wait_for_timeout(500)
    assert consume(p,read)==raw
    assert p.evaluate("window.__docaiTakeFile(url)===undefined")
    print("Revocación sin enlace, contenido exacto OK")
    assert p.evaluate((assets/"visible-images.js").read_text())[0][1:3]==[640,480]
    assert consume(p,copy).startswith(b'\x89PNG')
    print("Selección y copia PNG visible OK")
    p.evaluate("""async()=>{
       const f=document.createElement("iframe");f.src="/sub";document.body.appendChild(f);
       await new Promise(r=>f.onload=r);
       const w=f.contentWindow;
       window.url=w.URL.createObjectURL(new w.Blob([photo],{type:'image/png'}));
       w.URL.revokeObjectURL(url);f.remove();
       window.__docaiPinFile(url);
    }""")
    assert consume(p,read)==raw
    print("Marco de igual origen eliminado OK")
    p.evaluate("""()=>{
       const real=URL.createObjectURL;
       window.url=real(photo);window.__docaiPinFile(url);URL.revokeObjectURL(url);
    }""")
    assert consume(p,read)==raw
    browser.close()
