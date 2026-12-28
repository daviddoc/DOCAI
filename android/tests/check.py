from pathlib import Path
from urllib.parse import urlparse
import base64,zipfile
root=Path(__file__).resolve().parents[1]
cat=(root/'assets/catalogo.txt').read_text().splitlines()
urls={n:u for n,u in [line.rsplit(' ',1) for line in cat if not line.startswith('#')]}
assert len(urls)==len(set(urls.values()))==90
assert cat[-2]=="#Repositorios" and urls["GitHub · daviddoc"]=="github.com/daviddoc?tab=repositories"
assert all(urlparse('https://'+u).hostname and '.' in urlparse('https://'+u).hostname for u in urls.values())
assert {'Duck.ai','DuckDuckGo','ChatGPT','Claude','Gemini','Mistral Le Chat','Kimi','NotebookLM','DeepSeek','Google Flow','Google AI Studio','GLM · Z.ai Chat','Z.ai','Euria','Lumo'}<=urls.keys()
with zipfile.ZipFile(root/('out/DOC.AI-'+__import__("json").loads(Path("../version.json").read_text())["version"]+'-arm64.apk')) as z:
 assert z.testzip()==None
 for p in (root/'assets').iterdir(): assert z.read('assets/'+p.name)==p.read_bytes()
print('APK, catálogo y recursos correctos')
