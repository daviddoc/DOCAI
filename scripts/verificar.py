import sys,json,subprocess,tempfile
from pathlib import Path
from publicar import platforms,names,sha,require,package
tag=sys.argv[1]
with tempfile.TemporaryDirectory() as tmp:
 subprocess.run(['gh','release','download',tag,'-D',tmp],check=True)
 root=Path(tmp)
 require((root/package()).is_file())
 for p in platforms:
  name,m=names(p);b=root/name;d=json.loads((root/m).read_text())
  require(d['tag']==tag and d['tamano']==b.stat().st_size and d['sha256']==sha(b))
