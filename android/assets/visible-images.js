()=>{
 if(location.protocol!=="https:")return [];
 const items=[],seen=new Set();
 for(const img of document.images){
  const u=img.currentSrc||img.src,box=img.getBoundingClientRect();
  if(!u||seen.has(u)||!img.complete||img.naturalWidth<128||img.naturalHeight<128||
     box.width<64||box.height<64||box.bottom<=0||box.top>=innerHeight||
     box.right<=0||box.left>=innerWidth||img.closest('nav,aside,[hidden],[aria-hidden=true]'))continue;
  const parsed=new URL(u,location.href);
  if(parsed.protocol==="blob:"&&parsed.origin!==location.origin)continue;
  if(!['https:','blob:'].includes(parsed.protocol))continue;
  seen.add(u);
  items.push([u,img.naturalWidth,img.naturalHeight,(img.alt||"").slice(0,70),box.top]);
 }
 return items.sort((a,b)=>a[4]-b[4]).slice(0,12);
}
