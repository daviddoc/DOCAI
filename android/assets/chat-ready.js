install=>{
 if(location.origin!=="https://chatgpt.com"||window!==top||window.__docaiListFiles)return;
 const ready=()=>location.pathname==="/library"||document.querySelector('#prompt-textarea,[data-message-author-role],[data-testid="composer-text-input"]');
 if(document.querySelector('#challenge-form,#challenge-running,#cf-challenge-running')||location.pathname.startsWith('/cdn-cgi/'))return;
 if(ready()){install();return}
 const observer=new MutationObserver(()=>{
  if(!ready())return;
  observer.disconnect();clearTimeout(timeout);install();
 });
 const timeout=setTimeout(()=>observer.disconnect(),15000);
 observer.observe(document.documentElement,{childList:true,subtree:true});
}
