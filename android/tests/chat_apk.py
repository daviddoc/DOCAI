"""Read the actual APK from an instantly revoked download, without DownloadListener."""
import os,sys,base64
from pathlib import Path
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/'assets'
apk=Path(sys.argv[1]).read_bytes()
reader=(assets/'descarga.js').read_text()
def handler(r):
 if r.request.url.endswith('/content'):
  r.fulfill(body=apk,content_type='application/octet-stream')
 else:r.fulfill(body='<body>Chat</body>',content_type='text/html')
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 p.route('**/*',handler)
 p.add_init_script(path=assets/'retain.js')
 p.goto('https://chatgpt.com/c/test')
 p.evaluate("""async()=>{
  window.docaiDownloadPulse={postMessage:s=>window.pulse=s};
  const link=document.createElement('a');
  link.href=URL.createObjectURL(await (await fetch('/content')).blob());
  link.download='DOC.AI.apk';link.onclick=e=>e.preventDefault();
  link.click();URL.revokeObjectURL(link.href);
 }""")
 p.wait_for_timeout(500)
 assert p.evaluate('__docaiPinFile(pulse);__docaiFileName(pulse)')=='DOC.AI.apk'
 p.evaluate(reader+"(pulse,'dl')")
 data=bytearray()
 while True:
  p.wait_for_function('dl.data!==null',timeout=4000)
  block=p.evaluate("()=>{const x=dl.data;if(x)dl.next();return x}")
  if not block:break
  assert not block.startswith('!'),block
  data.extend(base64.b64decode(block,validate=True))
 assert data==apk
 print("APK exacto sin aviso de WebView",len(data))
 b.close()
