package es.doca.ia;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import org.json.*;

final class Ollama {
 static final String PREFIX="Ollama · ";
 volatile HttpURLConnection connection;
 volatile boolean stopped;
 int used,generated;
 long first,last;
 String content="",reasoning="";
 static boolean valid(String base){
  try{
   URI uri=new URI(base);
   return uri.getHost()!=null&&uri.getUserInfo()==null&&uri.getRawQuery()==null&&uri.getRawFragment()==null&&
    uri.getPath().isEmpty()&&("https".equals(uri.getScheme())||("http".equals(uri.getScheme())&&"127.0.0.1".equals(uri.getHost())));
  }catch(Exception e){return false;}
 }
 void cancel(){
  stopped=true;HttpURLConnection c=connection;
  if(c!=null)new Thread(c::disconnect,"Stop-Ollama").start();
 }
 int chat(String base,String model,String[] turns,int ctx,int max,int temp,int mode,BiConsumer<String,String> callback)throws Exception{
  if(!valid(base)||!model.startsWith(PREFIX))throw new IOException();
  JSONArray messages=new JSONArray();
  for(int i=0;i<turns.length;i++)messages.put(new JSONObject().put("role",i==0?"system":i%2==1?"user":"assistant").put("content",turns[i]));
  JSONObject opts=new JSONObject().put("num_ctx",ctx).put("num_predict",max).put("temperature",temp/100.0);
  JSONObject req=new JSONObject().put("model",model.substring(PREFIX.length())).put("messages",messages).put("stream",true).put("options",opts);
  if(mode!=0)req.put("think",mode==1);
  byte[] body=req.toString().getBytes(StandardCharsets.UTF_8);
  HttpURLConnection c=(HttpURLConnection)new URL(base+"/api/chat").openConnection();connection=c;
  try{
   if(stopped)return -9;
   c.setConnectTimeout(15000);c.setReadTimeout(180000);c.setRequestMethod("POST");c.setDoOutput(true);c.setInstanceFollowRedirects(false);
   c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(body.length);
   try(OutputStream out=c.getOutputStream()){out.write(body);}
   if(c.getResponseCode()!=200)return -10;
   long updated=0;boolean done=false;
   StringBuilder a=new StringBuilder(),t=new StringBuilder();
   try(BufferedReader br=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
    for(String line;!stopped&&(line=br.readLine())!=null;){
     if(line.trim().isEmpty())continue;
     JSONObject x=new JSONObject(line);if(x.has("error"))return -10;
     JSONObject msg=x.optJSONObject("message");if(msg!=null){a.append(msg.optString("content",""));t.append(msg.optString("thinking",""));}
     if(a.length()+t.length()>500000)return -10;
     if(a.length()+t.length()>0){
      last=System.nanoTime();if(first==0)first=last;
      if(last-updated>160000000L){updated=last;callback.accept(a.toString(),t.toString());}
     }
     if(x.optBoolean("done")){used=x.optInt("prompt_eval_count",0);generated=x.optInt("eval_count",0);done=true;break;}
    }
   }finally{content=a.toString();reasoning=t.toString();}
   return stopped?-9:done?generated:-10;
  }finally{connection=null;c.disconnect();}
 }
}
