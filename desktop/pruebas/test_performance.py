"""PYTHONPATH=. QT_QPA_PLATFORM=offscreen python pruebas/test_performance.py"""
from pathlib import Path
import tempfile,time
import windows as w
w.data=Path(tempfile.mkdtemp())
app=w.init()
s=w.Window()
s.show()
s.row["turns"]=[x for i in range(500) for x in (f"Pregunta {i}!",f"**Respuesta {i}**")]
s.draw()
assert "Pregunta 479!" not in s.chat.toPlainText() and "Pregunta 480!" in s.chat.toPlainText()
assert "Pregunta 0!" in s.markdown()
s.chat_action(w.QUrl("doccopy:961"))
assert app.clipboard().text()=="**Respuesta 480**"
s.more()
assert "Pregunta 460!" in s.chat.toPlainText()
s.order=["ChatGPT","Gemini"]
s.close()
s=w.Window()
s.show()
assert s.order==["ChatGPT","Gemini"] and not s.views and not s.profiles
s.drop("Gemini")
assert s.order==["ChatGPT"]
def wait(ms):
    loop=w.QEventLoop()
    w.QTimer.singleShot(ms,loop.quit)
    loop.exec()
n=s.order[0]
s.d["web"][n]={}
v=w.QWebEngineView()
s.views[n]=(w.QWidget(),v)
p=v.page()
state=w.QWebEnginePage.LifecycleState
for draft in ["borrador",""]:
    v.setHtml(f"<textarea>{draft}</textarea>",w.QUrl("https://example.invalid"))
    wait(600)
    s.inactive[n]=time.monotonic()-500
    s.freeze_tabs()
    wait(400)
    assert p.lifecycleState()==(state.Active if draft else state.Frozen),p.lifecycleState()
s.wake(n)
assert p.lifecycleState()==state.Active
s.close()
print("PERF WINDOWS OK")
