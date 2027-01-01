"""Prueba sin red con el perfil y las ventanas Qt reales."""
import io, base64, tempfile, zipfile, sys
from pathlib import Path
import windows as w
from PySide6.QtTest import QTest

def wait(condition):
    for _ in range(120):
        if condition():return
        QTest.qWait(50)
    raise AssertionError("Tiempo agotado")

with tempfile.TemporaryDirectory() as root:
    w.data=Path(root)
    app=w.init()
    w.QWebEngineView.load=lambda v,u:v.setHtml("<main>Chat</main>")
    doc=w.Window()
    doc.show()
    doc.panel("ChatGPT")
    panel,view=doc.views["ChatGPT"]
    profile=view.page().profile()
    menu=next(m for m in panel.findChildren(w.QMenu) if any("compatibilidad" in a.text() for a in m.actions()))
    action=next(a for a in menu.actions() if "compatibilidad" in a.text())
    doc.d["web"]["ChatGPT"]["zoom"]=1.4
    action.trigger()
    assert view.zoomFactor()==1 and not view.settings().testAttribute(w.QWebEngineSettings.WebAttribute.ForceDarkMode)
    action.trigger()
    assert view.page().profile()==profile and abs(view.zoomFactor()-1.4)<.001
    page=view.page().createWindow(w.QWebEnginePage.WebBrowserWindow)
    assert page.profile()==profile
    popup=w.popups[-1]
    url="https://github.com/x/y/actions/runs/123/artifacts/456?sig=A%2Fb"
    assert w.artifact_url(w.QUrl(url))
    assert not w.artifact_url(w.QUrl(url.replace('github.com','github.com.invalid')))
    page.setHtml(f'<a href="{url}">Linux</a><a href="{url}">Otra</a><a href="https://example.com/artifacts/21">Otro</a>',w.QUrl("https://github.com/x/y/actions/runs/123"))
    wait(lambda: w.github_actions(page.url()) and not page.isLoading())
    calls=[]
    page.download=lambda u,n:calls.append((u.toString(),n))
    w.QInputDialog.getItem=lambda parent,title,prompt,labels,*args:(labels[0],len(labels)==1)
    w.QMessageBox.information=lambda *a:calls.append("error")
    next(b for b in popup.findChildren(w.QPushButton) if "Descargar artefacto" in b.text()).click()
    wait(lambda: calls)
    assert calls[0][0]==url and calls[0][1].endswith(".zip"),calls
    dest=w.data/"prueba.zip"
    parents=[]
    def save(parent,*a):
        parents.append(parent)
        return str(dest),""
    w.QFileDialog.getSaveFileName=save
    w.finished_path=lambda p:None
    def send(payload):
        encoded=base64.b64encode(payload).decode()
        page.runJavaScript("(()=>{let a=document.createElement('a');a.href=URL.createObjectURL(new Blob([Uint8Array.from(atob('"+encoded+"'),c=>c.charCodeAt(0))],{type:'application/zip'}));a.download='prueba.zip';a.click()})()")
    status=popup.findChild(w.QLabel,"transferStatus")
    send(b'<html>Login</html>')
    wait(lambda: 'ZIP no válido' in status.text())
    assert not parents
    buffer=io.BytesIO()
    with zipfile.ZipFile(buffer,'w') as archive:archive.writestr('texto','dato')
    send(buffer.getvalue())
    wait(dest.exists)
    assert dest.read_bytes()==buffer.getvalue() and parents==[popup]
    popup.close()
    doc.close()
    print("Compatibilidad, perfil, selector, ZIP falso, ZIP íntegro y ventana de guardado OK",file=sys.__stdout__)
