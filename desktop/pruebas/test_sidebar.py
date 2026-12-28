"""Offline Windows layout checks. Run with PYTHONPATH=. QT_QPA_PLATFORM=offscreen."""
from pathlib import Path
import tempfile,sys
import windows as w
from PySide6.QtTest import QTest
w.data=Path(tempfile.mkdtemp())
app=w.init()
loads=[]
def offline(view,url):
    loads.append(url)
    view.setHtml('<body style="background:#172128;color:white;font:18px sans-serif"><p>Documento de prueba</p><textarea>Texto sin enviar</textarea></body>',w.QUrl("https://example.invalid"))
w.QWebEngineView.load=offline
s=w.Window()
s.show()
s.activateWindow()
def wait():
    app.processEvents()
    QTest.qWait(80)
def control():
    wait()
    buttons=[b for b in s.findChildren(w.QPushButton) if b.isVisible() and b.property("sideToggle")]
    assert len(buttons)==1,len(buttons)
    return buttons[0]
def toggle():
    hidden=s.sidebar.isHidden()
    control().click()
    wait()
    assert s.sidebar.isHidden()!=hidden
def key(letter):
    QTest.keyClick(s,letter,w.Qt.ControlModifier)
    wait()
s.input.setPlainText("Texto sin enviar")
toggle()
assert s.sidebar.isHidden() and s.input.toPlainText()=="Texto sin enviar"
key(w.Qt.Key_B)
assert not s.sidebar.isHidden()
s.resize(1920,1020)
s.panel("Gemini")
wait()
panel,web=s.views["Gemini"]
def check():
    wait()
    toolbar=panel.layout().itemAt(0).widget()
    print("Qt",s.width(),s.height(),"bar",toolbar.height(),"y",web.mapTo(s,w.QPoint()).y(),"view",web.width(),web.height(),file=sys.__stdout__)
    assert toolbar.height()<=60 and web.mapTo(s,w.QPoint()).y()<=75
    assert web.height()>s.height()*.79
    assert web.width()>s.width()-(305 if s.sidebar.isVisible() else 50)
check()
old=web.width()
toggle()
check()
assert web.width()-old==s.sidebar.width() and loads and len(loads)==1
for size in [(1366,768),(960,640),(1280,720)]:
    s.resize(*size);check()
s.panel("Claude",True)
s.panel("ChatGPT",True)
s.panel("DeepSeek",True)
toggle()
assert len(s.selected)==4 and all(s.views[n][1].height()>205 for n in s.selected)
toggle()
s.panel("Gemini")
check()
assert len(loads)==4 and s.views["Gemini"][1] is web
s.close()
wait()
s=w.Window()
s.show()
wait()
assert s.sidebar.isHidden()
control()
key(w.Qt.Key_K)
assert not s.sidebar.isHidden() and s.search.hasFocus()
s.close()
print("Sidebar OK",file=sys.__stdout__)
