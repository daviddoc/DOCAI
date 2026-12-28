(function(){
 if(document.readyState!=='complete'||location.protocol!=='https:')return false;
 if(document.querySelector('input[type=password],[aria-busy=true],progress:not([value]),[data-testid*=stop],button[aria-label*="stop" i],button[aria-label*="detener" i],button[aria-label*="cancelar" i]'))return false;
 for(const el of document.querySelectorAll('textarea,input:not([type=hidden]),[contenteditable=true],[role=textbox]')){
   if(el.files&&el.files.length)return false;
   if(['checkbox','radio','range','button','submit','reset','color'].includes(el.type))continue;
   if(String(el.value||el.innerText||'').trim())return false;
 }
 for(const m of document.querySelectorAll('audio,video'))if(!m.paused)return false;
 return true;
})()
