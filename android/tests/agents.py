from pathlib import Path
import sqlite3,re
s=(Path(__file__).parents[1]/'src/Ink.java').read_text()
db=sqlite3.connect(':memory:')
db.execute('PRAGMA foreign_keys=ON')
for ddl in re.findall(r'db.execSQL\("(CREATE TABLE [^"]+)"',s):
 db.execute(ddl)
for agent in [1,2]:
 db.execute("INSERT INTO agents(name) VALUES(?)",('Agente '+str(agent),))
 for n in range(2):
  cid=db.execute("INSERT INTO chats(aid,title) VALUES(?,?)",(agent,'Chat '+str(n))).lastrowid
  db.execute('INSERT INTO turns(cid,q,a) VALUES(?,?,?)',(cid,'pregunta '+str(cid),'respuesta '+str(cid)))
  assert db.execute('SELECT q FROM turns WHERE cid=? ORDER BY id DESC LIMIT 32',(cid,)).fetchall()==[('pregunta '+str(cid),)]
db.execute('DELETE FROM agents WHERE id=1')
assert db.execute('SELECT cid FROM turns ORDER BY cid').fetchall()==[(3,),(4,)]
assert db.execute('SELECT aid FROM chats').fetchall()==[(2,),(2,)]
db.execute('DELETE FROM chats WHERE id=3')
assert db.execute('SELECT cid FROM turns').fetchall()==[(4,)]
print("Conversaciones y borrado independiente OK")
for col in re.search(r'for\(String f:new String\[\]\{([^}]+)\}',s).group(1).split(','):
 db.execute("ALTER TABLE agents ADD COLUMN "+col.strip('"'))
for ddl in re.findall(r'db.execSQL\("((?:ALTER TABLE (?:chats|turns)|CREATE INDEX)[^"]+)"',s):
 db.execute(ddl)
db.execute("update agents set mid=1,memory='nota',rules='instrucción' where id=2")
db.execute("update chats set summary='resumen' where id=4")
db.execute("update agents set mid=2 where id=2")
assert db.execute('select mid,memory,rules,summary,q,a from agents join chats on agents.id=aid join turns on chats.id=cid').fetchone()==(2,'nota','instrucción','resumen','pregunta 4','respuesta 4')
print("Migración y conservación al cambiar de motor OK")
for col in re.search(r'for\(String col:new String\[\]\{([^}]+)\}',s).group(1).split(','):
 db.execute("ALTER TABLE agents ADD COLUMN "+col.strip('"'))
db.execute('ALTER TABLE models ADD COLUMN projector INTEGER DEFAULT 0')
db.execute("update agents set description='Descripción',examples='ejemplos',scenario='escenario' where id=2")
cid=db.execute("INSERT INTO chats(aid,title) VALUES(2,'Rama')").lastrowid
db.execute("INSERT INTO turns(cid,q,a,asked,stamp,used,generated,removed,elapsed,thought,engine) SELECT ?,q,a,asked,stamp,used,generated,removed,elapsed,thought,engine FROM turns WHERE cid=? ORDER BY id",(cid,4))
db.execute('delete from chats where id=4')
assert db.execute('select description,scenario,examples,q,a from agents join chats on agents.id=aid join turns on chats.id=cid').fetchone()==('Descripción','escenario','ejemplos','pregunta 4','respuesta 4')
print('Rama independiente y migración 6 OK')
db.execute(re.search(r'db.execSQL\("(ALTER TABLE agents ADD COLUMN favorite[^"]+)"',s).group(1))
assert db.execute('select favorite from agents where id=2').fetchone()==(0,)
db.execute('update agents set favorite=1-favorite where id=2')
assert db.execute('select name from agents where favorite=1').fetchall()==[('Agente 2',)]
db.execute('insert into performance(id,info) select id,"test" from turns')
db.execute('delete from chats where id=? and aid=?',(cid,2))
for tab in ['turns','performance','chats']:
 assert db.execute('select count(*) from '+tab).fetchone()==(0,)
assert db.execute('select favorite,memory from agents where id=2').fetchone()==(1,'nota')
print("Migración 7, favorito y eliminación en cascada OK")
