from pathlib import Path
import os, zipfile, shutil, subprocess

t = Path(os.environ["T"])
root = t / "pkg"
b = root / "bin"
b.mkdir(exist_ok=True, parents=True)
subprocess.run(["x86_64-w64-mingw32-windres","launcher.rc","-O","coff","-o",t/"icon.o"],check=True)
subprocess.run(
    [
        "x86_64-w64-mingw32-g++",
        "-std=c++17",
        "-municode",
        "-mwindows",
        "-Os",
        "-static",
        "-s",
        "launcher.cpp", t/"icon.o",
        "-o",
        root / "DOC.AI.exe",
    ],
    check=True,
)
zipfile.ZipFile(t / "python.zip").extractall(b)
for wheel in (t / "wheels").glob("*.whl"):
    with zipfile.ZipFile(wheel) as z:
        for n in z.namelist():
            if ".debug." in n:
                continue
            if (
                n.startswith(
                    (
                        "shiboken6/",
                        "PySide6/support/",
                        "PySide6/resources/",
                        "PySide6/plugins/platforms/",
                        "PySide6/plugins/imageformats/",
                        "PySide6/plugins/iconengines/",
                        "PySide6/plugins/tls/",
                        "PySide6/plugins/styles/",
                        "PySide6/translations/qtwebengine_locales/es.",
                        "PySide6/translations/qtwebengine_locales/en-US.",
                    )
                )
                or (
                    n.startswith("PySide6/")
                    and n.count("/") == 1
                    and n.endswith((".dll", ".pyd", ".exe", ".py", ".dat"))
                )
                or "dist-info/licenses" in n
            ):
                z.extract(n, b)
shutil.copy(t / "core/docai-engine.exe", b)
shutil.copytree("assets", b / "assets", dirs_exist_ok=True)
for f in ["credits.txt", "docai.svg", "docai.png", "windows.py","portable.py","updates.py","updates_ui.py"]:
    if Path(f).exists():
        shutil.copy(f, b)
if Path("Windows.md").exists():
    shutil.copy("Windows.md", root / "LEEME.txt")
shutil.copytree("avisos", b/"avisos", dirs_exist_ok=True)
(b/"python312._pth").write_text("python312.zip\n.\n",encoding="ascii")
with zipfile.ZipFile(t/"windows.zip","w",zipfile.ZIP_DEFLATED) as z:
 for p in root.rglob("*"):
  if p.is_file():z.write(p,p.relative_to(root))
shutil.copyfile(root/"DOC.AI.exe",t/"windows.exe")
with zipfile.ZipFile(t/"windows.exe","a",zipfile.ZIP_DEFLATED) as z:
 for p in b.rglob("*"):
  if p.is_file():z.write(p,p.relative_to(root))
