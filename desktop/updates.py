"""Comprobación de versiones estable. Solo se instala tras pulsar Actualizar."""
import datetime,hashlib,json,os,re,subprocess,sys,tempfile,time,urllib.request,zipfile,shutil
from pathlib import Path
REPO='daviddoc/DOCAI'
WEB='https://github.com/'+REPO+'/releases'
API='https://api.github.com/repos/'+REPO+'/releases/latest'
def semver(s):
 m=re.fullmatch(r'(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)(?:-([a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*))?(?:\+[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*)?',s)
 if not m:raise ValueError("Versión incorrecta")
 parts=[]
 for x in m[4].split('.') if m[4] else []:
  if x.isdigit() and x!=str(int(x)):raise ValueError("Versión incorrecta")
  parts.append((0,int(x)) if x.isdigit() else (1,x))
 return (*map(int,m.groups()[:3]),not parts,parts)
def require(ok):
 if not ok:raise ValueError("Metadatos de actualización no válidos")
def get(url):
 require(url.startswith('https://'))
 r=urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'DOCAI-actualizador'}),timeout=30)
 require(r.geturl().startswith('https://'))
 return r
def read(url):
 with get(url) as r:b=r.read(524289)
 require(len(b)<=524288)
 return json.loads(b)
def check(current,platform,fetch=read):
 r=fetch(API);tag=r['tag_name'];v=tag[1:]
 require(r['draft'] is False and r['prerelease'] is False and tag.startswith('v') and semver(v)[3] and '+' not in v)
 if semver(v)<=semver(current):return {}
 arch='x64' if platform=='windows' else 'x86_64'
 def asset(name):
  a,=[i for i in r['assets'] if i['name']==name]
  require(a['browser_download_url']==WEB+'/download/'+tag+'/'+name)
  return a
 m=fetch(asset('DOCAI-'+platform+'-'+arch+'.json')['browser_download_url'])
 name=f'DOCAI-{v}-{platform}-{arch}'+{'windows':'.exe','linux':'','linux-appimage':'.AppImage'}[platform]
 a=asset(name)
 if a.get('digest'):require(a['digest'].lower()=='sha256:'+m['sha256'].lower())
 require((m['version'],m['tag'],m['plataforma'],m['arquitectura'],m['canal'],m['archivo'])==(v,tag,platform,arch,'estable',name))
 require(type(m['tamano']) is int and 0<m['tamano']==a['size'] and re.fullmatch('[a-fA-F0-9]{64}',m['sha256']))
 return dict(version=v,url=a['browser_download_url'],sha=m['sha256'].lower(),size=m['tamano'],notes=(r.get('body') or '')[:8000],date=r['published_at'][:10])
def download(r,dest,progress):
 h=hashlib.sha256();n=0;last=-1
 with get(r['url']) as src,open(dest,'wb') as out:
  for b in iter(lambda:src.read(262144),b''):
   n+=len(b);require(n<=r['size']);h.update(b);out.write(b)
   pct=n*100//r['size']
   if pct!=last:progress('Descargando '+r['version']+' · '+str(pct)+' %');last=pct
  out.flush();os.fsync(out.fileno())
 progress('Comprobando…')
 if n!=r['size'] or h.hexdigest()!=r['sha']:raise ValueError("El tamaño o SHA-256 no coincide")
def replace_linux(src,target):
 src.chmod(0o755)
 backup=target.with_name(target.name+'.previous')
 with tempfile.TemporaryDirectory(dir=target.parent,prefix='.docai-respaldo-') as tmp:
  copy=Path(tmp)/'anterior'
  shutil.copy2(target,copy)
  os.replace(copy,backup)
 os.replace(src,target)
 return backup
def install(r,target,pid,progress):
 target=Path(target).resolve()
 with tempfile.TemporaryDirectory(dir=target.parent,prefix='.docai-') as tmp:
  src=Path(tmp)/'nuevo'
  download(r,src,progress)
  if os.name=='nt':
   stage=target.parent/'.docai-nueva'
   if stage.exists():shutil.rmtree(stage)
   with zipfile.ZipFile(src) as z:
    require('bin/windows.py' in z.namelist() and 'bin/pythonw.exe' in z.namelist())
    for item in z.namelist():require(item.startswith('bin/') and '..' not in item and '\\' not in item)
    z.extractall(stage)
   old=target.with_suffix('.exe.old')
   os.replace(target,old)
   try:
    os.replace(src,target)
    subprocess.Popen([str(target),'--esperar',str(pid)],cwd=target.parent)
   except Exception:
    os.replace(old,target);raise
  else:
   backup=replace_linux(src,target)
   env=os.environ.copy()
   for k in ['APPIMAGE','APPDIR','DOC_NATIVE','LD_LIBRARY_PATH','QTWEBENGINEPROCESS_PATH','QTWEBENGINE_RESOURCES_PATH','QTWEBENGINE_LOCALES_PATH']:env.pop(k,None)
   try:subprocess.Popen([str(target),'--esperar',str(pid)],env=env,cwd=target.parent,start_new_session=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
   except OSError:
    os.replace(backup,target);raise
def output(data):print(json.dumps(data),flush=True)
if __name__=='__main__':
 try:
  _,mode,current,platform,*args=sys.argv
  info=check(current,platform)
  if mode=='install':
   ver,path,pid=args
   require(info and info['version']==ver)
   install(info,path,int(pid),lambda text:output({'progress':text}))
   output({'restart':True})
  else:output(info)
 except Exception as e:output({'error':'Sin permiso de escritura. Abre las versiones en GitHub.' if isinstance(e,PermissionError) else str(e)})
