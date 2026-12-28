(host,text,phase)=>{
 if(/(^|\/)(auth|signin|sign-in|login|signup|password|checkout|billing)(\/|$)/i.test(location.pathname)||location.origin!=='https://'+host||document.querySelector('input[type=password]'))return 'wait';
 const sites={
 'chatgpt.com':['#prompt-textarea','button[data-testid="send-button"],button#composer-submit-button'],
 'claude.ai':['div.ProseMirror[contenteditable=true]','button[aria-label*="Send"],button[aria-label*="Enviar"],button[data-testid="send-button"]'],
 'gemini.google.com':['rich-textarea [contenteditable=true]','button.send-button,button[aria-label*="Send message"],button[aria-label*="Enviar mensaje"]'],
 'chat.deepseek.com':['textarea#chat-input,textarea','button[aria-label*="Send"],button[aria-label*="Enviar"]'],
 'chat.mistral.ai':['[contenteditable=true].ProseMirror,textarea','button[aria-label*="Send"],button[aria-label*="Enviar"]'],
 'chat.z.ai':['#chat-input,#prompt-textarea','button#send-message-button,button[aria-label*="Send"]'],
 'www.kimi.com':['.chat-input-editor[contenteditable=true]','.send-button'],
 'duck.ai':['textarea','button[type=submit]']
 };
 if(phase===0){
  sites['copilot.cloud.microsoft']=['textarea#userInput,textarea[data-testid="composer-input"],textarea#user-input,main textarea'];
  sites['notebooklm.google.com']=['chat-panel textarea,textarea.query-box-input,.query-box textarea'];
  sites['aistudio.google.com']=['ms-autosize-textarea textarea,ms-prompt-input textarea'];
 }
 if(!Object.hasOwn(sites,host))return 'manual';
 const [field,button]=sites[host],el=document.querySelector(field);
 if(!el||!el.getClientRects().length||el.disabled||el.readOnly)return 'wait';
 const value=()=>String(el.value??el.innerText).trim();
 if(phase===0){
  if(value())return 'draft';
  el.focus();
  if(el.tagName==='TEXTAREA')Object.getOwnPropertyDescriptor(HTMLTextAreaElement.prototype,'value').set.call(el,text);
  else if(el.isContentEditable){if(!document.execCommand('insertText',false,text))el.textContent=text;}
  else return 'manual';
  el.dispatchEvent(new Event('input',{bubbles:true}));return 'filled';
 }
 if(value()!==text.trim())return 'manual';
 const go=document.querySelector(button);
 if(!go||go.disabled||go.getAttribute('aria-disabled')==='true'||!go.getClientRects().length)return 'wait';
 go.click();return 'clicked';
}
