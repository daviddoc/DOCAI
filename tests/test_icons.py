"""Verifica los recursos de lanzamiento en sus ubicaciones de empaquetado."""
from pathlib import Path
import struct
import unittest
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parents[1]
A="{http://schemas.android.com/apk/res/android}"
S="{http://www.w3.org/2000/svg}"

class Icons(unittest.TestCase):
    def test_android(self):
        svg=ET.parse(ROOT/"android/icon/docai.svg").getroot()
        self.assertEqual(svg.find(f"{S}path").get("fill"),"#000000")
        self.assertEqual(svg.find(f"{S}g/{S}path").get("d"),"M14.5 32.5l5.5-15 5.5 15")
        vector=ET.parse(ROOT/"android/res/drawable/logo.xml").getroot().find("group")
        for key,value in (("scaleX","1.46"),("scaleY","1.46"),("translateX","18.96"),("translateY","18.96")):
            self.assertEqual(vector.get(A+key),value)
        self.assertIn("M14.5 32.5l5.5-15 5.5 15",vector.findall("path")[1].get(A+"pathData"))
        for d,n in zip(("mdpi","hdpi","xhdpi","xxhdpi","xxxhdpi"),(48,72,96,144,192)):
            for suffix in ("","_round"):
                contents=(ROOT/f"android/res/mipmap-{d}/ic_launcher{suffix}.png").read_bytes()
                self.assertEqual(struct.unpack_from(">II",contents,16),(n,n))

    def test_desktop(self):
        svg=ET.parse(ROOT/"desktop/docai.svg").getroot()
        colors=[stop.get("stop-color") for stop in svg.findall(f"{S}defs/{S}linearGradient/{S}stop")]
        self.assertEqual(colors,["#A78BFA","#5B21B6"])
        self.assertEqual(svg.find(f"{S}g").get("stroke-width"),"2")
        png=(ROOT/"desktop/docai.png").read_bytes()
        self.assertEqual(struct.unpack_from(">II",png,16),(512,512))
        ico=(ROOT/"desktop/docai.ico").read_bytes()
        self.assertEqual(struct.unpack_from("<HHH",ico),(0,1,7))
        sizes=[]
        for i in range(7):
            w,h,_,_,_,_,length,offset=struct.unpack_from("<BBBBHHII",ico,6+i*16)
            sizes.append((w or 256,h or 256))
            self.assertEqual(ico[offset:offset+8],b"\x89PNG\r\n\x1a\n")
            self.assertLessEqual(offset+length,len(ico))
        self.assertEqual(set(sizes),{(n,n) for n in (16,24,32,48,64,128,256)})
