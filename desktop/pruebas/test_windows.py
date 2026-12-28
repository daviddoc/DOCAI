import windows as w
from pathlib import Path
import tempfile
w.data=Path(tempfile.mkdtemp())
w.data.mkdir(exist_ok=True)
app=w.init()
s=w.Window();s.show()
text=Path("pruebas/markdown.md").read_text()
s.busy=True
s.draw(["Dame tres ejemplos."])
for part in [text[:20],text[:160],text]:
 s.raw=part.encode()
 s.last_render=0
 s.stream()
assert s.chat.toPlainText().count("Lisboa")==1 and "**" not in s.chat.toPlainText(), s.chat.toPlainText()
s.busy=False
s.row["turns"]=["Dame tres ejemplos.",text]
s.draw()
s.chat_action(w.QUrl('doccopy:1'))
assert w.QApplication.clipboard().text()==text
assert text in s.markdown()
s.chat_action(w.QUrl("doccode:0"))
assert w.QApplication.clipboard().text()=='print("Madrid")'
assert '<img' not in s.format_message('<img src="http://invalid">')
assert 'Madrid' in s.chat.toPlainText() and '**' not in s.chat.toPlainText()
app.processEvents()
s.grab().save('/tmp/win.png')
s.close()
print('WIN OK')
