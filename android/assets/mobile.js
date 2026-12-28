(host,on)=>{
 const profiles={
 'chatgpt.com':['[data-message-author-role] .markdown','#prompt-textarea','button[data-testid="send-button"],#composer-submit-button,button[data-testid="composer-plus-btn"]'],
 'gemini.google.com':['model-response .markdown,model-response .response-content,user-query .query-text','rich-textarea .ql-editor,rich-textarea [contenteditable=true]','button.send-button,button.upload-file-button'],
 'claude.ai':['.font-claude-response,[data-testid="user-message"]','div.ProseMirror[contenteditable=true]','button[data-testid="send-button"],button[aria-label="Send message"],button[aria-label="Enviar mensaje"]'],
 'copilot.cloud.microsoft':['[data-testid="ai-message"],[data-testid="user-message"],[data-content="ai-message"]','#userInput,textarea[data-testid="composer-input"],textarea#user-input,main textarea','button[data-testid="send-button"],button[data-testid="plus-button"]'],
 'notebooklm.google.com':['chat-message .message-content,chat-message .paragraph,.source-viewer-content','chat-panel textarea,textarea.query-box-input,.query-box textarea','button.submit-button,button.add-source-button,chat-panel button[mat-icon-button]'],
 'chat.deepseek.com':['.ds-markdown,.ds-message .ds-markdown-paragraph','textarea#chat-input,textarea.ds-scroll-area,main textarea','.ds-input-area button,.ds-input-area [role="button"]'],
 'chat.mistral.ai':['[data-message-author-role] .prose,[data-testid="assistant-message"],main .prose','[contenteditable=true].ProseMirror,main textarea','button[data-testid="send-button"],form button[type="submit"]'],
 'aistudio.google.com':['ms-chat-turn .model-response-text,ms-cmark-node,ms-prompt-chunk .text-chunk','ms-autosize-textarea textarea,ms-prompt-input textarea','button.run-button,ms-run-button button,ms-prompt-input button[mat-icon-button]']
 };
 if(location.origin!=='https://'+host||!Object.prototype.hasOwnProperty.call(profiles,host)||window.top!==window)return 'outside';
 const old=document.querySelector('style[data-docai="mobile-v1"]');
 if(!on||/(^|\/)(login|auth|oauth|signin|sign-in|signup|accounts?|password|verify|checkout|payment|billing)(\/|$)/i.test(location.pathname)||document.querySelector('input[type=password],input[autocomplete="one-time-code"]')){
  if(old)old.remove();return 'original';
 }
 if(old)return 'active';
 if(!document.head)return 'wait';
 const guard='html:not(:has(input[type=password],input[autocomplete="one-time-code"],[aria-modal="true"],dialog[open]))';
 const [msg,input,button]=profiles[host].map(s=>guard+' :is('+s+')');
 const style=document.createElement('style');style.setAttribute('data-docai','mobile-v1');
 style.textContent=`@media (max-width:1024px), (pointer:coarse){
 ${msg}{line-height:1.55!important;overflow-wrap:anywhere;min-inline-size:0}
 ${msg} :is(p,li){line-height:1.55!important;overflow-wrap:anywhere}
 ${msg} p{margin-block:0.55em!important}
 ${msg} pre{max-inline-size:100%;overflow-x:auto;overflow-wrap:normal;overscroll-behavior-x:contain}
 ${msg} img{max-inline-size:100%;object-fit:contain}
 ${input}{font-size:max(16px,1rem)!important;line-height:1.4!important;scroll-margin-block:14px}
 ${button}{min-height:40px;min-width:40px;touch-action:manipulation}
 }`;
 document.head.appendChild(style);if(!style.sheet){style.remove();return 'blocked';}
 return 'active';
}
