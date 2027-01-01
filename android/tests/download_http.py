"""Prueba local de una sesión y de respuestas HTTP con el lector JavaScript real."""
import base64, os
from pathlib import Path
from playwright.sync_api import sync_playwright

assets = Path(__file__).resolve().parents[1] / "assets"
reader = (assets / "descarga.js").read_text()
site = "https://chat.invalid"
signed = site + "/content?sig=A%2Fb%3D&v=1"
seen = []
def handle(event):
    req = event["request"]
    url = req["url"]
    seen.append((url,req["headers"].get("Cookie")))
    def fulfill(status=200,body=b"",headers=None,content_type="application/octet-stream"):
        values={"Content-Type":content_type,**(headers or {})}
        cdp.send("Fetch.fulfillRequest",dict(requestId=event["requestId"],responseCode=status,
                 responseHeaders=[dict(name=k,value=v) for k,v in values.items()],
                 body=base64.b64encode(body).decode()))
    if url == site + "/start":
        fulfill(status=302, headers={"Location": signed})
    elif url == signed:
        fulfill(body=b"abc", headers={"Content-Disposition":"attachment; filename=demo.xyz"})
    elif url == site + "/partial":
        fulfill(status=206, body=b"abc", headers={"Content-Range":"bytes 0-2/9"})
    elif url == site + "/expired":
        fulfill(status=403, body=b"expired")
    else:
        fulfill(content_type="text/html", body=b"<body>Chat</body>")

with sync_playwright() as pw:
    browser = pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
    page = browser.new_page()
    page.context.add_cookies([dict(url=site, name="test", value="session",httpOnly=True)])
    cdp = page.context.new_cdp_session(page)
    cdp.on("Fetch.requestPaused",handle)
    cdp.send("Fetch.enable",{})
    page.goto(site+"/")
    for path, error in [("/start",None),("/partial","!partial"),("/expired","!403")]:
        page.evaluate(reader+"(location.origin+'"+path+"','sample')")
        page.wait_for_function("sample.data!==null",timeout=5000)
        data = page.evaluate("sample.data")
        if error:
            assert data == error, data
        else:
            assert base64.b64decode(data) == b"abc"
            assert page.evaluate("sample.meta[0]") == "attachment; filename=demo.xyz"
    assert seen.count((signed,"test=session")) == 1,seen
    browser.close()
    print("Sesión, redirección firmada, nombre, 206 incompleto y 403 OK")
