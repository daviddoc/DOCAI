import os,sys,unittest,io,hashlib,tempfile,copy,subprocess,shutil,json
from unittest.mock import patch
from pathlib import Path
src=Path(__file__).resolve().parents[1]
sys.path[:0]=[str(src/'desktop'),str(src/'scripts')]
import updates as u,version
class Checks(unittest.TestCase):
 def test_semver(self):
  values='0.9.9 0.21.1 0.22.0-alpha 0.22.0-rc.2 0.22.0-rc.10 0.22.0 1.0.0'.split()
  self.assertEqual(values,sorted(reversed(values),key=u.semver))
  for bad in ['01.2.3','1.2','1.0.0-01','3.0.0-']:
   with self.assertRaises(ValueError):u.semver(bad)
  self.assertEqual(version.codigo('0.22.0'),220000)
 def test_check(self):
  v='0.22.0';tag='v'+v;name='DOCAI-'+v+'-linux-x86_64'
  manifest=dict(version=v,plataforma='linux',arquitectura='x86_64',canal='estable',tag=tag,archivo=name,sha256='a'*64,tamano=3)
  release=dict(draft=False,prerelease=False,tag_name=tag,published_at='2026-12-28T10:00:00Z',assets=[dict(name=x,size=3,browser_download_url=u.WEB+'/download/'+tag+'/'+x) for x in (name,'DOCAI-linux-x86_64.json')])
  def check(m,r):return u.check('0.21.1','linux',lambda url:r if url==u.API else m)
  self.assertEqual(check(manifest,release)['version'],v)
  for key,val in [('version','0.22.1'),('tag','v0.22.1'),('arquitectura','arm64'),('canal','beta'),('plataforma','windows'),('sha256','x'*64),('tamano',4),('archivo','otro')]:
   with self.assertRaises(ValueError):check(dict(manifest,**{key:val}),release)
  for key in ['prerelease','draft']:
   with self.assertRaises(ValueError):check(manifest,dict(release,**{key:True}))
  release['assets'][0]['digest']='sha256:'+'b'*64
  with self.assertRaises(ValueError):check(manifest,release)
  release['assets'][0]['digest']='sha256:'+'a'*64
  self.assertEqual(check(manifest,release)['version'],v)
  release['assets'][0]['browser_download_url']='https://otro.invalid/'
  with self.assertRaises(ValueError):check(manifest,release)
 def test_install(self):
  with tempfile.TemporaryDirectory() as d:
   target=Path(d)/'app';target.write_bytes(b'antigua')
   r=dict(url='url',size=3,sha=hashlib.sha256(b'abc').hexdigest(),version='1.0.0')
   for data in [b'ab',b'xxx',b'abcd']:
    with patch.object(u,'get',return_value=io.BytesIO(data)),self.assertRaises(ValueError):u.install(r,target,1,print)
    self.assertEqual(target.read_bytes(),b'antigua');self.assertEqual(list(Path(d).iterdir()),[target])
   with patch.object(u,'get',return_value=io.BytesIO(b'abc')),patch.object(subprocess,'Popen'):
    u.install(r,target,1,print)
   self.assertEqual(target.read_bytes(),b'abc');self.assertTrue(os.access(target,os.X_OK))
   self.assertEqual((target.parent/'app.previous').read_bytes(),b'antigua')
   target.write_bytes(b'actual')
   with patch.object(u,'get',return_value=io.BytesIO(b'abc')),patch.object(subprocess,'Popen',side_effect=OSError),self.assertRaises(OSError):
    u.install(r,target,1,print)
   self.assertEqual(target.read_bytes(),b'actual')
 def test_draft(self):
  with tempfile.TemporaryDirectory() as tmp:
   root=Path(tmp)
   def run(*a,ok=True):
    env=dict(os.environ,PATH=tmp+os.pathsep+os.environ['PATH'],GITHUB_RUN_NUMBER='3')
    r=subprocess.run(a,cwd=root,env=env,capture_output=True,text=True)
    self.assertEqual(r.returncode==0,ok,r.stderr);return r.stdout.strip()
   for name in ['scripts','desktop/packaging','android']:(root/name).mkdir(parents=True)
   for p in ['version.json','CHANGELOG.md','scripts/version.py','scripts/publicar.py','desktop/README.md','desktop/Windows.md','android/README.md','desktop/packaging/check.sh','desktop/packaging/bundle.sh']:shutil.copy(src/p,root/p)
   run('git','init','-q','-b','main')
   gh=root/'gh';gh.write_text("""#!/usr/bin/env python3
from pathlib import Path
import sys,json,shutil
store=Path('fake');store.mkdir(exist_ok=True)
_,cmd,op,tag,*args=sys.argv
if op=='view':print(json.dumps(dict(isDraft=not Path('closed').exists(),tagName=tag,assets=[dict(name=p.name,size=p.stat().st_size) for p in store.iterdir()])))
elif op=='upload':
 for p in args[:-1]:shutil.copy(p,store)
elif op=='download':
 for p in store.iterdir():shutil.copy(p,args[-1])
else:sys.exit(1)
""");gh.chmod(0o755)
   run(sys.executable,'scripts/version.py','subir','menor')
   run('git','add','.');run('git','-c','user.name=Prueba','-c','user.email=test@example.org','commit','-qm','Prueba')
   v=run(sys.executable,'scripts/version.py','actual');tag='v'+v
   def pub(*args,ok=True):run(sys.executable,'scripts/publicar.py',*args,ok=ok)
   pub('comprobar',tag,ok=False)
   for p in ['linux','linux-appimage','windows','android']:
    pub('subir','version.json',p,dict(windows='x64',android='arm64').get(p,'x86_64'),tag)
   pub('paquete','version.json','DOCAI-'+v+'-windows-x64.zip',tag)
   pub('comprobar',tag)
   (root/'closed').touch();pub('subir','version.json','windows','x64',tag,ok=False)
