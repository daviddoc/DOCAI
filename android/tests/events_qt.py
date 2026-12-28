"""Simula la señal WebMessage en un documento aislado, sin llamadas de red."""
from PySide6.QtWidgets import QApplication
from PySide6.QtCore import QEventLoop,QUrl,QTimer
from PySide6.QtWebEngineWidgets import QWebEngineView
from pathlib import Path
import json
app=QApplication([])
view=QWebEngineView()
view.show()
page=view.page()
loop=QEventLoop()
page.loadFinished.connect(loop.quit)
page.setHtml('<main></main>',QUrl("https://chatgpt.com/c/prueba"))
loop.exec()
def run(code):
    result=[]
    def done(data):result.append(data);loop.quit()
    page.runJavaScript("JSON.stringify((()=>{"+code+"})())",done)
    loop.exec()
    return json.loads(result[0])
def wait(ms):
    QTimer.singleShot(ms,loop.quit)
    loop.exec()
activity=Path("assets/activity.js").read_text()
idle=Path("assets/idle.js").read_text()
assert run("return "+idle) is True
for html in ['<textarea>mi borrador</textarea>','<div contenteditable=true>escrito</div>','<input type=password>','<button aria-label="Detener respuesta"></button>','<div aria-busy=true></div>']:
    assert run("document.body.innerHTML="+json.dumps(html)+";return "+idle) is False,html
assert run("document.body.innerHTML='';window.msg=[];window.docaiActivityPulse={postMessage:s=>msg.push(s)};window.detect=("+activity+");return detect('chatgpt.com','sample',false,false,true)")==[0,'']
run("""document.body.innerHTML='<button data-testid="stop-button">Stop</button>';return true""")
wait(500)
assert run("return msg")==["change"]
run("""document.body.innerHTML='<section data-message-author-role="assistant">contenido privado</section>';return true""")
wait(3200)
assert run("return msg")==["change","change"]
assert run("return detect('chatgpt.com','sample',false,false,true)")==[2,'']
assert run("return detect('chatgpt.com','sample',false,false,true)")==[0,'']
assert run("return "+idle)
run("detect('chatgpt.com','sample',false,true,true);return true")
assert run("return typeof window.sample")=="undefined"
print("Eventos sin sondeo, privacidad, lectura única, borradores y cierre OK")
