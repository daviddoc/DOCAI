"""Perfiles sintéticos. Se ejercita el mismo esquema que usa Qt en Linux."""
from pathlib import Path
import base64
import json
import sqlite3
import sys
import tempfile
import unittest

sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'desktop'))
from portable import open_store, prepare, session_id, SCHEMA, resolve


class Portable(unittest.TestCase):
    def setUp(self):
        tmp=tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root=Path(tmp.name)/'Carpeta portátil'
        self.data=self.root/'Datos'
        self.data.mkdir(parents=True)
        self.pic=base64.b64encode(b'retrato').decode()
        self.doc=dict(agents=[dict(name='Álex',rules='En español',memory='Azul',fav=True,
                                    photo=self.pic,model=str(self.root/'Modelos/prueba.gguf'),
                                    chats=[dict(id=123,turns=['hola','sí'],draft='borrador')])],
                      prefs=dict(theme='Breeze Dark',tabs=11,threads=3,restore=True,lastChat=123,
                                 layout=['local','Gemini'],autoUpdates=False,photo=self.pic),
                      open=['Gemini'],fav=['Gemini'],web={'Gemini':dict(zoom=1.25,compatible=True)},
                      history=[['Gemini','pregunta']],prompts=[['Clase / Idea','prompt']])
        self.source=self.data/'docai.json'
        self.source.write_text(json.dumps(self.doc))

    def test_move(self):
        prepare(self.data)
        self.assertEqual(self.source.read_bytes(),(self.data/'backups/windows.json').read_bytes())
        dest=self.root.rename(self.root.parent/'Otro disco')
        store=open_store(dest/'Datos')
        db=store.db
        self.addCleanup(db.close)
        prefs=dict(db.execute('SELECT * FROM prefs'))
        self.assertEqual((prefs['max'],prefs['compatible:Gemini'],prefs['autoUpdates']),('11','1','0'))
        self.assertNotIn('threads',prefs)
        with db:
            db.execute("INSERT INTO prefs VALUES('threads','8')")
            db.execute("UPDATE prefs SET value='1.5' WHERE name='zoom:Gemini'")
            db.execute("UPDATE chats SET title='Personalizado' WHERE id='123'")
            db.execute("INSERT INTO history VALUES('Álex','segunda','respuesta','123',54)")
        d=store.load({})
        a=d['agents'][0]
        self.assertEqual(d['web']['Gemini']['zoom'],1.5)
        self.assertEqual(d['prefs']['layout'],['local','Gemini'])
        self.assertEqual(d['prefs']['threads'],3)
        self.assertEqual((a['photo'],a['memory'],a['fav']),(self.pic,'Azul',True))
        self.assertEqual(a['model'],str(dest/'Modelos/prueba.gguf'))
        row=a['chats'][0]
        self.assertEqual(row['draft'],'borrador')
        self.assertEqual(row['turns'],['hola','sí','segunda','respuesta'])
        row['turns']+=['tercera','fin']
        d['fav'].clear()
        store.save(d)
        store.save(d)
        self.assertEqual(db.execute('SELECT count(*) FROM history').fetchone()[0],4)
        self.assertEqual(db.execute('SELECT count(*) FROM prompts').fetchone()[0],1)
        self.assertEqual(db.execute('SELECT title FROM chats').fetchone()[0],'Personalizado')
        self.assertEqual(dict(db.execute('SELECT * FROM prefs'))['threads'],'8')
        self.assertEqual(store.load({})['fav'],[])
        a['chats'].clear()
        store.save(d)
        self.assertEqual(db.execute('SELECT count(*) FROM history').fetchone()[0],1)

    def test_both(self):
        old=self.root.parent/'Linux'
        old.mkdir()
        db=sqlite3.connect(old/'desktop.sqlite')
        db.executescript(SCHEMA)
        with db:
            db.execute('INSERT INTO agents VALUES(?,?)',('igor',json.dumps(dict(name='Igor'))))
            db.execute("INSERT INTO chats VALUES('abc','igor','Título','mensaje',42)")
            db.execute("INSERT INTO history VALUES('Igor','a','b','abc',45)")
        db.close()
        prepare(self.data,old)
        prepare(self.data,old)
        store=open_store(self.data)
        self.addCleanup(store.db.close)
        d=store.load({})
        self.assertEqual([a['name'] for a in d['agents']],['Igor','Álex'])
        self.assertEqual(d['agents'][0]['chats'][0]['turns'],['a','b'])
        self.assertTrue((self.data/'backups/linux.sqlite').exists())
        self.assertEqual(session_id('123'),123)
        self.assertGreater(session_id('abc'),0)
        self.assertEqual(resolve(self.root,'@docai/Modelos/../../otra'),'')
        store.save(d)

    def test_invalid(self):
        self.source.write_text('{')
        with self.assertRaises(ValueError):
            prepare(self.data)
        self.assertFalse((self.data/'desktop.sqlite').exists())
        self.assertEqual(self.source.read_text(),'{')

    def test_atomic(self):
        store=open_store(self.data)
        self.addCleanup(store.db.close)
        d=store.load({})
        d['agents'][0]['name']='Otro'
        d['agents'][0]['chats'][0]['turns'].append('incompleto')
        with self.assertRaises(ValueError):
            store.save(d)
        self.assertEqual(store.load({})['agents'][0]['name'],'Álex')
