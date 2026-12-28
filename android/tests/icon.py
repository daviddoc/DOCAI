from pathlib import Path
from PIL import Image,ImageChops
from zipfile import ZipFile
from io import BytesIO
apk=next(Path('out').glob('DOC.AI-'+__import__("json").loads(Path("../version.json").read_text())["version"]+'*.apk'))
with ZipFile(apk) as z:
 for density,n in zip(('mdpi','hdpi','xhdpi','xxhdpi','xxxhdpi'),(48,72,96,144,192)):
  for suffix in ('','_round'):
   filename='ic_launcher'+suffix+'.png'
   member=next(s for s in z.namelist() if s.startswith('res/mipmap-'+density+'-') and s.endswith('/'+filename))
   image=Image.open(BytesIO(z.read(member))).convert('RGBA')
   assert image.size==(n,n)
   r,g,b,a=image.split()
   assert r.tobytes()==g.tobytes()==b.tobytes()
   assert a.getpixel((0,0))==(0 if suffix else 255)
   assert a.getpixel((n//2,n//2))==255
   assert not ImageChops.multiply(r,ImageChops.invert(a)).getbbox()
   x0,y0,x1,y1=r.getbbox()
   assert abs(x0+x1-n)<=1 and abs(y0+y1-n)<=1
   assert abs(x1-x0-n*(.66 if suffix else .82)*43/48)<2
 print('10 PNG OK')
