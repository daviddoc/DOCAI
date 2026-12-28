(()=>{
 if(location.protocol!=="https:"||document.readyState!=="complete")return false;
 if(document.querySelector('input[type=password],input[type=file]:not(:empty),[aria-busy=true],progress:not([value]),button[data-testid*=stop],button[aria-label^="stop" i],button[aria-label^="detener" i],button[aria-label^="parar" i],button.stop-button'))return false;
 for(const el of document.querySelectorAll('textarea,input:not([type=hidden]),[contenteditable=true],[contenteditable=plaintext-only],[role=textbox]')){
  if(el.files?.length)return false;
  if(['radio','checkbox','button','reset','submit','color','range'].includes(el.type))continue;
  if(String(el.value||el.textContent||'').trim())return false;
 }
 for(const media of document.querySelectorAll('audio,video'))if(!media.paused)return false;
 return !document.fullscreenElement;
})()
