"""Perfil de escritorio. Los dos clientes usan las mismas tablas SQLite de Linux."""
import base64
import hashlib
import json
import os
from pathlib import Path
import shutil
import sqlite3
import sys
import tempfile
import time
import uuid
from contextlib import closing

SCHEMA = """
CREATE TABLE IF NOT EXISTS prefs(name TEXT PRIMARY KEY,value TEXT);
CREATE TABLE IF NOT EXISTS agents(id TEXT PRIMARY KEY,data TEXT);
CREATE TABLE IF NOT EXISTS chats(id TEXT PRIMARY KEY,agent TEXT,title TEXT,draft TEXT,stamp INTEGER);
CREATE TABLE IF NOT EXISTS history(who TEXT,q TEXT,a TEXT,chat TEXT,stamp INTEGER);
CREATE INDEX IF NOT EXISTS history_chat ON history(chat);
CREATE TABLE IF NOT EXISTS prompts(category TEXT,title TEXT,body TEXT);
"""
# Solo parámetros con las mismas unidades. Los de hardware quedan por sistema.
FIELDS = {k:(k,str) for k in ('theme','accent','user')}
FIELDS.update({k:(k,int) for k in ('ctx','limit','freeze','hibernate')})
FIELDS.update({k:(k,bool) for k in ('restore','resumeLocal','vertical','sidebarCollapsed','barBottom','autoUpdates')})
FIELDS.update(tabs=('max',int),lastChat=('resumeId',str),lastPos=('resumePos',int),lastTurns=('resumePages',int))
WEB = ('zoom','pin','dark','compatible')


def encode(value):
    return json.dumps(value,ensure_ascii=False,separators=(',',':'))


def session_id(key):
    # llama.cpp recibe un entero positivo, aunque Linux identifica el chat por UUID.
    if str(key).isdigit() and 0<int(key)<2**63:
        return int(key)
    return int(hashlib.sha256(str(key).encode()).hexdigest()[:15],16) or 1


def resolve(root,value):
    if not value or not value.startswith('@docai/'):
        return value or ''
    path=(root/value[7:]).resolve()
    if any(path.is_relative_to(root/folder) for folder in ('Modelos','Datos/avatars')):
        return str(path)
    return ''


def relative(root,value):
    if value and Path(value).is_absolute():
        path=Path(value).resolve()
        if path.is_relative_to(root/'Modelos') or path.is_relative_to(root/'Datos/avatars'):
            return '@docai/'+path.relative_to(root).as_posix()
    return value


def portrait(root,raw):
    if not raw:
        return ''
    path=root/'Datos/avatars'/hashlib.sha256(raw).hexdigest()
    path.parent.mkdir(exist_ok=True)
    if not path.exists():
        tmp=path.with_suffix('.tmp')
        tmp.write_bytes(raw)
        tmp.replace(path)
    return relative(root,str(path))


def photo_text(root,value):
    if not value or not value.startswith('@docai/Datos/avatars/'):
        return ''
    file=Path(resolve(root,value))
    if file.is_file() and file.stat().st_size<=4<<20:
        return base64.b64encode(file.read_bytes()).decode('ascii')
    return ''


