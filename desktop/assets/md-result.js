(()=>{const s=window.DOC_KEY;
 if(!s||s.error)return null;
 if(!s.done)return "wait"+(s.phase||"Cargando")+" · "+s.count;
 return [s.partial,(s.rows||[]).map(r=>"## "+({user:"Usuario",assistant:"Asistente"}[r.role]||"Mensaje")+"\n\n"+r.text).join("\n\n")];
})()
