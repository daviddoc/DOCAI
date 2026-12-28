"""Simulate the complete catalogue offline. The browser never contacts a service."""
import base64,os
from pathlib import Path
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/'assets'
reader=(assets/'descarga.js').read_text()
sites=[line.rsplit(' ',1)[1] for line in (assets/'catalogo.txt').read_text().splitlines() if line and not line.startswith('#')]
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv('CHROMIUM'))
 ctx=b.new_context()
 ctx.route("**/*",lambda r:r.fulfill(content_type="text/html",body="<body></body>"))
 ctx.add_init_script(path=assets/'retain.js')
 p=ctx.new_page()
 for site in sites:
    p.goto('https://'+site)
    p.evaluate("""()=>{const u=URL.createObjectURL(new Blob([location.host]));URL.revokeObjectURL(u);window.url=u;__docaiPinFile(u)}""")
    p.evaluate(reader+"(url,'testRead')")
    p.wait_for_function('testRead.data!==null',timeout=2000)
    assert base64.b64decode(p.evaluate('testRead.data')).decode()==p.evaluate('location.host'),site
 print("Descarga temporal en",len(sites),"entradas simuladas OK")
 p.goto("https://chatgpt.com")
 q=ctx.new_page();q.goto("https://claude.ai")
 for tab,content in [(p,"A"),(q,"B")]:
    tab.evaluate("""s=>{const u=URL.createObjectURL(new Blob([s.repeat(600000)]));window.url=u;URL.revokeObjectURL(u);__docaiPinFile(u)}""",content)
    tab.evaluate(reader+"(url,'streamFile')")
 for tab,content in [(p,b'A'),(q,b'B')]:
    block=bytearray()
    while True:
        tab.wait_for_function('streamFile.data!==null')
        part=tab.evaluate('streamFile.data')
        if not part:break
        block.extend(base64.b64decode(part,validate=True));tab.evaluate('streamFile.next()')
    assert block==content*600000
 print("Dos pestañas, cuatro bloques por archivo OK")
 p.evaluate("""()=>{window.url=URL.createObjectURL(new Blob(['x']));URL.revokeObjectURL(url);__docaiPinFile(url);__docaiReleaseFile(url)}""")
 assert p.evaluate("__docaiTakeFile(url)===undefined")
 p.evaluate("""()=>{window.fetch=async (url,options)=>{window.sig=options.signal;return new Response(new ReadableStream({start(c){c.enqueue(new Uint8Array(196608))},cancel(){window.cancelled=true}}))}}""")
 p.evaluate(reader+"(location.href,'request')")
 p.wait_for_function('request.data!==null')
 p.evaluate('request.cancel()')
 assert p.evaluate('sig.aborted&&cancelled')
 print("Cancelación y liberación OK")
 b.close()
