"""Prueba del proceso local con un modelo de texto y muestreo determinista."""
import json,subprocess,sys,time
p=subprocess.Popen([sys.argv[1]],stdin=subprocess.PIPE,stdout=subprocess.PIPE,text=True)
def ask(messages,limit,sid=42):
    req=dict(path=sys.argv[2],messages=messages,ctx=2048,session=sid,limit=limit,temp=0.,threads=4,reason=2,jinja=True)
    t=time.monotonic()
    p.stdin.write(json.dumps(req)+"\n");p.stdin.flush()
    first=None;answer=b''
    while True:
        r=json.loads(p.stdout.readline())
        if "hex" in r:
            if first is None:first=time.monotonic()-t
            answer+=bytes.fromhex(r["hex"])
        if "code" in r:
            print(r["code"],r.get("input"),r.get("reused"),first)
            assert r["code"]>=0
            return r,answer
try:
    sysmsg="Responde en español, sin rodeos. "*9
    ask([sysmsg,""],1)
    hot,a=ask([sysmsg,"¿Cuál es la capital de España?"],16)
    cold,b=ask([sysmsg,"¿Cuál es la capital de España?"],16,43)
    assert a and a==b and hot["reused"]>20 and cold["reused"]==0
finally:
    p.stdin.close();p.wait(timeout=10)
