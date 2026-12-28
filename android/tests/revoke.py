"""Simulate delayed confirmation after URL revocation."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import base64, os
assets=Path(__file__).resolve().parents[1]/'assets'
read=(assets/'descarga.js').read_text()
with sync_playwright() as pw:
    browser=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
    for fixed in [False, True]:
        page=browser.new_page()
        page.route("https://test.invalid/**",lambda r:r.fulfill(content_type="text/html",body="<body></body>"))
        if fixed: page.add_init_script(path=assets/'retain.js')
        page.goto("https://test.invalid/")
        for attached in [False, True]:
            with page.expect_download(timeout=5000):
                page.evaluate("""attached=>{
                    const a=document.createElement('a');
                    const bytes=new Uint8Array(500007).fill(42);
                    a.href=window.file=URL.createObjectURL(new Blob([bytes]));
                    a.download='DOC.AI-0.14.2-arm64.apk';
                    if(attached)document.body.appendChild(a);
                    a.click();
                    URL.revokeObjectURL(a.href);
                }""",attached)
            page.wait_for_timeout(500)
            if fixed:
                assert page.evaluate('window.__docaiFileName(file)')=='DOC.AI-0.14.2-arm64.apk'
            page.evaluate(read+'(window.file,"parts")')
            data=bytearray()
            while True:
                page.wait_for_function("parts.data!==null",timeout=5000)
                part=page.evaluate("parts.data")
                if not fixed:
                    assert part=="!network"
                    break
                if not part:break
                data.extend(base64.b64decode(part,validate=True))
                page.evaluate("parts.next()")
            if fixed:
                assert data==b'*'*500007
                assert page.evaluate("window.__docaiTakeFile(file)===undefined")
            print(fixed,attached,len(data))
        if fixed:
            assert page.evaluate('''() => {
                const f=new File(["apk"],"Aplicación 1.apk");
                const link=document.createElement("a");
                link.href=URL.createObjectURL(f);
                link.onclick=e=>e.preventDefault();
                link.click();URL.revokeObjectURL(link.href);
                return window.__docaiFileName(link.href);
            }''')=='Aplicación 1.apk'
        page.close()
    browser.close()
