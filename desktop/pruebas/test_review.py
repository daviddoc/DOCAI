"""Recorrido completo desde una página sintética hasta el archivo local."""
from pathlib import Path
import tempfile
import windows as w
from PySide6.QtTest import QTest
w.data=Path(tempfile.mkdtemp())
app=w.init()
w.QWebEngineView.load=lambda v,u:None
s=w.Window();s.show()
s.show_pair(["ChatGPT","Gemini"])
file=w.data/'Prueba.md'
w.QFileDialog.getSaveFileName=lambda *args:(str(file),'')
v=s.views['ChatGPT'][1]
def page_ok(ok):
    if ok:s.export_all('ChatGPT')
v.loadFinished.connect(page_ok)
v.setHtml('<main><div data-message-author-role=user>Prueba</div><div data-message-author-role=assistant>Un <b>resultado</b></div></main>',w.QUrl('https://chatgpt.com/c/prueba'))
for _ in range(250):
    QTest.qWait(100)
    if file.exists():break
    for d in app.topLevelWidgets():
        if isinstance(d,w.QDialog) and d.isVisible() and d.windowTitle().startswith('Exportar conversación'):
            d.findChild(w.QWebEngineView).page().runJavaScript("document.querySelector('#save')?.click()")
assert file.exists()
text=file.read_text()
assert 'Prueba' in text and '**resultado**' in text and 'mensajes: 2' in text and 'https://chatgpt.com/c/prueba' in text
s.close()
QTest.qWait(250)