class Store:
    def __init__(self,data,db):
        self.root=data.resolve().parent
        self.db=db
        self.lengths={}
        self.drafts={}
        self.web_count=self.prompt_count=0
        self.favorites=set()

    def load(self,defaults):
        db=self.db
        prefs=dict(db.execute('SELECT name,value FROM prefs'))
        if not prefs.get('seed') and not db.execute('SELECT 1 FROM agents').fetchone():
            self.save(defaults)
            return defaults
        p=json.loads(prefs.get('windowsPrefs','{}'))
        for key,(name,kind) in FIELDS.items():
            if name in prefs:
                p[key]=prefs[name]=='1' if kind is bool else kind(prefs[name] or ('0' if kind is int else ''))
        p['photo']=photo_text(self.root,prefs.get('photo'))
        opened=json.loads(prefs.get('tabsJson','[]'))
        layout=json.loads(prefs.get('layoutJson','[]'))
        p['layout']=(['local'] if len(layout)==1 and p.get('lastChat') else [])+layout
        web={n:{} for n in opened}
        self.favorites={k[4:] for k,v in prefs.items() if k.startswith('fav:') and v=='1'}
        for key,value in prefs.items():
            field,_,site=key.partition(':')
            if field in WEB and site:
                web.setdefault(site,{})[field]=float(value) if field=='zoom' else value=='1'
        agents={}
        for uid,raw in db.execute('SELECT id,data FROM agents ORDER BY rowid'):
            a=json.loads(raw)
            a.update(_uid=uid,chats=[],fav=uid in self.favorites,photo=photo_text(self.root,a.get('photo')))
            for field in ('model','projector'):
                if field in a:
                    a[field]=resolve(self.root,a[field])
            agents[uid]=a
        rows={}
        for uid,owner,draft in db.execute('SELECT id,agent,draft FROM chats ORDER BY stamp DESC,rowid DESC'):
            if owner in agents:
                rows[uid]=dict(id=uid,turns=[],draft=draft or '')
                agents[owner]['chats'].append(rows[uid])
        history=[]
        for name,q,a,chat in db.execute('SELECT who,q,a,chat FROM history ORDER BY rowid'):
            if chat in rows:
                rows[chat]['turns'].extend([q or '',a or ''])
            elif not chat:
                history.append([name,q])
        prompts=[[f'{cat} / {title}' if cat else title,body] for cat,title,body in db.execute('SELECT * FROM prompts ORDER BY rowid')]
        self.prompt_count=len(prompts)
        self.web_count=len(history)
        self.lengths={uid:len(row['turns']) for uid,row in rows.items()}
        self.drafts={uid:row['draft'] for uid,row in rows.items()}
        if prefs.get('autoMemo')=='1':
            for uid,row in rows.items():
                row['summary']=prefs.get('memo:'+uid,'')
                row['covered']=int(prefs.get('until:'+uid) or 0)
        return dict(prefs=p,web=web,open=opened,history=history,prompts=prompts,
                    agents=list(agents.values()) or defaults['agents'],fav=sorted(self.favorites-agents.keys()))

    def save(self,d):
        p=d['prefs']
        now=time.time_ns()//1000000
        values={'seed':'1','windowsPrefs':encode({k:v for k,v in p.items() if k not in FIELDS and k not in ('photo','layout')}),
                'tabsJson':encode(d.get('open',[])),'layoutJson':encode([x for x in p.get('layout',[]) if x!='local'])}
        for key,(name,kind) in FIELDS.items():
            if key in p:
                values[name]=str(int(p[key])) if kind is bool else str(p[key] if p[key] is not None else '')
        if p.get('photo'):
            values['photo']=portrait(self.root,base64.b64decode(p['photo'],validate=True))
        for site,cfg in d['web'].items():
            for field in WEB:
                if field in cfg:
                    values[field+':'+site]=str(cfg[field] if field=='zoom' else int(cfg[field]))
        fav=set(d['fav'])
        lengths={}
        drafts={}
        with self.db as db:
            for a in d['agents']:
                uid=a.setdefault('_uid',uuid.uuid4().hex)
                if a.get('fav'):
                    fav.add(uid)
                fields={k:v for k,v in a.items() if k not in ('_uid','chats','fav')}
                for field in ('model','projector'):
                    if field in fields:
                        fields[field]=relative(self.root,fields[field])
                if fields.get('photo'):
                    fields['photo']=portrait(self.root,base64.b64decode(fields['photo'],validate=True))
                raw=encode(fields)
                db.execute('INSERT INTO agents VALUES(?,?) ON CONFLICT(id) DO UPDATE SET data=excluded.data WHERE data<>excluded.data',(uid,raw))
                for i,row in enumerate(a['chats']):
                    cid=str(row['id'])
                    turns=row['turns']
                    start=self.lengths.get(cid,0)
                    if len(turns)%2 or len(turns)<start or cid in lengths:
                        raise ValueError('Conversación incoherente')
                    lengths[cid]=len(turns)
                    draft=row.get('draft','')
                    drafts[cid]=draft
                    if start==len(turns) and self.drafts.get(cid)==draft:
                        continue
                    title=turns[0][:58] if turns else 'Nueva conversación'
                    if cid not in self.lengths:
                        db.execute('INSERT INTO chats VALUES(?,?,?,?,?)',(cid,uid,title,draft,now-i))
                    else:
                        db.execute('UPDATE chats SET draft=? WHERE id=? AND draft IS NOT ?',(draft,cid,draft))
                        if start<len(turns):
                            db.execute("UPDATE chats SET stamp=?,title=CASE WHEN title='Nueva conversación' THEN ? ELSE title END WHERE id=?",(now,title,cid))
                    db.executemany('INSERT INTO history VALUES(?,?,?,?,?)',
                                   ((a['name'],turns[j],turns[j+1],cid,now) for j in range(start,len(turns),2)))
            for cid in self.lengths.keys()-lengths.keys():
                db.execute('DELETE FROM history WHERE chat=?',(cid,))
                db.execute('DELETE FROM chats WHERE id=?',(cid,))
                db.execute('DELETE FROM prefs WHERE name IN (?,?)',('memo:'+cid,'until:'+cid))
            for key in fav|self.favorites:
                values['fav:'+key]='1' if key in fav else '0'
            db.executemany('INSERT INTO prefs VALUES(?,?) ON CONFLICT(name) DO UPDATE SET value=excluded.value WHERE value IS NOT excluded.value',values.items())
            for label,body in d['prompts'][self.prompt_count:]:
                category,_,title=label.rpartition(' / ')
                db.execute('INSERT INTO prompts VALUES(?,?,?)',(category,title,body))
            db.executemany("INSERT INTO history VALUES(?,?,'','',?)",((n,q,now) for n,q in d['history'][self.web_count:]))
        self.favorites=fav
        self.drafts=drafts
        self.lengths=lengths
        self.prompt_count=len(d['prompts'])
        self.web_count=len(d['history'])


