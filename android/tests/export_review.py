"""Prueba sin red de la vista local y del transporte por fragmentos."""
import base64,io,json,os,zipfile
from pathlib import Path
from playwright.sync_api import sync_playwright
assets=Path(__file__).resolve().parents[1]/'assets'
html=(assets/'export.html').read_text().replace('/*MARKED*/',(assets/'marked.js').read_text())
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv('CHROMIUM'))
 p=b.new_page()
 p.on('pageerror',lambda e: print('Error',e,flush=True))
 p.route('https://docai.invalid/',lambda route:route.fulfill(body=html,content_type='text/html'))
 rows=[dict(role='user',text='Pregunta 🌍',media=[]),dict(role='assistant',text='**Uno**\n\n| País | Capital |\n| --- | --- |\n| España | Madrid |\n\n~~~js\nx = 2\n~~~\n<img onerror=alert(1)> [test](javascript:alert(1))',media=[0,1,2])]
 def start():
  p.goto('https://docai.invalid/')
  p.evaluate("()=>{init('ChatGPT','Maestro')}")
  assert p.evaluate('next()')==['get',-1,0]
  raw=json.dumps(dict(rows=rows,partial=False,title='Viaje: "Día 1"',url='https://chatgpt.com/c/abc'))
  p.evaluate('s=>receive(s,false)',raw[:30])
  p.evaluate('s=>receive(s,true)',raw[30:])
  assert p.locator('article').count()==len(rows)
 def export():
  p.click('#save')
  out=bytearray()
  while True:
   p.wait_for_function('()=>!!(request||output||!busy)',timeout=5000)
   msg=p.evaluate('next()')
   assert msg,p.inner_text('#status')
   if msg[0]=='get':
    uri=['data:image/png;base64,iVBORw0KGgo=','data:application/pdf;base64,JVBERi0=',''][msg[1]]
    p.evaluate('uri=>receive(uri,true)',uri);continue
   out.extend(base64.b64decode(msg[3]))
   if msg[4]:break
  p.evaluate('ready()')
  return msg[1],out,msg[5]
 def upload(data):
  p.set_input_files('#file',dict(name='Viaje.md',mimeType='text/markdown',buffer=bytes(data)))
  p.wait_for_function('()=>!!previous||!!document.getElementById("status").textContent')
 start()
 n,md,m=export()
 assert n.endswith('.md') and 'mensajes: 2' in md.decode() and '🌍' in md.decode()
 p.click('#assistant');assert 'Pregunta' not in export()[1].decode()
 p.click('#all');p.check('#include')
 n,z,m=export();assert n.endswith('.zip') and m==1
 with zipfile.ZipFile(io.BytesIO(z)) as f:
  assert not f.testzip() and len(f.namelist())==3
  assert all(name in f.read(f.namelist()[0]).decode() for name in f.namelist()[1:])
 p.select_option('#format','html')
 n,h,m=export()
 assert '<table>' in h.decode() and '<pre>' in h.decode() and 'data:image/png' in h.decode() and '<img onerror' not in h.decode() and 'href="javascript:' not in h.decode()
 rows.append(dict(role='user',text='Segunda pregunta'+'🌍'*30000,media=[]))
 start();upload(md+b'Mis notas\n')
 n,added,m=export()
 assert n=='Viaje.md' and added.decode().count('## Maestro')==2 and added.decode().endswith('Mis notas\n') and 'mensajes: 3' in added.decode()
 start();upload(added);assert 'ya contiene' in p.inner_text('#status')
 start();upload(md.replace(b'/abc',b'/otro'));assert 'otra conversaci' in p.inner_text('#status')
 start();upload(md.replace(b'Pregunta',b'Cambio'));assert 'cambiado' in p.inner_text('#status')
 print('Vista previa, selección, ZIP, HTML seguro, Unicode, actualización y conflictos OK')
 p=b.new_page()
 p.route('https://chatgpt.com/**',lambda r:r.fulfill(content_type='text/html',body='<main><div data-message-author-role=user>Prueba</div><div data-message-author-role=assistant>Recursos <a download="prueba.pdf">PDF</a><img alt="Prueba"></div></main>'))
 p.goto('https://chatgpt.com/c/abc?secret=1234')
 p.evaluate("""()=>{document.querySelector('a').href=URL.createObjectURL(new Blob(['%PDF-'+'a'.repeat(65000)],{type:'application/pdf'}));document.querySelector('img').src=URL.createObjectURL(new Blob(['photo'],{type:'image/png'}))}""")
 p.evaluate((assets/'conversation.js').read_text(),'s1')
 p.wait_for_function('s1.done')
 info=json.loads(p.evaluate('s1.pull(-1,0)')[0])
 assert info['url']=='https://chatgpt.com/c/abc' and info['rows'][1]['media']==[0,1],info
 for i in [0,1]:
  text=''
  for _ in range(500):
   result=p.evaluate('([i,offset])=>s1.pull(i,offset)',[i,len(text)])
   if result==False:continue
   text+=result[0]
   if result[1]:break
  assert len(text)>24
 b.close()
