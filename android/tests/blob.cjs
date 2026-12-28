const assert=require("node:assert/strict"), fs=require("node:fs");
global.window=global;
global.location={origin:'https://chatgpt.com'};
global.FileReader=class {
 async readAsDataURL(blob){
  assert(blob.size<=196608);
  this.result="data:;base64,"+Buffer.from(await blob.arrayBuffer()).toString("base64");
  this.onload();
 }
};
const read=eval(fs.readFileSync(__dirname+"/../assets/descarga.js","utf8"));
async function consume(url){
 read(url,"prueba");
 let parts=[];
 for(;;){
  while(prueba.data===null)await new Promise(r=>setTimeout(r,1));
  const part=prueba.data;
  if(part.startsWith("!"))return part;
  if(!part)return Buffer.concat(parts);
  parts.push(Buffer.from(part,"base64"));
  prueba.next();
 }
}
(async()=>{
 for(const original of [123,196608,321123,16777217].map(n=>Buffer.alloc(n,56)).concat(process.argv.slice(2).map(p=>fs.readFileSync(p)))){
  const url=URL.createObjectURL(new Blob([original]));
  assert.deepEqual(await consume(url),original);
  URL.revokeObjectURL(url);
  console.log("Blob simulado",original.length,"bytes íntegros");
 }
 assert.deepEqual(await consume("data:text/plain;base64,SG9sYQ=="),Buffer.from("Hola"));
 assert.equal(await consume("https://other.invalid/demo"),"!origin");
 global.fetch=async (url,options)=>{
  assert.equal(options.credentials,"same-origin");
  if(url.endsWith("login"))return new Response("<html>",{headers:{"content-type":"text/html"}});
  if(url.endsWith("large"))return new Response("a",{headers:{"content-length":268435457}});
  if(url.endsWith("expired"))return new Response("",{status:403});
  return new Response("example");
 };
 for(const [path,result] of [["login",Buffer.from("<html>")],["expired","!403"],["large","!large"],["file",Buffer.from("example")]]){
   assert.deepEqual(await consume(location.origin+"/"+path),result);
 }
 global.fetch=async url=>new Response("abc",{status:206,headers:{"content-length":"3","content-range":url.endsWith("full")?"bytes 0-2/3":"bytes 0-2/4"}});
 assert.deepEqual(await consume(location.origin+"/full"),Buffer.from("abc"));
 assert.equal(await consume(location.origin+"/partial"),"!partial");
 console.log("Sesión, límite y errores simulados OK");
})();
