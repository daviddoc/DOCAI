(key)=>{
 const state=window[key]={count:0,done:false,partial:false};
 const page=location.href, wait=ms=>new Promise(resolve=>setTimeout(resolve,ms));
 // Each pair describes user and assistant roots. Match the structure, not the domain,
 // so mirrored pages and offline fixtures can use the same adapters.
 const adapters={
  chatgpt:['[data-user-message-bubble]','[data-markdown-text-style="assistant-message"]'],
  claude:['[data-testid="user-message"],[data-perf-row="human"]','[data-testid="assistant-message"],[data-perf-row="assistant"],.font-claude-response,.font-claude-message[data-is-streaming]'],
  gemini:['user-query,.user-query','model-response,.model-response-text'],
  notebook:['chat-message.user-message,.user-message-container,.user-query-container','chat-message.bot-message,.bot-message-container,.response-content-markdown,.model-message'],
  studio:['ms-chat-turn.user,ms-chat-turn.user-turn,ms-user-message','ms-chat-turn.model,ms-chat-turn.model-turn,ms-model-response'],
  other:['.user-message,[data-content="user-message"],[data-testid="userMessage"],.chat-user-message','.assistant-message,[data-content="ai-message"],[data-testid="ai-message"],[data-testid="aiMessage"],.ds-markdown,.chat-assistant-message']
 };
 const roles=['data-message-author-role','data-speaker','data-role','data-author','data-message-role'];
 const pick=(i,values)=>Object.values(adapters).map(a=>a[i]).concat(roles.flatMap(a=>values.map(v=>'['+a+'="'+v+'"]'))).join(',');
 const user=pick(0,['user','human']),bot=pick(1,['assistant','bot','model','ai']);
 const fallback='chat-message,ms-chat-turn,.ds-message,[data-testid="transcript-row"]';
 const skip='button,svg,style,script,nav,textarea,input,form,[hidden],[aria-hidden=true],[role=toolbar],[contenteditable=true],.sr-only,[data-testid*="thinking"],.thinking-block';
 const ticks=String.fromCharCode(96);
 function markdown(n){
  if(n.nodeType===3)return n.nodeValue;
  if(n.nodeType!==1||n.matches(skip)||getComputedStyle(n).display==='none')return '';
  const tag=n.tagName, children=()=>Array.from(n.childNodes,markdown).join('');
  if(n.matches('.katex,math,[data-math]')){
   const tex=n.querySelector('annotation[encoding="application/x-tex"]')?.textContent||n.getAttribute('data-math');
   const d=n.closest('.katex-display,math[display=block]')?'$$':'$';
   if(tex)return d+tex+d;
  }
  if(tag==='PRE'){
   const code=n.querySelector('code')||n,text=code.innerText;
   const fence=ticks.repeat(Math.max(3,...(text.match(/\x60+/g)||[]).map(t=>t.length+1)));
   const lang=(code.className||'').match(/language-([\w+.-]+)/)?.[1]||'';
   return '\n\n'+fence+lang+'\n'+text.replace(/\n$/,'')+'\n'+fence+'\n\n';
  }
  if(tag==='TABLE')return '\n\n'+Array.from(n.rows,(row,i)=>'| '+Array.from(row.cells,x=>markdown(x).trim().replace(/\|/g,'\\|').replace(/\n+/g,'<br>')).join(' | ')+' |'+(i?'':'\n|'+' --- |'.repeat(row.cells.length))).join('\n')+'\n\n';
  if(tag==='BR')return '\n';
  if(tag==='IMG')return n.alt?'['+n.alt+']':'[Imagen]';
  if(tag==='HR')return '\n\n---\n\n';
  const c=children();
  if(tag==='A'&&n.hasAttribute('download'))return c||'[Adjunto]';
  if(tag==='A'&&/^https?:/.test(n.href))return '['+c+']('+n.href.replace(/\)/g,'%29')+')';
  if(tag==='CODE')return ticks+c+ticks;
  if(tag==='STRONG'||tag==='B')return '**'+c+'**';
  if(tag==='EM'||tag==='I')return '*'+c+'*';
  if(tag==='DEL'||tag==='S')return '~~'+c+'~~';
  if(/^H[1-6]$/.test(tag))return '\n'+'#'.repeat(Number(tag[1]))+' '+c+'\n\n';
  if(tag==='BLOCKQUOTE')return '\n'+c.trim().replace(/^/gm,'> ')+'\n\n';
  if(tag==='LI')return (n.parentElement.tagName==='OL'?(n.parentElement.start+Array.from(n.parentElement.children).indexOf(n))+'. ':'- ')+c.trim()+'\n';
  return c+(['P','DIV','UL','OL','SECTION'].includes(tag)?'\n\n':'');
 }
 // Keep URLs in the source tab. Only send the selected file bytes to the offline preview.
 const sources=[],byURL=new Map();
 function resources(content){
  const found=new Set();
  for(const node of content.querySelectorAll('img,a[download],a[href^="blob:"]')){
   if(node.closest(skip)||node.closest('pre,code'))continue;
   const picture=node.tagName==='IMG';
   if(picture&&node.naturalWidth&&node.naturalWidth<=40&&node.naturalHeight<=40)continue;
   const url=picture?node.currentSrc||node.src:node.href;
   if(!picture&&!node.hasAttribute('href'))continue;
   if(!/^(https:|blob:|data:image\/(png|jpeg|webp|gif);base64,)/i.test(url))continue;
   if(!byURL.has(url)){
    if(sources.length>=512)continue;
    byURL.set(url,sources.length);sources.push({url,picture});
   }
   found.add(byURL.get(url));
  }
  return [...found];
 }
 let transfer,active,controller;
 async function prepare(i){
  if(i===-1){
   const u=new URL(page);
   transfer=JSON.stringify({title:state.title,url:u.origin+u.pathname,partial:state.partial,reason:state.reason,rows:state.rows.map(({role,text,media})=>({role,text,media}))});
   return;
  }
  const {picture,url}=sources[i];
  controller=new AbortController();
  const timer=setTimeout(()=>controller.abort(),9000);
  try{
   const response=await fetch(url,{signal:controller.signal,credentials:'same-origin',referrerPolicy:'no-referrer'});
   const mime=(response.headers.get('content-type')||'').split(';')[0].trim().toLowerCase();
   const limit=5*1024*1024;
   if(!response.ok||!response.body||Number(response.headers.get('content-length'))>limit||
      !(picture?/^image\/(png|jpeg|gif|webp)$/:/^(image\/(png|jpeg|gif|webp)|application\/(pdf|zip|json)|text\/(plain|csv|markdown)|audio\/(mpeg|wav))$/).test(mime))throw Error();
   const reader=response.body.getReader(),pieces=[];
   let size=0;
   for(;;){
    const {value,done}=await reader.read();if(done)break;
    size+=value.length;
    if(size>limit){controller.abort();throw Error();}
    pieces.push(value);
   }
   if(!size)throw Error();
   const uri=await new Promise((ok,fail)=>{
    const f=new FileReader();f.onload=()=>ok(f.result);f.onerror=fail;
    f.readAsDataURL(new Blob(pieces,{type:mime}));
   });
   transfer=uri;
  }finally{clearTimeout(timer);}
 }
 state.pull=(i,offset)=>{
  if(location.href!==page||!state.done||state.error||state.stopped)return null;
  if(active!==i){
   active=i;transfer=undefined;
   prepare(i).catch(()=>{transfer=''});
  }
  if(transfer===undefined)return false;
  let end=Math.min(offset+49152,transfer.length);
  if(end<transfer.length&&/[\uD800-\uDBFF]/.test(transfer[end-1]))end--;
  const part=[transfer.slice(offset,end),end===transfer.length];
  if(part[1]){transfer=undefined;active=undefined}
  return part;
 };
 const selector=[user,bot,fallback].join(',');
 const excluded='nav,aside,[role=dialog],[hidden],[aria-hidden=true],form,pre,code,[contenteditable=true]';
 const visible=n=>n.getClientRects().length&&!n.closest(excluded);
 const deadline=Date.now()+240000;
 state.phase='Esperando la conversación';
 state.cancel=()=>{state.stopped=true};
 // Resolve the actual timeline only after the SPA has mounted its messages.
 (async()=>{
 const initial=Date.now();
 while(Date.now()-initial<15000){
  if(state.stopped||location.href!==page)throw Error('navigation');
  if(document.readyState!=='loading'&&Array.from(document.querySelectorAll(selector)).some(visible))break;
  await wait(160);
 }
 if(state.stopped||location.href!==page)throw Error('navigation');
 const scope=Array.from(document.querySelectorAll('main,[role=main]')).find(m=>Array.from(m.querySelectorAll(selector)).some(visible))||document.body;
 function nodes(){
  return Array.from(scope.querySelectorAll(selector)).filter(n=>visible(n)&&!n.parentElement.closest(selector));
 }
 const first=nodes()[0]||scope.querySelector('[data-app-action-timeline-scroll],[data-turn-key]')||scope;
 let scroller=first;
 while(scroller&&!(scroller.clientHeight&&/auto|scroll|overlay/.test(getComputedStyle(scroller).overflowY)&&
       (scroller.scrollHeight>scroller.clientHeight+1||scroller.hasAttribute('data-app-action-timeline-scroll'))))scroller=scroller.parentElement;
 scroller=scroller||document.scrollingElement;
 const reverse=getComputedStyle(scroller).flexDirection==='column-reverse';
 const extent=()=>Math.max(0,scroller.scrollHeight-scroller.clientHeight);
 const start=()=>reverse?-extent():0,end=()=>reverse?0:extent();
 const old=scroller.scrollTop,atEnd=Math.abs(end()-old)<4,behavior=scroller.style.scrollBehavior;
 const all=[],ids=new Map(),indices=new Set(),cache=new WeakMap();
 let virtual=false,previous=[],changed=Date.now(),interrupted=false;
 let dirty=true;
 const observer=new MutationObserver(()=>{dirty=true;changed=Date.now()});
 const restore=()=>{
  observer.disconnect();
  if(location.href===page&&scroller.isConnected)scroller.scrollTop=atEnd?end():old;
  scroller.style.scrollBehavior=behavior;
 };
 state.cancel=()=>{controller?.abort();if(!state.done&&!state.stopped){state.stopped=true;restore()}};
 function check(){
  if(state.stopped||location.href!==page||!scroller.isConnected)throw Error('navigation');
 }
 function busy(){
  return Array.from(scope.querySelectorAll('[aria-busy=true],[role=progressbar],[data-loading=true],[data-testid*=loading],[data-is-streaming=true]')).some(visible);
 }
 let timedOut=false;
 async function settle(min,limit){
  const begin=Date.now();
  do{
   await wait(35);check();
   if(Date.now()-begin>=min&&Date.now()-changed>=90&&!busy())break;
  }while(Date.now()-begin<limit&&Date.now()<deadline);
 }
 function read(n){
  const row=n.closest('[data-testid="transcript-row"][data-index]');
  const index=row?Number(row.dataset.index):NaN;
  if(Number.isInteger(index))indices.add(index);
  const role=n.matches(user)||n.querySelector(user)?'user':n.matches(bot)||n.querySelector(bot)?'assistant':n.matches('.ds-message')?'user':'unknown';
  const turn=n.closest('[data-turn-key],[data-turn-id]');
  const raw=n.closest('[data-message-id]')?.dataset.messageId||n.querySelector('[data-message-id]')?.dataset.messageId;
  const identity=raw?'msg'+raw:row?'row'+index:turn?'turn'+(turn.dataset.turnKey||turn.dataset.turnId):'';
  const id=identity?role+':'+identity:'';
  const prev=cache.get(n),signature=n.textContent;
  if(prev&&prev.signature===signature&&prev.item.id===id&&prev.item.role===role)return prev.item;
  const content=role==='user'?(n.querySelector('.query-text,[data-user-message-copy],[data-testid="user-message"]')||n):n;
  const text=(role==='user'?content.innerText:markdown(content)).trim();
  const media=resources(content);
  const item={role,text:text||(media.length?"[Adjunto]":""),id,media};
  cache.set(n,{signature,item});return item;
 }
 const same=(a,b)=>a.id&&b.id?a.id===b.id:a.role===b.role&&a.text===b.text;
 function capture(force=false){
  if(!force&&!dirty&&all.length)return;
  dirty=false;
  const roots=nodes().map(n=>({n,y:n.getBoundingClientRect().top})).sort((a,b)=>a.y-b.y);
  const batch=[];
  for(const {n} of roots){
   const item=read(n);
   if(!item.text)continue;
   const last=batch[batch.length-1];
   if(last&&item.id&&item.id===last.id&&item.text!==last.text)
    batch[batch.length-1]={...item,media:[...new Set([...last.media,...item.media])],text:last.text+'\n\n'+item.text};
   else batch.push(item);
  }
  if(!batch.length){if(all.length)interrupted=true;return;}
  // A late prepend can arrive even after the first downward step. Realign
  // on the old start rather than appending older messages after newer ones.
  if(all.length && !same(batch[0],all[0])){
   const pos=batch.findIndex(v=>same(v,all[0]));
   if(pos>0 && (all[0].id || (all.length>1&&batch[pos+1]&&same(batch[pos+1],all[1]))) &&
      !batch.slice(0,pos).some(v=>v.id&&ids.has(v.id))){
    all.unshift(...batch.slice(0,pos));
    ids.clear();all.forEach((v,i)=>{if(v.id)ids.set(v.id,i)});
    if(batch.length>=all.length&&all.every((v,i)=>same(v,batch[i]))){
     all.length=0;ids.clear();
    }
   }
  }
  if(previous.length&&!same(previous[0],batch[0]))virtual=true;
  previous=batch;
  let overlap=Math.min(all.length,batch.length);
  while(overlap&&!batch.slice(0,overlap).every((v,i)=>same(all[all.length-overlap+i],v)))overlap--;
  if(all.length&&!overlap&&!batch.some(v=>v.id&&ids.has(v.id)))interrupted=true;
  for(let i=0;i<batch.length;i++){
   const v=batch[i];
   const pos=v.id&&ids.has(v.id)?ids.get(v.id):i<overlap?all.length-overlap+i:-1;
   if(pos>=0){all[pos]=v;continue;}
   if(v.id)ids.set(v.id,all.length);
   all.push(v);
  }
  state.count=all.length;
 }
 (async()=>{
  try{
   observer.observe(scope,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['data-message-id','data-index','data-turn-key','aria-hidden','hidden','class']});
   scroller.style.scrollBehavior='auto';
   state.phase='Buscando el inicio';
   // Approach the oldest boundary gradually so pagination sentinels fire.
   let stalls=0,quietSince=0,last='',round=0,peakWait=0,required=0;
   while(Date.now()<deadline){
    check();
    const y=scroller.scrollTop;
    if(y-start()>3){
     quietSince=0;
     scroller.scrollTop=Math.max(start(),y-Math.max(1,scroller.clientHeight*.86));
     await settle(95,2000);
     if(Math.abs(y-scroller.scrollTop)<1){if(++stalls>=4){interrupted=true;break;}}
     else stalls=0;
     state.phase='Buscando el inicio';
     state.count=nodes().length;
     continue;
    }
    scroller.scrollTop=start();
    const list=nodes(),first=list[0],now=Date.now();
    const fingerprint=[extent(),list.length,first?.closest('[data-turn-key]')?.dataset.turnKey,first?.dataset.messageId,first?.textContent.slice(0,200),list[list.length-1]?.textContent.length].join('|');
    const pending=busy()||!list.length||document.readyState==='loading';
    if(last!==fingerprint||pending||!quietSince){
     if(last&&last!==fingerprint&&quietSince){
      peakWait=Math.max(peakWait,now-quietSince);
      round++;
     }
     last=fingerprint;quietSince=now;
    }
    state.count=list.length;
    required=Math.min(20000,Math.max(extent()>0||list.length>2||round?8500:4200,peakWait*1.6));
    const remaining=Math.ceil((required-(now-quietSince))/1000);
    state.phase=pending?'Cargando historial':'Comprobando inicio · '+Math.max(0,remaining)+' s';
    if(!pending&&now-quietSince>=required)break;
    if(!list.length&&now-initial>20000)break;
    await wait(200);
   }
   timedOut=Date.now()>=deadline;
   check();capture();
   state.phase='Recuperando mensajes';
   let bottom=0;
   while(bottom<2&&Date.now()<deadline){
    const y=scroller.scrollTop,near=end()-y<3;
    if(!near)scroller.scrollTop=Math.min(end(),y+Math.max(1,scroller.clientHeight*.54));
    await settle(near?700:145,near?5000:2500);
    if(busy()){
     state.phase='Esperando mensajes pendientes';
     const since=Date.now();
     while(busy()&&Date.now()<deadline&&Date.now()-since<15000){await wait(200);check();}
     if(busy()){interrupted=true;break;}
     state.phase='Recuperando mensajes';
    }
    capture();
    bottom=end()-scroller.scrollTop<3?bottom+1:0;
    if(!bottom&&Math.abs(scroller.scrollTop-y)<1&&!near){interrupted=true;break;}
   }
   timedOut=timedOut||Date.now()>=deadline;
   capture(true);
   const order=[...indices].sort((a,b)=>a-b);
   const gap=order.some((v,i)=>i?v!==order[i-1]+1:v>1);
   state.partial=!!(timedOut||interrupted||bottom<2||gap||virtual||all.some(v=>v.role==='unknown')||
    all[0]?.role!=='user'||all[all.length-1]?.role!=='assistant'||scope.querySelector('[data-testid="stop-button"],[aria-busy=true],[data-is-streaming=true]'));
   state.reason=timedOut?'Se agotó el tiempo de carga.':gap?'Hay saltos en la numeración de la web.':bottom<2?'No se alcanzó el final.':interrupted?'Se detectaron tramos sin continuidad.':virtual?'La web oculta mensajes al desplazarse.':state.partial?'Revisa el primer y el último mensaje.':'';
   state.rows=all;state.title=document.title.slice(0,130);
   state.take=(idx,offset)=>{
    const row=all[idx];
    if(!row)return null;
    let end=Math.min(row.text.length,offset+32768);
    if(end<row.text.length&&/[\uD800-\uDBFF]/.test(row.text[end-1]))end--;
    return [row.role,row.text.slice(offset,end),end===row.text.length];
   };
  }catch(e){state.error=true;}
  finally{if(!state.stopped)restore();state.done=true;}
 })();
 })().catch(()=>{state.error=true;state.done=true});
}
