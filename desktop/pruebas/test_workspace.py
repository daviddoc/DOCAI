import windows as w
from PySide6.QtTest import QTest
from pathlib import Path
import tempfile,sys
w.data=Path(tempfile.mkdtemp())
app=w.init()
assert w.github_actions(w.QUrl("https://github.com/daviddoc/DOCAI/actions/runs/123#artifacts"))
assert not w.github_actions(w.QUrl("https://github.com.example.org/a/b/actions/runs/123"))
assert not w.github_actions(w.QUrl("https://github.com/login/oauth/authorize"))
w.QWebEngineView.load=lambda v,u:v.setHtml('<h1>Prueba</h1><pre><code class="language-python">print(1)</code></pre>')
s=w.Window();s.show()
def shot(name):
 QTest.qWait(240)
 if len(sys.argv)>1:s.grab().save(sys.argv[1]+'/'+name+'.png')
 print(name,s.width(),s.height(),s.minimumSizeHint(),flush=True)
s.resize(1024,680);shot('local')
s.show_pair(["ChatGPT","Gemini"]);shot('two')
assert s.splitter.count()==2 and s.splitter.orientation()==w.Qt.Horizontal
assert s.sendButton.text()=="Enviar a 2" and s.query.mapTo(s,w.QPoint()).y()<50
assert not s.sendButton.icon().isNull()
s.focus_panel('Gemini');assert s.splitter.count()==1
assert s.recipients()==["Gemini"]
s.focus_panel('Gemini');assert s.splitter.count()==2
s.p["vertical"]=True;s.layout_web();shot('vertical')
s.p["vertical"]=False;s.show_pair(["local","Gemini"]);shot('mixed')
assert s.local.isVisible() and s.views["Gemini"][0].isVisible()
s.show_pair(["Gemini","Claude","ChatGPT","NotebookLM"]);shot('four')
s.show_pair(["ChatGPT",w.REPO]);shot("repo")
assert s.sendButton.text()=="Enviar" and s.recipients()==["ChatGPT"]
s.focus_panel(w.REPO);assert not s.recipients() and s.query.isHidden()
s.open(0);assert s.local.isVisible()
s.close()
s=w.Window();s.show()
s.show_pair(["ChatGPT","Gemini"])
s.splitter.setSizes([320,520])
s.preview_html("ChatGPT","<h1>Hola</h1><p>Texto</p>")
QTest.qWait(120)
assert s.splitter.count()==2 and s.views["ChatGPT"][0].isVisible()
s.focus_panel("ChatGPT")
QTest.qWait(120)
assert s.views["Gemini"][0].isVisible()
s.close()
s=w.Window();s.show()
assert s.workspace()==["ChatGPT","Gemini"]
s.close()
print("Workspace restore OK",file=sys.__stdout__)
s=w.Window();s.show()
def capture_settings():
 d=app.activeModalWidget()
 tabs=d.findChild(w.QTabWidget)
 assert tabs.count()==5
 for j in range(5):
  tabs.setCurrentIndex(j)
  QTest.qWait(20)
  if len(sys.argv)>1:d.grab().save(sys.argv[1]+'/settings'+str(j)+'.png')
 d.reject()
w.QTimer.singleShot(100,capture_settings)
s.settings()
s.close()
print("Settings OK",file=sys.__stdout__)
