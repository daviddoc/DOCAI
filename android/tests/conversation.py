from playwright.sync_api import sync_playwright
from pathlib import Path
import os,sqlite3,re
root=Path(__file__).resolve().parents[1]
js=(root/"assets/conversation.js").read_text()
db=sqlite3.connect(":memory:")
db.execute("create table turns(id integer primary key,cid,q,a)")
db.executemany("insert into turns values(?,?,?,?)",[(i,"1" if i%2 else "2",str(i),"**sí**") for i in reversed(range(200))])
query=re.search(r'SELECT q,a FROM turns WHERE cid=\? ORDER BY id"',(root/"src/Local.java").read_text())[0][:-1]
assert list(db.execute(query,("1",)))==[(str(i),"**sí**") for i in range(1,200,2)]
print("100 turnos en orden, sin mezclar chats")
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv("CHROMIUM"))
 p=b.new_page()
 def run(body):
  p.goto("about:blank")
  p.set_content('<main style="height:360px;overflow:auto">'+body+'</main>')
  p.evaluate(js,"exportTest")
  p.wait_for_function("exportTest.done",timeout=30000)
  assert not p.evaluate("exportTest.error")
  return p.evaluate("exportTest.rows||[]")
 rows=run('''<div data-message-author-role=user>¿Países?</div>
 <div data-message-author-role=assistant><p><strong>Capitales</strong></p><table><tr><th>País</th><th>Capital</th></tr><tr><td>España</td><td>Madrid</td></tr></table><pre><code class="language-python">print(1)</code></pre><button>Copiar</button><div hidden>privado</div></div>''')
 assert len(rows)==2 and '**Capitales**' in rows[1]['text'] and '| España | Madrid |' in rows[1]['text'] and 'Copiar' not in rows[1]['text'] and 'privado' not in rows[1]['text'] and 'python' in rows[1]['text'],rows
 for tags in [('<user-query>Hola</user-query>','<model-response>Bien</model-response>'),('<p data-testid="user-message">Hola</p>','<div class="font-claude-response">Bien</div>')]:
  assert [r["role"] for r in run("".join(tags)*30)]==["user","assistant"]*30
 assert run('<p>Texto ajeno al chat</p>')==[]
 long='a'*32767+'🌍'+'b'*69000
 run('<div data-message-author-role=user>'+long+'</div>')
 assert p.evaluate("()=>{let s='';for(;;){let x=exportTest.take(0,s.length);s+=x[1];if(x[2])return s}}")==long
 print("Tabla, código, contenido oculto, repeticiones, Unicode y fragmentos OK")
 rows=run("""<div id="list"></div><script>
 const sc=document.querySelector('main'), list=document.getElementById('list');
 let prepend=true;
 function draw(){list.innerHTML=Array.from({length:prepend?6:20},(_,i)=>'<div style="height:80px" data-message-author-role="user">'+i+'</div>').join('')}
 draw();sc.scrollTop=80;
 sc.onscroll=()=>{if(!sc.scrollTop&&prepend){prepend=false;draw()}}
 </script>""")
 assert len(rows)==20 and p.evaluate("document.querySelector('main').scrollTop")==80,len(rows)
 print("Carga diferida y posición OK")
 rows=run("""<div style="height:3000px;position:relative" id="feed"></div><script>
 const sc=document.querySelector("main"), feed=document.getElementById("feed");
 function draw(){const start=Math.floor(sc.scrollTop/100);feed.innerHTML=Array.from({length:Math.min(6,30-start)},(_,k)=>'<div style="position:absolute;top:'+((start+k)*100)+'px" data-message-author-role="user" data-message-id="msg'+(start+k)+'">'+(start+k)+'</div>').join('')}
 draw();sc.onscroll=draw;
 </script>""")
 assert [x['text'] for x in rows]==list(map(str,range(30))),rows
 assert p.evaluate("exportTest.partial")
 print("30 mensajes virtualizados, sin duplicados y con aviso OK")
 b.close()