def migrate_linux(db,root):
    def photo(path):
        file=Path(path or '')
        if file.is_file() and file.stat().st_size<=4<<20:
            return portrait(root,file.read_bytes())
        return path
    with db:
        for uid,raw in db.execute('SELECT id,data FROM agents').fetchall():
            a=json.loads(raw)
            if a.get('photo'):
                a['photo']=photo(a['photo'])
            for field in ('model','projector'):
                if a.get(field):
                    a[field]=relative(root,a[field])
            db.execute('UPDATE agents SET data=? WHERE id=?',(encode(a),uid))
        old=db.execute("SELECT value FROM prefs WHERE name='photo'").fetchone()
        if old:
            db.execute("UPDATE prefs SET value=? WHERE name='photo'",(photo(old[0]),))


def prepare(data,legacy=None):
    """Ejecutar bajo instance.lock. Publicar la base solo tras validar toda la migración."""
    target=data/'desktop.sqlite'
    source=data/'docai.json'
    if target.exists() or not (source.exists() or legacy):
        return
    backups=data/'backups'
    backups.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=data) as tmp:
        stage=Path(tmp)/'desktop.sqlite'
        with closing(sqlite3.connect(stage)) as db:
            if legacy:
                with closing(sqlite3.connect((legacy/'desktop.sqlite').resolve().as_uri()+'?mode=ro',uri=True)) as old:
                    old.backup(db)
                shutil.copyfile(stage,backups/'linux.sqlite')
                migrate_linux(db,data.parent.resolve())
            db.executescript(SCHEMA)
            if source.exists():
                shutil.copyfile(source,backups/'windows.json')
                doc=json.loads(source.read_text('utf8'))
                if not doc.get('agents'):
                    raise ValueError('Perfil de Windows sin agentes')
                Store(data,db).save(doc)
            if db.execute('PRAGMA quick_check').fetchone()!=('ok',):
                raise ValueError('Error de integridad del perfil')
        os.replace(stage,target)


def open_store(data):
    (data.parent/'Modelos').mkdir(exist_ok=True)
    prepare(data)
    db=sqlite3.connect(data/'desktop.sqlite')
    db.executescript(SCHEMA)
    return Store(data,db)


if __name__=='__main__':
    prepare(Path(sys.argv[1]),Path(sys.argv[2]) if len(sys.argv)>2 else None)
