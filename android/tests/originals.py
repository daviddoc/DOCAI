"""Simulate authenticated POST attachments and a lower resolution inline preview."""
from playwright.sync_api import sync_playwright
from pathlib import Path
import base64,os,struct,zlib
assets=Path(__file__).resolve().parents[1]/'assets'
read=(assets/'descarga.js').read_text()
def png(n):
 def chunk(tag,data):
  return struct.pack('>I',len(data))+tag+data+struct.pack('>I',zlib.crc32(tag+data))
 return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',n,n,8,2,0,0,0))+chunk(b'IDAT',zlib.compress((b'\0'+b'\x11\x33\x55'*n)*n))+chunk(b'IEND',b'')
original=png(2048)
calls=[]
def site(route):
 req=route.request
 if req.url.endswith('/app'):
  route.fulfill(content_type='text/html',body='<body></body>')
 elif req.url.endswith('/preview'):
  route.fulfill(content_type='image/png',body=png(128))
 else:
  assert req.method=='POST' and 'sid=ok' in req.all_headers()['cookie']
  calls.append(req.url)
  route.fulfill(content_type='image/png',headers={'Content-Disposition':'attachment; filename="Original.png"'},body=original)
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 ctx=b.new_context()
 ctx.route("**/*",site)
 ctx.add_init_script(path=assets/'retain.js')
 ctx.add_cookies([dict(name='sid',value='ok',url='https://gemini.google.com')])
 p=ctx.new_page()
 p.goto('https://gemini.google.com/app')
 for method in ['fetch','XHR']:
  p.evaluate("""async method=>{
   if(method==='fetch')await (await fetch('/file',{method:'POST'})).blob();
   else await new Promise(resolve=>{let x=new XMLHttpRequest();x.open('POST','/file');x.responseType='blob';x.onload=resolve;x.send()});
   await (await fetch('/preview')).blob();
  }""",method)
  items=p.evaluate('__docaiOriginals()')
  assert len(items)==1 and items[0][4]==len(original) and 'Original.png' in items[0][3]
  p.evaluate("id=>{window.url=id;__docaiPinFile(id)}",items[0][0])
  p.evaluate(read+"(window.url,'readfile')")
  buf=bytearray()
  while True:
   p.wait_for_function('readfile.data!==null',timeout=3000)
   data=p.evaluate('readfile.data')
   assert not data.startswith('!'),data
   if not data:break
   buf.extend(base64.b64decode(data));p.evaluate('readfile.next()')
  assert buf==original and p.evaluate('readfile.info[1]')==method
  print(method,'2048 × 2048 exact PNG; preview 128 × 128 excluded')
 assert len(calls)==2
 with p.expect_download():
  p.evaluate("""()=>{const a=document.createElement('a');a.download='download.wav';a.href=URL.createObjectURL(new Blob(['sample']));a.click();URL.revokeObjectURL(a.href)}""")
 assert p.evaluate('__docaiOriginals()[0][2]')=='download.wav'
 p.evaluate("history.pushState({},'', '/different')")
 assert p.evaluate('__docaiOriginals().length')==0
 b.close()
