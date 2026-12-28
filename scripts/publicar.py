"""Publicación de borradores. No se sobrescriben versiones estables."""
import sys,json,hashlib,os,datetime,shutil,subprocess,tempfile
from pathlib import Path
import version
platforms={'linux':('x86_64',''),'linux-appimage':('x86_64','.AppImage'),'windows':('x64','.exe'),'android':('arm64','.apk')}
def gh(*args):return subprocess.check_output(['gh',*args],text=True)
def require(cond):
 if not cond:raise ValueError('Borrador, versión o archivo no válido')
def draft(tag):
 require(tag=='v'+version.actual())
 r=json.loads(gh('release','view',tag,'--json','isDraft,tagName,assets'))
 require(r['tagName']==tag and r['isDraft'] is True)
 return {a['name']:a['size'] for a in r['assets']}
def names(p):
 arch,ext=platforms[p]
 return f'DOCAI-{version.actual()}-{p}-{arch}{ext}',f'DOCAI-{p}-{arch}.json'
def package():return 'DOCAI-'+version.actual()+'-windows-x64.zip'
def sha(path):
 h=hashlib.sha256()
 with open(path,'rb') as f:
  for b in iter(lambda:f.read(1048576),b''):h.update(b)
 return h.hexdigest()
def subir(path,p,arch,tag):
 draft(tag);require(platforms[p][0]==arch)
 name,manifest=names(p)
 with tempfile.TemporaryDirectory() as tmp:
  b=Path(tmp)/name;m=Path(tmp)/manifest;shutil.copyfile(path,b)
  d=dict(version=version.actual(),compilacion=int(os.environ['GITHUB_RUN_NUMBER']),commit=version.git('rev-parse','HEAD')[:7],fecha=datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ'),plataforma=p,arquitectura=arch,canal='estable',archivo=name,tamano=b.stat().st_size,sha256=sha(b),tag=tag)
  if p=='android':d['version_code']=version.codigo(version.actual())
  m.write_text(json.dumps(d,indent=2))
  gh('release','upload',tag,str(b),str(m),'--clobber')
def paquete(path,name,tag):
 draft(tag);require(name==package())
 with tempfile.TemporaryDirectory() as tmp:
  b=Path(tmp)/name;shutil.copyfile(path,b);gh('release','upload',tag,str(b),'--clobber')
def comprobar(tag):
 assets=draft(tag);require(assets.get(package(),0)>0)
 with tempfile.TemporaryDirectory() as tmp:
  gh('release','download',tag,'-D',tmp)
  for p,(arch,ext) in platforms.items():
   name,m=names(p);require(assets.get(name,0)>0 and assets.get(m,0)>0)
   d=json.loads((Path(tmp)/m).read_text());b=Path(tmp)/name
   require(d['archivo']==name and d['tamano']==assets[name]==b.stat().st_size and d['sha256']==sha(b))
   require(d['plataforma']==p and d['arquitectura']==arch and d['version']==version.actual() and d['tag']==tag and d['canal']=='estable' and d['commit']==version.git('rev-parse','HEAD')[:7])
   if p=='android':require(d['version_code']==version.codigo(version.actual()))
if __name__=='__main__':dict(subir=subir,paquete=paquete,comprobar=comprobar)[sys.argv[1]](*sys.argv[2:])
