from playwright.sync_api import sync_playwright
from pathlib import Path
import os,sys
js=(Path(__file__).resolve().parents[1]/"assets/conversation.js").read_text()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.getenv('CHROMIUM'))
 pages=[]
 for delay in [300,3200]:
  p=b.new_page()
  p.set_content('<main style="height:300px;overflow:auto;overflow-anchor:none"></main>')
  p.evaluate("""delay=>{
   const sc=document.querySelector('main');
   function append(start,end){sc.insertAdjacentHTML('afterbegin',Array.from({length:end-start},(_,i)=>'<div style="height:60px" data-message-id="'+(i+start)+'" data-message-author-role="'+(i%2?'assistant':'user')+'">'+(i+start)+'</div>').join(''))}
   append(6,16);sc.scrollTop=300;
   sc.onscroll=()=>{if(sc.scrollTop<2){sc.onscroll=null;setTimeout(()=>append(0,6),delay)}}
  }""",delay)
  p.evaluate(js,'ex');pages.append(p)
 for p in pages:
  p.wait_for_function('ex.done',timeout=45000)
  print(p.evaluate('ex.rows.map(x=>x.text)'),flush=True)
 if pages:
  for p in pages:assert p.evaluate('ex.rows.map(x=>x.text)')==list(map(str,range(16)))
 p=b.new_page()
 p.set_content('<main style="height:300px;overflow:auto;overflow-anchor:none"></main>')
 p.evaluate("""()=>{
 const root=document.querySelector('main');
 const add=(start,end)=>root.insertAdjacentHTML('afterbegin',Array.from({length:end-start},(_,i)=>'<div style="height:48px" data-message-id="'+(i+start)+'" data-message-author-role="'+(i%2?'assistant':'user')+'">'+(i+start)+'</div>').join(''));
 setTimeout(()=>{add(12,22);root.scrollTop=180;
 root.onscroll=()=>{if(root.scrollTop<2){
 root.onscroll=null;setTimeout(()=>add(6,12),3500);setTimeout(()=>add(0,6),10300);
 }}},1600);
 }""")
 p.evaluate(js,'ex')
 p.wait_for_function('ex.done',timeout=45000)
 assert p.evaluate('ex.rows.map(x=>x.text)')==list(map(str,range(22)))
 print('Delayed mount and two delayed chunks OK')
 b.close()
