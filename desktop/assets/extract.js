()=>{
 const selected=String(window.getSelection()).trim();
 const last=selector=>Array.from(document.querySelectorAll(selector)).filter(n=>n.getClientRects().length).pop();
 const q=last('[data-message-author-role=user],user-query .query-text,[data-testid=user-message]');
 const a=last('[data-message-author-role=assistant] .markdown,model-response .markdown,.font-claude-response,.ds-markdown,.assistant-message,[data-message-author-role=assistant]');
 function md(n){
  if(n.nodeType===3)return n.nodeValue;
  const tag=n.tagName;
  if(['BUTTON','SVG','STYLE','SCRIPT','NAV'].includes(tag))return '';
  const c=()=>Array.from(n.childNodes).map(md).join('');
  if(tag==='PRE')return '\n~~~\n'+(n.querySelector('code')||n).innerText+'\n~~~\n';
  if(tag==='A')return /^https?:/.test(n.href)?'['+c()+']('+n.href+')':c();
  if(/^H[1-6]$/.test(tag))return '\n'+'#'.repeat(Number(tag[1]))+' '+c()+'\n\n';
  if(tag==='LI')return '- '+c().trim()+'\n';
  if(tag==='BR')return '\n';
  if(tag==='STRONG'||tag==='B')return '**'+c()+'**';
  if(tag==='EM')return '*'+c()+'*';
  if(tag==='CODE')return String.fromCharCode(96)+c()+String.fromCharCode(96);
  if(tag==='TABLE')return '\n'+Array.from(n.rows).map((row,i)=>'| '+Array.from(row.cells).map(x=>x.innerText.replaceAll('|','\\|')).join(' | ')+' |'+(i?'':'\n|'+' --- |'.repeat(row.cells.length))).join('\n')+'\n';
  return c()+(['P','DIV','UL','OL'].includes(tag)?'\n\n':'');
 }
 return [selected,(q?.innerText||'').trim(),a?md(a).replace(/\n{3,}/g,'\n\n').trim():''];
}
