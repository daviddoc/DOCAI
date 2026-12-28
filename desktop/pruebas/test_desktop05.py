"""PYTHONPATH=. python pruebas/test_desktop05.py backup.zip [modelo.gguf motor]"""
from pathlib import Path
import tempfile,sys,json,time,shutil
import windows as w
from PySide6.QtTest import QTest
with tempfile.TemporaryDirectory() as work:
    w.data=Path(work)
    app=w.init()
    s=w.Window();s.show();QTest.qWait(100)
    cards=w.read_cards(sys.argv[1])
    assert len(cards)>0
    assert any(a.get('userProfile') for a in cards)
    w.QFileDialog.getOpenFileName=lambda *args:(sys.argv[1],"")
    def select():
        d=app.activeModalWidget()
        for box in d.findChildren(w.QCheckBox):
            if box.text().startswith('Perfil'):box.setChecked(True)
        d.accept()
    w.QTimer.singleShot(150,select)
    s.import_agents()
    assert s.p['photo']
    assert len(s.d["agents"])==1+sum(not a.get("userProfile") for a in cards)
    s.open(len(s.d["agents"])-1)
    assert s.agent.get("photo") and s.agent["description"] in s.system_prompt()
    assert s.agent["greeting"] in s.chat.toPlainText()
    path=w.data/"test.json";path.write_text(json.dumps({"agents":[{k:s.agent.get(k,"") for k in w.FIELDS}]}))
    copy=w.read_cards(path)[0]
    assert copy["name"]==s.agent["name"] and copy["photo"]
    s.row['turns']=['Consulta','Respuesta '*80]*45
    s.draw();QTest.qWait(50)
    b=s.chat.verticalScrollBar();b.setValue(150);assert s.jump.isVisible()
    cid=s.row["id"];s.close();QTest.qWait(40)
    s=w.Window();s.show();QTest.qWait(200);assert s.row["id"]==cid
    assert abs(s.chat.verticalScrollBar().value()-150)<10
    s.jump.click();assert not s.jump.isVisible()
    if len(sys.argv)>3:
        s.stop()
        w.base=w.data
        engine=w.base/"docai-engine.exe"
        shutil.copy(sys.argv[3],engine)
        s.p.update(ctx=2048,limit=20,warm=True,prime=True,threads=4)
        s.open(0);s.agent.update(model=sys.argv[2],rules="Responde en español, sin rodeos. "*9)
        s.preload()
        for i in range(600):
            if not s.warming:break
            QTest.qWait(30)
        assert s.loaded,s.stats.text()
        s.input.setPlainText("¿Cuál es la capital de España?");s.send()
        for i in range(600):
            if not s.busy:break
            QTest.qWait(30)
        assert "Primer token" in s.stats.text(),s.stats.text()
        print(s.stats.text())
    s.close();print("Windows 0.5 OK")
