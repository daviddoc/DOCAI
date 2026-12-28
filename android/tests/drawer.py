"""Static navigation checks and approximate width tests with the shipped font (Pillow)."""
from PIL import ImageFont
from pathlib import Path
base=Path(__file__).resolve().parents[1]
src=(base/'src/Main.java').read_text().split('void directory(int mode,boolean focus){')[1].split('final Runnable filter')[0]
assert '0xe8d4' not in src and src.count('notes(null)')==1
for action in ['library("")','history("",0)','section==i','selectSection(j)','DrawerItem.BOOK','DrawerItem.CLOCK','DrawerItem.TAB']:
 assert action in src
count=0
for width in (280,288,320,328,360,380,420,600):
 for scale in (.85,1,1.15,1.3,1.5,2):
  for labels,cell,size in [(['Abiertas','Favoritas','Todas'],(width-20)//3,15),(['Prompts','Historial'],(width-36)//2,14)]:
   font=ImageFont.truetype(str(base/'assets/publicsans.ttf'),round(10*scale*size))
   full=max(font.getlength(x)/10 for x in labels)
   glyph=len(labels)==2 and cell>=full+44
   available=cell-(28 if glyph else 0)-(8 if len(labels)==3 else 12)
   ratio=min(1,available/full)
   assert all(font.getlength(x)/10*ratio+(28 if glyph else 0)<cell for x in labels)
   count+=1
print(count,'combinaciones de fila, ancho y escala correctas')
main=(base/'src/Main.java').read_text()
switch=main.split('void selectSection(int next){')[1].split('void directory(int mode')[0]
assert 'selectTab(' in switch and 'setSelectionFromTop' in switch
assert all(x not in switch for x in ['dismiss(', 'panel(', 'directory(', 'setAdapter(', 'animate('])
assert 'directoryRows.notifyDataSetChanged()' in main
assert 'DrawerPanel p=' in src and 'categoryStrip=p.categories=hs' in src
assert 'selectSection(2)' in main
