const {chromium}=require('playwright'),fs=require('fs'),assert=require('node:assert/strict');
const script=fs.readFileSync(__dirname+'/../assets/activity.js','utf8');
const cases={
 "chatgpt.com":'<section data-message-author-role="assistant"></section>',
 "claude.ai":'<article class="font-claude-response"></article>',
 "gemini.google.com":'<model-response></model-response>',
 "chat.deepseek.com":'<div class="ds-markdown"></div>',
 "chat.mistral.ai":'<div class="markdown"></div>',
 "copilot.cloud.microsoft":'<div data-testid="ai-message"></div>',
 "aistudio.google.com":'<ms-chat-turn><div class="model-response"></div></ms-chat-turn>',
 "www.kimi.com":'<div class="segment-assistant"></div>',
 "duck.ai":'<div class="assistant-message"></div>',
 "chat.z.ai":'<div class="chat-assistant"></div>'
};
(async()=>{
 const browser=await chromium.launch({executablePath:'/usr/bin/chromium',headless:true});
 try {
 const p=await browser.newPage();
 await p.route('**/*',r=>r.fulfill({contentType:'text/html',body:'<main></main>'}));
 for(const [host,response] of Object.entries(cases)){
  await p.goto('https://'+host+'/c/example');
  const results=await p.evaluate(({host,response,script})=>{
   const read=eval(script), tick=(show=false)=>read(host,"docai_test",show,false);
   let now=100;Date.now=()=>now;
   const main=document.querySelector("main");main.innerHTML=response;main.firstChild.lastChild?main.firstChild.lastChild.textContent="Historia":main.firstChild.textContent="Historia";
   const start=()=>main.insertAdjacentHTML('beforeend','<button data-testid="stop-button">Stop</button>');
   const stop=()=>main.querySelector('button').remove();
   const add=()=>{main.insertAdjacentHTML('beforeend',response);return main.lastElementChild.lastElementChild||main.lastElementChild};
   let rows=[tick(),read("unknown","x",false,false)];
   start();rows.push(tick());const out=add();out.textContent='respuesta';rows.push(tick());stop();now+=1200;rows.push(tick());
   out.textContent='respuesta final';now+=1300;rows.push(tick());now+=2300;rows.push(tick());rows.push(tick());
   start();tick();add().textContent="Vista previa";tick();stop();now+=3000;rows.push(tick(true));
   start();tick();stop();main.insertAdjacentHTML('beforeend','<div role="alert">Error</div>');rows.push(tick());
   main.insertAdjacentHTML('beforeend','<input type=password>');rows.push(tick());
   read(host,"docai_test",false,true);rows.push(typeof window.docai_test);
   return rows;
  },{host,response,script});
  assert.deepEqual(results,[[0,""],null,[1,""],[1,""],[1,""],[1,""],[2,""],[0,""],[2,"Vista previa"],[3,""],null,'undefined']);
  console.log(host,'OK');
 }
 }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
