"""Reproduce the code button and manual export on a synthetic, offline chat page."""
import os,base64,html
from pathlib import Path
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/'assets'
reader=(assets/'descarga.js').read_text()
sample='<!DOCTYPE html>\n<html lang="es"><title>DOC Suite – Colección Completa</title>\n  <script>window.executed=true</script>\n</html>\n'
py='def café():\n    return "☕"  \n'
body=f"""<meta charset=utf-8><article><div><button aria-label="Descargar">↓</button><button aria-label="Copiar">C</button>
<pre><code class="language-html"><span>{html.escape(sample)}</span></code></pre></div>
<pre><code class="language-python">{html.escape(py)}</code></pre>
<a href="/download" download="file.xyz">Archivo</a></article>"""
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 p.route('**/*',lambda r:r.fulfill(body=body,content_type='text/html'))
 p.add_init_script(script=(assets/'retain.js').read_text()+'\n;'+(assets/'code.js').read_text())
 p.goto("https://chatgpt.com/c/test")
 p.evaluate("window.docaiDownloadPulse={postMessage:s=>window.pulse=s}")
 p.evaluate("""document.querySelector('button').addEventListener('click',e=>{
    window.originalCalled=!e.defaultPrevented;
    const a=document.createElement('a');a.download='DOC Suite – Colección Completa.html';
    a.href=URL.createObjectURL(new Blob([document.querySelector('code').textContent],{type:'text/html'}));
    a.click();URL.revokeObjectURL(a.href);
 })""")
 p.locator('button').first.click()
 assert p.evaluate("window.originalCalled")
 assert p.evaluate('__docaiFileName(pulse)')=='DOC Suite – Colección Completa.html'
 for i,expected in enumerate([sample,py,sample]):
  if i==0:p.evaluate('window.selected=pulse')
  else:
   labels=p.evaluate('__docaiListFiles()')
   assert len(labels)==3 and 'Código.py' in labels[1],labels
   p.evaluate('window.selected=__docaiSelectFile('+str(2-i)+')[0]')
  key='file'+str(i)
  p.evaluate(reader+"(selected,'"+key+"')")
  p.wait_for_function(key+'.data!==null',timeout=3000)
  assert base64.b64decode(p.evaluate(key+'.data'))==expected.encode()
  assert not p.evaluate('window.executed')
 print('HTML directo y manual, UTF-8, Python, espacios y saltos íntegros OK')
 b.close()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 p.route('**/*',lambda r:r.fulfill(body='<body></body>',content_type='text/html'))
 p.add_init_script(path=assets/'code.js')
 p.goto('https://claude.ai/chat/test')
 kinds={'javascript':'js','typescript':'ts','css':'css','markdown':'md','json':'json','xml':'xml','svg':'svg','yaml':'yaml','kotlin':'kt','java':'java','c++':'cpp','rust':'rs','bash':'sh','powershell':'ps1','sql':'sql','lua':'lua','csv':'csv'}
 for language,ext in kinds.items():
  p.set_content(f'<pre><code class="language-{language}">x</code></pre>')
  assert p.evaluate('__docaiListFiles()[0]').splitlines()[0].endswith('.'+ext),language
 p.set_content('<pre><code>x</code></pre>')
 p.evaluate('__docaiListFiles();document.body.replaceChildren()')
 assert p.evaluate('__docaiSelectFile(0)') is None
 print('17 extensiones adicionales y bloque eliminado OK')
 b.close()
