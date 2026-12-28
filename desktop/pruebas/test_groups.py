"""Offline Windows sidebar navigation and filtering."""
from pathlib import Path
import tempfile
import windows as w
from PySide6.QtTest import QTest
w.data=Path(tempfile.mkdtemp())
app=w.init()
s=w.Window()
s.show()
s.activateWindow()
QTest.qWait(80)
def items():
    return [s.list.item(i) for i in range(s.list.count())]
def headers():
    return {i.data(257):i for i in items() if i.data(257) is not None}
assert list(headers())==[0,1,2,3,4] and s.folded=={2,3}
assert any(i.data(256)==0 for i in items())
assert headers()[4].text().find("Repositorios")>=0
assert w.sites[w.REPO]=="github.com/daviddoc?tab=repositories"
assert any(i.data(256)==w.REPO for i in items())
s.order=['Gemini']
s.refresh()
assert items()[1].data(256)=='Gemini'
QTest.mouseClick(s.list.viewport(),w.Qt.LeftButton,pos=s.list.visualItemRect(headers()[2]).center())
assert s.folded=={3}
QTest.keyClick(s.list,w.Qt.Key_Return)
assert s.folded=={2,3}
s.search.setText('perplexity')
assert list(headers())==[3] and any('perplexity' in i.text().lower() for i in items())
s.search.clear()
assert list(headers())==[0,1,2,3,4] and s.folded=={2,3}
s.close()
print('Groups OK')
