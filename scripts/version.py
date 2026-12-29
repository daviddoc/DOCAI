import os,json,re,sys,datetime,subprocess,shutil
from pathlib import Path
root=Path(__file__).resolve().parents[1]
def read(p):return (root/p).read_text(encoding="utf8")
def write(p,s):(root/p).write_text(s,encoding="utf8")
def git(*a):return subprocess.check_output(["git",*a],cwd=root,text=True).strip()
def actual():return json.loads(read("version.json"))["version"]
def codigo(v):
 if not re.fullmatch(r'(?:0|[1-9]\d*)\.(?:0|[1-9]\d?)\.(?:0|[1-9]\d?)',v):raise ValueError("Versión no representable en Android")
 a,b,c=map(int,v.split("."));n=a*1000000+b*10000+c*100
 if n>2100000000:raise ValueError("Versión demasiado alta")
 return n
def notas(v):
 s=read("CHANGELOG.md")
 m=re.search(r'^## \['+re.escape(v)+r'\][^\n]*\n(.*?)(?=^## |\Z)',s,re.S|re.M)
 if not m:raise ValueError(v)
 if m[1].strip():return m[1].strip()
 tags=git("tag","--sort=-version:refname","--list","v*").splitlines()
 prev=next((x for x in tags if x!="v"+v),"")
 return git("log","--format=- %s",*((prev+"..HEAD",) if prev else ()))
def subir(tipo):
 old=actual();a=list(map(int,old.split(".")));i=["mayor","menor","parche"].index(tipo)
 a[i]+=1;v=".".join(map(str,a[:i+1]+[0]*(2-i)));codigo(v)
 s=read("CHANGELOG.md");h="## [Sin publicar]"
 if s.count(h)!=1:raise ValueError(h)
 write("CHANGELOG.md",s.replace(h,h+"\n\n## ["+v+"] - "+datetime.date.today().isoformat()))
 write("version.json",json.dumps(dict(version=v))+"\n")
 for p in ["android/README.md","desktop/README.md","desktop/Windows.md","desktop/packaging/check.sh","desktop/packaging/bundle.sh"]:
  write(p,read(p).replace(old,v))
 print("version="+v+"\ntag=v"+v)
def preparar():
 v=actual();c=int(os.getenv("GITHUB_RUN_NUMBER","0")) if os.getenv("GITHUB_ACTIONS")=="true" else 0
 sha=git("rev-parse","HEAD")[:7] if c else ""
 if c and os.getenv("DOC_COMMIT",sha)[:7]!=sha:raise ValueError("Commit incorrecto")
 desc=v+" · compilación "+(str(c)+" · "+sha if c else "local")
 for name in ("marked.js","marked-LICENSE.md"):
  shutil.copyfile(root/"desktop/assets"/name,root/"android/assets"/name)
 for d in ["android","desktop"]:
  for p in (root/"shared").iterdir():shutil.copyfile(p,root/d/"assets"/p.name)
 write("desktop/assets/build.json",json.dumps(dict(version=v,compilacion=c,commit=sha,descripcion=desc),ensure_ascii=False))
 write("android/src/BuildInfo.java",'package es.doca.ia; final class BuildInfo {static final String VERSION="'+v+'", TEXT="'+desc+'";static final int CODE='+str(codigo(v))+', RUN='+str(c)+';}\n')
 (root/"android/out").mkdir(exist_ok=True)
 write("android/out/AndroidManifest.xml",read("android/AndroidManifest.xml").replace("@VERSION@",v).replace("@CODE@",str(codigo(v))))
if __name__=="__main__":
 cmd,*args=sys.argv[1:]
 val=dict(actual=actual,subir=subir,notas=notas,codigo=codigo,preparar=preparar)[cmd](*args)
 if val is not None:print(val)
