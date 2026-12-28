"""Offline DOM tests using PySide6 QtWebEngine. Run from project root."""
from PySide6.QtWidgets import QApplication
from PySide6.QtCore import QEventLoop,QUrl,QTimer
from PySide6.QtWebEngineWidgets import QWebEngineView
from pathlib import Path
import json
app=QApplication([])
view=QWebEngineView()
view.show()
page=view.page()
test=Path("tests/activity.cjs").read_text()
import re
cases=dict(re.findall(r'''"([a-z.]+)":'(.*?)' '''.strip(),test))
script=Path("assets/activity.js").read_text()
body=test.split('await p.evaluate(',1)[1].split(',{host,response,script});')[0]
expected=[[0,""],None,[1,""],[1,""],[1,""],[1,""],[2,""],[0,""],[2,"Vista previa"],[3,""],None,"undefined"]
assert len(cases)==10
for host,response in cases.items():
    loop=QEventLoop()
    page.loadFinished.connect(loop.quit)
    page.setHtml("<main></main>",QUrl("https://"+host+"/c/example"))
    QTimer.singleShot(5000,loop.quit)
    loop.exec()
    result=[]
    def done(data):result.append(data);loop.quit()
    args=json.dumps(dict(host=host,response=response,script=script))
    page.runJavaScript("JSON.stringify(("+body+")("+args+"))",done)
    loop.exec()
    assert json.loads(result[0])==expected,(host,result)
    print(host,"OK")
    page.loadFinished.disconnect(loop.quit)
