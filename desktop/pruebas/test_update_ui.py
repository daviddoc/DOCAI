"""Datos sintéticos. No se realizan consultas de red."""
import sys
import windows as w
from updates_ui import Updates
app=w.init()
host=w.QMainWindow()
panel=w.QWidget();form=w.QFormLayout(panel)
u=Updates(host);u.page(form)
u.new=dict(version='1.2.3',date='2026-12-26',size=10485760,notes='### Mejoras\n- **Cambio** en `Ajustes`')
u.refresh()
assert '1.2.3' in u.banner.text() and 'diciembre' in u.msg.text()
assert 'Cambio' in u.notes.toPlainText()
print('Aviso y ajustes OK',file=sys.__stdout__)
