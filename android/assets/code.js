(()=>{
 if(window!==window.top||location.protocol!=="https:"||window.__docaiListFiles)return;
 const lang={javascript:"js",typescript:"ts",python:"py",markdown:"md",kotlin:"kt","c++":"cpp","c#":"cs",rust:"rs",bash:"sh",shell:"sh",powershell:"ps1",ruby:"rb",golang:"go",plaintext:"txt",text:"txt",markup:"html",yml:"yaml"};
 const types={html:"text/html",js:"text/javascript",css:"text/css",md:"text/markdown",xml:"application/xml",json:"application/json",svg:"image/svg+xml",csv:"text/csv"};
 function source(pre){
  const node=pre.querySelector("code")||pre, clone=node.cloneNode(true);
  clone.querySelectorAll("button,script,style,.line-numbers-rows,.linenumber,[data-line-number-only]").forEach(n=>n.remove());
  clone.querySelectorAll("br").forEach(n=>n.replaceWith("\n"));
  const lines=Array.from(clone.children);
  const text=lines.length&&lines.every(n=>n.matches(".line,div"))&&!Array.from(clone.childNodes).some(n=>n.nodeType===3&&n.data.length)
   ?lines.map(n=>n.textContent).join("\n"):clone.textContent;
  let tag=node.dataset.language||pre.dataset.language||((node.className+" "+pre.className).match(/(?:lang(?:uage)?-)([\w+#-]+)/i)||[])[1];
  if(!tag){
   const header=pre.previousElementSibling||pre.parentElement?.previousElementSibling||pre.firstElementChild;
   const candidate=header?.innerText?.trim().split(/\s+/)[0]?.toLowerCase();
   if(Object.prototype.hasOwnProperty.call(lang,candidate)||/^(html|css|js|ts|py|json|xml|svg|yaml|java|cpp|sql|lua|csv|php|go|sh|md|jsx|tsx|toml|kt|rs|dart|swift)$/i.test(candidate))tag=candidate;
  }
  tag=String(tag||"txt").toLowerCase();
  let ext=Object.prototype.hasOwnProperty.call(lang,tag)?lang[tag]:/^[a-z0-9]{1,10}$/.test(tag)?tag:"txt";
  if(/^\s*(<!doctype\s+html|<html)\b/i.test(text))ext="html";
  if(/^\s*(<\?xml[^>]+>\s*)?<svg\b/i.test(text))ext="svg";
  const title=ext==="html"&&text.match(/<title\b[^>]*>([^<]{1,240})<\/title>/i)?.[1];
  const base=(title||"Código").replace(/&amp;/g,"&").replace(/[\\/:*?"<>|\x00-\x1f]/g,"-").trim();
  return {text,name:(base||"Código")+"."+ext,type:types[ext]||"text/plain"};
 }
 function file(item){return new File([item.text],item.name,{type:item.type})}
 let rows=[];
 function list(){
  rows=[];const labels=[];
  for(const node of document.querySelectorAll("pre,a[href]")){
   if(rows.length>=200)break;
   if(node.tagName==="PRE"){
    const item=source(node);
    if(!item.text.trim())continue;
    labels.push("Guardar código como archivo · "+item.name+"\n"+item.text.trim().slice(0,68));
    rows.push({node});
   }else if((node.hasAttribute("download")||/\.(apk|zip|pdf|docx?|xlsx?|pptx?|wav|mp3|png|jpe?g|html?|md|txt|csv|json)(?:[?#]|$)/i.test(node.href)||node.href.includes("/releases/download/"))&&/^(https:|blob:|data:)/.test(node.href)){
    labels.push("Descargar · "+(node.download||node.innerText||node.pathname).slice(0,100));
    rows.push({node,href:node.href});
   }
  }
  const snapshot=rows;
  setTimeout(()=>{if(rows===snapshot)rows=[]},300000);
  return labels;
 }
 function select(index){
  const row=rows[index];rows=[];
  if(!row?.node.isConnected)return null;
  if(row.href){if(row.node.href!==row.href)return null;row.node.click();return []}
  const item=source(row.node),url=URL.createObjectURL(file(item));
  window.__docaiPinFile?.(url);
  setTimeout(()=>URL.revokeObjectURL(url),120000);
  return [url,item.name,item.type];
 }
 Object.defineProperties(window,{__docaiListFiles:{value:list},__docaiSelectFile:{value:select}});
 // Only handle explicit download controls with exactly one associated code block.
 window.addEventListener("click",event=>{
  const button=event.target.closest?.("button,[role=button]");
  if(!event.isTrusted||!button||button.closest("a[href]"))return;
  const label=button.getAttribute("aria-label")||button.title||button.innerText||"";
  if(!/^(descargar|download)( (el )?(código|code|archivo|file))?$/i.test(label.trim()))return;
  let box=button;
  for(let i=0;i<5&&box.parentElement;i++){
   box=box.parentElement;
   if(box.matches("body,main,article,[data-message-id],[data-message-author-role]"))return;
   const blocks=box.querySelectorAll("pre");
   if(blocks.length>1)return;
   if(blocks.length===1){
    const pre=blocks[0];
    if(!pre.querySelector("code")||!pre.textContent.trim())return;
    if(!/code|código/i.test(label)&&!box.closest("pre")&&!box.querySelector('button[aria-label*="cop" i],button[title*="cop" i]'))return;
    const item=source(pre),a=document.createElement("a");
    a.href=URL.createObjectURL(file(item));a.download=item.name;
    event.preventDefault();event.stopImmediatePropagation();a.click();
    setTimeout(()=>URL.revokeObjectURL(a.href),10000);return;
   }
  }
 },true);
})()
