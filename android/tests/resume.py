"""Static packaging and state checks, not Android device automation."""
from pathlib import Path
import xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
a="{http://schemas.android.com/apk/res/android}"
app=ET.parse(root/"AndroidManifest.xml").find("application")
assert app.get(a+"theme")=="@style/DocTheme"
for name in ["Main","Local"]:
 activity=next(el for el in app.findall('activity') if el.get(a+'name').endswith('.'+name))
 assert activity.get(a+'launchMode')=='singleTop'
 assert not activity.get(a+'taskAffinity') and not activity.get(a+'excludeFromRecents')
for night in [False,True]:
 res=root/("res/values-night" if night else "res/values")/"theme.xml"
 items={i.get("name"):i.text for i in ET.parse(res).findall("style/item")}
 assert items["android:windowBackground"]==("#000000" if night else "#FFFFFF")
 assert items["android:colorAccent"]==("#FFFFFF" if night else "#000000")
s=(root/"src/Local.java").read_text()
for key in ["conversation","position","follow"]:
 assert s.count('"'+key+'"')>=2
assert 'setIntent(i);startPage()' not in (root/'src/Main.java').read_text()
print("Temas, tarea compartida y estado declarado OK")
