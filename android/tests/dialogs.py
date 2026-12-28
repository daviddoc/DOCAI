"""Static checks for app-owned dialogs and callback wiring (not an Android UI test)."""
from pathlib import Path
src=Path(__file__).resolve().parents[1]/'src'
files={p.name:p.read_text() for p in src.glob('*.java')}
assert all('AlertDialog' not in s for s in files.values())
assert sum(s.count('new InkDialog.Builder(') for s in files.values())>=37
assert '.pick(names,detail,active,' in files['Local.java']
assert 'dialog.setOnDismissListener' in files['Local.java']
assert 'dialog.setMultiChoiceItems' in files['Incoming.java']
assert 'setOnCancelListener(d->a.cancelFile(cb))' in files['Incoming.java']
s=files['InkDialog.java']
for fragment in ['final int i=j','spec.choice.onClick(this,i)','spec.multiple.onClick(this,i,on)','setOnCancelListener(b.canceled)','if(spec.autoClose)dismiss()','a.line(body,true)','a.paper','a.ink']:
 assert fragment in s,fragment
print('Diálogos propios y enlaces de selección, cierre y cancelación comprobados')
