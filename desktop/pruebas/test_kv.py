"""python pruebas/test_kv.py /ruta/docai-engine /ruta/modelo.gguf"""
import json,subprocess,sys,tempfile
from pathlib import Path
with tempfile.TemporaryDirectory() as tmp:
    req=dict(messages=['Habla español.','Esta es una prueba de contexto. '*25+'Responde solo con el nombre de la capital de España.'],session=32,kvPath=str(Path(tmp)/'snapshot.kv'),path=sys.argv[2],ctx=2048,limit=16,threads=5,reason=2,jinja=True,temp=0.1)
    for i in range(2):
        out=subprocess.check_output([sys.argv[1]],input=(json.dumps(req)+'\n').encode())
        rows=[json.loads(line) for line in out.splitlines()]
        stats=rows[-1]
        print(stats,b''.join(bytes.fromhex(t.get('hex','')) for t in rows))
        assert stats['code']>0 and stats.get('savedKV') and (not i or stats['diskTokens']==stats['input']-1)
