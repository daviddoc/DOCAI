from playwright.sync_api import sync_playwright
from pathlib import Path
import os
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
    page=browser.new_page()
    page.route("https://test.invalid/**",lambda r:r.fulfill(content_type="text/html",body="<body></body>"))
    page.add_init_script(path=Path(__file__).resolve().parents[1]/"assets"/"retain.js")
    page.goto("https://test.invalid/")
    for label,bad in [("Mi archivo.wav","555ccc1111111111aaa.bin"),("Mi aplicación.apk","content.txt")]:
        result=page.evaluate("""([label,bad])=>{
          let a=document.createElement("a");
          document.body.append(a); a.href="https://test.invalid/content";
          a.textContent=label;a.onclick=e=>e.preventDefault();a.click();
          let b=document.createElement("a"); b.download=bad;
          b.href=URL.createObjectURL(new Blob(["x"]));b.onclick=e=>e.preventDefault();b.click();
          URL.revokeObjectURL(b.href);
          return [window.__docaiFileName(a.href),window.__docaiFileName(b.href)]
        }""",[label,bad])
        assert result==[label,label],result
    browser.close()
    print("Nombres de enlaces y blobs OK")
