"""Interfaz PySide6 sin red. Admite un GGUF opcional para verificar la medición."""
import windows as w
from pathlib import Path
import tempfile,sys
from PySide6.QtTest import QTest
w.data=Path(tempfile.mkdtemp())
app=w.init()
urls=[]
def offline(view,url):
    urls.append(url.toString())
    view.setHtml("<p>Prueba</p>")
w.QWebEngineView.load=offline
s=w.Window();s.show()
s.busy=True;s.draw(["Capitales"])
text="| País | Capital |"
for i in range(-1,28):
    s.raw=text.encode()
    s.last_render=0;s.stream()
    assert "País" in s.chat.toPlainText() and s.chat.toPlainText().count("Madrid")==max(0,i)
    text+="\n|---|---|\n" if i<0 else "| España | Madrid |\n"
s.busy=False
s.row["turns"]=["Capitales",text];s.draw()
s.chat_action(w.QUrl("doccopy:1"))
assert app.clipboard().text()==text
s.p["barBottom"]=True
s.panel("ChatGPT");s.panel("Gemini",True);s.order.append("Copilot")
s.cycle_web(1,"ChatGPT")
assert s.active_web=="Gemini"
s.cycle_web(1,"Gemini")
assert s.selected==["ChatGPT","Copilot"]
assert urls[-1]=="https://copilot.cloud.microsoft/home?auth=2&home=1"
assert s.views["Copilot"][0].layout().direction()==w.QBoxLayout.BottomToTop
s.cycle_web(1,"Copilot");assert s.active_web=="ChatGPT"
s.cycle_web(-1,"ChatGPT");assert s.active_web=="Copilot"
assert len(urls)==3
if len(sys.argv)>1:
    path=sys.argv[1]
    s.agent["model"]=path
    def accept():
        b=app.activeModalWidget()
        if isinstance(b,w.QMessageBox):
            for item in b.buttons():
                if item.text()=="Medir" or b.standardButton(item)==w.QMessageBox.Yes:
                    item.click();return
    timer=w.QTimer();timer.timeout.connect(accept);timer.start(100)
    s.optimize();timer.stop()
    req=dict(path=path);s.apply_cpu(req)
    assert req["threads"]>0 and req["batch"]>=32,req
    other=dict(path=path,mtp=True);s.apply_cpu(other);assert "batch" not in other
    print(req)
print("DESKTOP 07 OK")
s.close()
