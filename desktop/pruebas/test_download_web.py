"""Offline embedded QtWebEngine test for the Windows frontend."""
from pathlib import Path
import tempfile,sys
import windows as w
from PySide6.QtTest import QTest
with tempfile.TemporaryDirectory() as root:
 w.data=Path(root);app=w.init()
 doc='<!DOCTYPE html><html><title>Mi página</title><body>á\n  ☀</body></html>'
 w.QWebEngineView.load=lambda v,u:v.setHtml('<div data-message-author-role="user">Pregunta</div><div data-message-author-role="assistant">Respuesta<pre><code class="language-html">'+w.html.escape(doc)+'</code></pre></div>',w.QUrl("https://chatgpt.com/offline"))
 s=w.Window();s.show();s.panel("ChatGPT")
 page=s.views["ChatGPT"][1].page()
 QTest.qWait(900)
 results=[]
 page.runJavaScript(w.asset("files.js")+"\n;window.__docaiListFiles();JSON.stringify([location.href,window.__docaiSelectFile(0)])",1,results.append)
 QTest.qWait(400)
 print(results,file=sys.__stdout__,flush=True);assert w.json.loads(results[0])[1][2]==doc
 w.saveas=lambda name,text:results.append(text)
 s.export_all("ChatGPT");QTest.qWait(7900)
 assert len(results)==2 and "Pregunta" in results[-1] and "Respuesta" in results[-1],repr(results)
 w.QFileDialog.getSaveFileName=lambda parent,title,name:(str(w.data/name),"")
 w.finished_path=lambda p:results.append(p)
 page.runJavaScript("""(()=>{const a=document.createElement("a");a.href=URL.createObjectURL(new Blob([%s],{type:"text/plain"}));a.download="archivo.txt";a.click()})()"""%w.json.dumps(doc))
 QTest.qWait(1800)
 assert len(results)==3 and results[-1].name=='Mi página.html' and results[-1].read_bytes()==doc.encode(),(results,s.p.get("downloads"))
 print("QtWebEngine · HTML, Markdown and blob OK",file=sys.__stdout__)
 s.close()
