// One untimed warmup, then identical independent sessions. No chat data is used.
(function(cores) {
 const base=Math.min(8,Math.ceil(cores/2)), seen={}, runs=[];
 for(const pair of [[base,256],[Math.max(1,base-2),128],[base,128],[base,256],[Math.min(cores,base+2),256],[base,512]]) {
   if(runs.length && seen[pair])continue;
   if(runs.length)seen[pair]=true;
   runs.push({threads:pair[0],batch:pair[1],session:100+runs.length,ctx:1024,limit:12,
     temp:0,jinja:true,reason:2,messages:["Responde en español. "+ "Lee el texto con atención. ".repeat(20),
     "Enumera los números del uno al cien, separados por comas."]});
 }
 return runs;
})
