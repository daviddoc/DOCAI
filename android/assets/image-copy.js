(url,key)=>{
 const state=window[key]={data:null};
 if(location.protocol!=="https:"){state.data="!origin";return}
 const img=Array.from(document.images).find(i=>(i.currentSrc||i.src)===url&&i.complete&&i.naturalWidth&&i.getClientRects().length);
 if(!img||img.naturalWidth*img.naturalHeight>12000000){state.data="!read";return}
 const canvas=document.createElement("canvas");
 try{
  canvas.width=img.naturalWidth;canvas.height=img.naturalHeight;
  canvas.getContext("2d").drawImage(img,0,0);
  canvas.toBlob(b=>{
   canvas.width=canvas.height=0;
   if(!b){state.data="!read";return}
   readBlob(url,key,b);
  },"image/png");
 }catch(e){canvas.width=canvas.height=0;state.data="!read"}
}
