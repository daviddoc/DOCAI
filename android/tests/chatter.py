"""Run after build with the path of a ChatterUI v1 ZIP. The fixture stays outside the project."""
import tempfile,subprocess,sys,sqlite3,zipfile,json,pathlib
from PIL import Image
root=pathlib.Path(__file__).resolve().parents[1]
with tempfile.TemporaryDirectory() as work, zipfile.ZipFile(sys.argv[1]) as z:
    tmp=pathlib.Path(work)
    assert json.loads(z.read('manifest.json'))['format']=='chatterui-backup'
    source=sqlite3.connect(':memory:')
    source.deserialize(z.read('database.sqlite'))
    source.execute('pragma trusted_schema=off')
    ids=[str(r[0]) for r in source.execute('select image_id from characters where type in ("user","character")') if 'characters/'+str(r[0])+'.png' in z.namelist()]
    subprocess.run(['javac','-d',work,str(root/'src/ChatterArchive.java'),str(root/'tests/ChatterArchiveTest.java')],check=True)
    sql,keys=subprocess.check_output(['java','-ea','-cp',work,'es.doca.ia.ChatterArchiveTest',sys.argv[1],work,*ids],text=True).splitlines()
    db=sqlite3.connect((tmp/'test.sqlite').as_uri()+'?mode=ro',uri=True)
    db.execute('pragma trusted_schema=off')
    assert db.execute('select sql from sqlite_master where type="table" and name="characters"').fetchone()[0].upper().startswith("CREATE TABLE")
    rows=db.execute(sql).fetchall()
    assert rows==source.execute(sql).fetchall()
    assert keys.split(',')==['name','description','persona','scenario','examples','greeting','rules']
    for i in ids:
        path=tmp/(i+'.png')
        assert path.read_bytes()==z.read('characters/'+i+'.png')
        with Image.open(path) as im: im.verify()
    print('Agentes',sum(r[7]=='character' for r in rows),'Perfiles',sum(r[7]=='user' for r in rows),'Fotos íntegras',len(ids))
    db.close()
