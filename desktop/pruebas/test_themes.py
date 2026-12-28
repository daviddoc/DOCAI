import windows as w
from pathlib import Path
import tempfile,sys
from PySide6.QtTest import QTest
with tempfile.TemporaryDirectory() as work:
    w.data=Path(work)
    app=w.init()
    s=w.Window();s.show()
    s.row["turns"]=["¿Puedes preparar un ejemplo?",Path("pruebas/markdown.md").read_text()]
    s.draw()
    assert len(s.scheme["names"])==6
    def inspect():
        d=app.activeModalWidget()
        theme=d.findChild(w.QComboBox)
        for i in range(6):
            theme.setCurrentIndex(i)
            QTest.qWait(40)
            assert s.scheme["name"]==theme.currentText()
            assert "Madrid" in s.chat.toPlainText()
            if len(sys.argv)>1:s.grab().save(sys.argv[1]+"/Win-"+theme.currentText()+".png")
        f=d.findChild(w.QLineEdit)
        for color in ("#ffffff","#000000","#3d35ae"):
            f.setText(color);f.editingFinished.emit()
            assert s.colors["accent"]==color
        if len(sys.argv)>1:d.grab().save(sys.argv[1]+"/Win-settings.png")
        d.accept()
    w.QTimer.singleShot(60,inspect);s.appearance()
    assert s.p["accent"]=="#3d35ae"
    w.QTimer.singleShot(50,lambda:app.activeModalWidget().reject());s.appearance()
    t=w.Window()
    assert t.colors["accent"]=="#3d35ae" and t.scheme["name"]=="Medianoche"
    print("THEMES OK")
