(()=>{
 if(location.origin!=="https://github.com")return [];
 const found=new Map();
 for(const a of document.querySelectorAll('a[href*="/artifacts/"]')){
  if(a.origin!==location.origin||a.username||a.password||a.href.length>8192||
     !/^\/[\w.-]+\/[\w.-]+\/(?:actions\/runs\/\d+|suites\/\d+|actions)\/artifacts\/\d+\/?$/.test(a.pathname))continue;
  const name=(a.innerText||a.getAttribute('aria-label')||'Artefacto').trim().slice(0,120);
  if(!found.has(a.href))found.set(a.href,name);
  if(found.size>=100)break;
 }
 return Array.from(found);
})()
