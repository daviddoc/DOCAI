from pathlib import Path
import tempfile,sys,zipfile,os,wave
src=(Path(__file__).resolve().parents[1]/"windows.py").read_text()
exec(src[src.index("import re\nfrom urllib.parse import parse_qs"):src.index("def complete_download(")])
assert suggest_file("content.txt","https://example.org/content?filename=Mi%20app.apk","text/plain")=="Mi app.apk"
with tempfile.TemporaryDirectory() as d:
    p=Path(d)/"content.txt"
    p.write_bytes(Path(sys.argv[1]).read_bytes())
    assert checked_file(p,True).name=="Aplicación.apk"
    q=Path(d)/"acbbfa0a23c31789aebe11123d.bin"
    with wave.open(str(q),"wb") as w:
        w.setparams((1,2,44100,0,"NONE",""));w.writeframes(bytes(2048))
    (Path(d)/"Audio.wav").write_bytes(b"old")
    assert checked_file(q,False)==q
    assert checked_file(q,True).name=="Audio (1).wav"
    assert (Path(d)/"Audio.wav").read_bytes()==b"old"
    bad=Path(d)/"falso.apk"
    bad.write_text("<html>login</html>")
    assert checked_file(bad,True).suffix==".part"
    with zipfile.ZipFile(bad,"w") as z:z.writestr("prueba","texto")
    assert identify_file(bad)==".zip"
print("Windows · APK, WAV, MIME, ZIP, HTML, colisiones y nombre manual OK")
