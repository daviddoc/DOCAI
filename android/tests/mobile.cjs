const {chromium}=require("playwright"),assert=require("node:assert/strict"),fs=require("fs");
const code=fs.readFileSync(__dirname+"/../assets/mobile.js","utf8");
const cases=[
 ["chatgpt.com",'<div id="prompt-textarea" contenteditable="true">Borrador</div>','<div data-message-author-role="assistant"><div class="markdown">M</div></div>'],
 ["gemini.google.com",'<rich-textarea><div class="ql-editor" contenteditable="true">Borrador</div></rich-textarea>','<model-response><div class="markdown">M</div></model-response>'],
 ["claude.ai",'<div class="ProseMirror" contenteditable="true">Borrador</div>','<section class="font-claude-response">M</section>'],
 ["copilot.cloud.microsoft",'<textarea id="userInput">Borrador</textarea>','<section data-testid="ai-message">M</section>'],
 ["notebooklm.google.com",'<chat-panel><textarea>Borrador</textarea></chat-panel>','<chat-message><div class="message-content">M</div></chat-message>'],
 ["chat.deepseek.com",'<textarea id="chat-input">Borrador</textarea>','<div class="ds-markdown">M</div>'],
 ["chat.mistral.ai",'<div class="ProseMirror" contenteditable="true">Borrador</div>','<main><article class="prose">M</article></main>'],
 ["aistudio.google.com",'<ms-autosize-textarea><textarea>Borrador</textarea></ms-autosize-textarea>','<ms-cmark-node>M</ms-cmark-node>']
];
(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM||'/usr/bin/chromium',headless:true,args:['--disable-dev-shm-usage']});
 try{
 const page=await browser.newPage({viewport:{width:393,height:873}});
 let body='';
 await page.route('**/*',r=>r.fulfill({status:200,body,contentType:'text/html'}));
 for(const [host,input,msg] of cases){
  body='<!doctype html><meta charset=utf-8><style>textarea,[contenteditable]{font-size:12px}p{line-height:20px}</style>'+input+msg.replace('>M<','><p>Texto</p><pre>Código</pre><')+'<button>Adjuntar</button>';
  await page.goto('https://'+host+'/chat');
  const apply=(on,h=host)=>page.evaluate('('+code+')('+JSON.stringify(h)+','+on+')');
  const read=()=>page.evaluate(()=>{
   const el=document.querySelector('textarea,[contenteditable]');
   return [getComputedStyle(el).fontSize,el.value||el.textContent,document.querySelectorAll('style[data-docai]').length,getComputedStyle(document.querySelector('p')).lineHeight,document.querySelector('button').offsetHeight>0];
  });
  const original=await read();
  assert.equal(await apply(true,'other.com'),'outside');
  assert.equal(await apply(true),'active');assert.equal(await apply(true),'active');
  let styled=await read();assert.deepEqual(styled.slice(0,3),['16px','Borrador',1]);assert.notEqual(styled[3],original[3]);assert.equal(styled[4],true);
  await page.evaluate(()=>document.body.insertAdjacentHTML('beforeend','<input type=password>'));
  assert.equal((await read())[0],'12px');assert.equal(await apply(true),'original');
  await page.evaluate(()=>document.querySelector('input').remove());
  await apply(true);assert.equal(await apply(false),'original');assert.deepEqual(await read(),original);
  await page.evaluate(()=>history.pushState({},'','/login'));assert.equal(await apply(true),'original');assert.deepEqual(await read(),original);
  console.log(host,'OK');
 }
 }finally{await browser.close();}
})().catch(err=>{console.error(err);process.exitCode=1;});
