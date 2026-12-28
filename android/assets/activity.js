(host,key,preview,disable,events=false)=>{
 if(location.origin!=="https://"+host)return null;
 const old=window[key];
 if(disable){old?.stop();return null}
 if(document.querySelector('input[type=password]')||/\/(login|auth|signin|signup)(\/|$)/i.test(location.pathname))return null;
 const selectors={
  "chatgpt.com":'[data-message-author-role=assistant]',
  "claude.ai":'.font-claude-response,[data-testid=assistant-message]',
  "gemini.google.com":'model-response',
  "chat.deepseek.com":'.ds-markdown',
  "chat.mistral.ai":'[data-message-author-role=assistant],[data-testid=assistant-message],.markdown,main article.prose',
  "copilot.cloud.microsoft":'[data-content=ai-message],[data-testid=ai-message]',
  "aistudio.google.com":'ms-chat-turn .model-prompt-container,ms-chat-turn .model-response,ms-cmark-node',
  "chat.z.ai":'.chat-assistant,.markdown-body',
  "www.kimi.com":'.segment-assistant,.markdown',
  "duck.ai":'[data-message-author-role=assistant],.assistant-message'
 };
 if(!selectors[host])return null;
 if(!old){
  const halt='button[data-testid="stop-button"],button[data-testid="stop-generating"],button[aria-label*="stop generating" i],button[aria-label*="stop response" i],button[aria-label^="stop streaming" i],button[aria-label^="detener" i],button[aria-label="Stop" i],button.stop-button,button.stop-icon,button[data-testid=stop-response],button[aria-label^="Stop generating" i],button[aria-label^="Stop model" i],button[aria-label^="Parar" i]';
  let push=events,settle=0;
  const pulse=()=>{if(push)try{window.docaiActivityPulse?.postMessage("change")}catch{}};
  let active=false,base="",last="",changed=0,since=0,error=null,latest="",timer=0;
  const text=()=>{
   const all=document.querySelectorAll(selectors[host]);
   const node=all[all.length-1];
   const value=(node?.textContent||'').trim();
   return [all.length+"|"+value.length+"|"+value.slice(-100),value.slice(0,160)];
  };
  let before=text()[0];
  const check=()=>{
   const now=Date.now();
   const running=Array.from(document.querySelectorAll(halt)).some(b=>!b.disabled&&b.getClientRects().length);
   if(!active&&running){
    active=true;pulse();since=changed=now;base=before;last="";error=document.querySelector('[data-testid=conversation-turn-error],[role=alert]');
   }
   if(!active){before=text()[0];return}
   const [stamp,short]=text();
   if(last!==stamp){last=stamp;changed=now;latest=short}
   const alert=document.querySelector('[data-testid=conversation-turn-error],[role=alert]');
   if(!running&&alert&&alert!==error&&/error|failed|fallo|problema|try again|inténtalo/i.test(alert.textContent)){active=false;result=3}
   else if(!running&&now-changed>=2200&&now-since>=2200&&latest&&last!==base){active=false;result=2}
   else if((!running&&now-changed>45000)||now-since>1800000){active=false;result=3}
   clearTimeout(settle);
   if(!active){before=stamp;pulse()}
   else if(push&&!running){
    const delay=latest&&last!==base?2250:45100;
    settle=setTimeout(check,Math.max(100,changed+delay-now));
   }
  };
  let result=0;
  const observer=new MutationObserver(()=>{
   if(!timer)timer=setTimeout(()=>{timer=0;check()},180);
  });
  observer.observe(document.documentElement,{childList:true,subtree:true,attributes:true,attributeFilter:['aria-label','data-testid']});
  window[key]={stop(){observer.disconnect();clearTimeout(timer);clearTimeout(settle);delete window[key]},read(show,useEvents){
   push=useEvents;
   check();
   const state=active?1:result;
   const reply=[state,show&&state===2?latest:""];
   result=0;return reply
  }};
 }
 return window[key].read(preview,events)
}
