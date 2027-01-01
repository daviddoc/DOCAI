(()=>{
 if(location.origin!=="https://github.com")return [];
 const items=new Map();
 for(const a of document.querySelectorAll('a[href*="/artifacts/"]')){
  if(a.origin!==location.origin||a.href.length>8192||items.has(a.href))continue;
  const name=(a.innerText||a.getAttribute("aria-label")||"Artefacto").trim().slice(0,120);
  items.set(a.href,name);
  if(items.size>=100)break;
 }
 return Array.from(items);
})()
