"""Regression cases for the shared DOC.AI DOM extractor, using synthetic data only."""
import os
from playwright.sync_api import sync_playwright
from pathlib import Path
js=(Path(__file__).resolve().parents[1]/"assets/conversation.js").read_text()
with sync_playwright() as pw:
 b=pw.chromium.launch(executable_path=os.environ.get("CHROMIUM"))
 def timeline(mode):
  p=b.new_page()
  rev='column-reverse' if mode=='pairs' else 'column'
  p.set_content('<main data-app-action-timeline-scroll style="display:flex;flex-direction:'+rev+';height:250px;overflow:auto"><div style="flex:none;height:5000px"><section style="position:sticky;top:0"></section></div></main>')
  p.evaluate("""mode=>{
   const root=document.querySelector('main'), box=document.querySelector('section')
   function show(){
    let i=Math.round((root.scrollTop+(mode==='pairs'?4750:0))/250)*2
    box.innerHTML=mode==='pairs'?'<article data-turn-key="'+i+'"><div data-user-message-bubble>Mensaje '+i+'</div><div data-markdown-text-style="assistant-message">Mensaje '+(i+1)+'</div></article>':
      [i,i+1].map(n=>'<div data-testid="transcript-row" data-index="'+n+'" data-perf-row="'+(n%2?'assistant':'human')+'">Mensaje '+n+'</div>').join('')
   }
   root.onscroll=show;show()
  }""",mode)
  p.evaluate(js,'case1')
  return p
 for mode in ['pairs','claude']:
  p=timeline(mode)
  p.wait_for_function('window.case1.done')
  rows=p.evaluate('case1.rows')
  assert [x['text'] for x in rows]==['Mensaje '+str(i) for i in range(40)],rows
  assert [x['role'] for x in rows]==['user','assistant']*20
  assert p.evaluate("document.querySelector('main').scrollTop")==0
  print(mode,len(rows),'OK')
  p.close()
 p=timeline('pairs')
 p.wait_for_function("document.querySelector('main').scrollTop<0")
 p.evaluate("case1.cancel()")
 p.wait_for_function('case1.done')
 assert p.evaluate("document.querySelector('main').scrollTop")==0
 print("Cancel OK")
 p=b.new_page()
 p.set_content('<main><div data-speaker="user">Q</div><div data-speaker="assistant"><span class="katex"><annotation encoding="application/x-tex">x^2</annotation></span></div></main>')
 p.evaluate(js,'case1')
 p.wait_for_function('case1.done')
 assert p.evaluate('case1.rows[1].text')=='$x^2$'
 print('data-speaker & TeX OK')
 b.close()
