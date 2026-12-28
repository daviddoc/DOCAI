package es.doca.ia;

import android.app.DownloadManager;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.security.MessageDigest;
import org.json.*;

final class Hub {
 final Local a;
 final SharedPreferences p;
 final Handler timer=new Handler(Looper.getMainLooper());
 final DownloadManager dm;
 final Runnable poll=this::check;
 TextView progress;
 static volatile boolean verifying;
 int request;
 Hub(Local a){
  this.a=a;p=a.getSharedPreferences("gguf-download",0);dm=a.getSystemService(DownloadManager.class);
 }
 boolean pending(){return p.contains("job");}
 void pause(){timer.removeCallbacks(poll);}
 void resume(){pause();if(pending())timer.post(poll);}
 void page(){
  ++request;a.page("hub","Hugging Face",a::models);
  if(pending()){
   progress=a.label(p.getString("name","")+" · Procesando…",16,true);a.content.addView(progress);
   a.note("Android gestiona la descarga. Vuelve a Agentes locales para que DOC.AI compruebe el archivo y lo añada a la biblioteca.");
   a.primary("Cancelar descarga",()->{
    if(verifying){a.toast("Verificación en curso");return;}
    dm.remove(p.getLong("job",-1));p.edit().clear().apply();pause();page();
   });resume();return;
  }
  EditText q=a.edit("Modelo o autor/repositorio");a.content.addView(q);
  a.primary("Buscar GGUF",()->{
   String s=a.val(q).replaceFirst("^https://huggingface[.]co/","").replaceFirst("/$","");
   if(s.matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+"))files(s);
   else if(s.length()>=2)search(s);else a.toast("Escribe al menos dos caracteres");
  });
  a.note("Solo repositorios públicos. Descarga un GGUF de texto completo, con licencia y autor de confianza. Los modelos grandes pueden superar la RAM disponible.");
  a.heading(a.content,"Accesos rápidos");
  for(String id:new String[]{"unsloth/gemma-4-E2B-it-GGUF","unsloth/gemma-3-1b-it-GGUF","unsloth/Qwen3-0.6B-GGUF","unsloth/Qwen3-1.7B-GGUF","unsloth/Qwen3-4B-GGUF"})
   a.item(0xe0e0,id,"Ver cuantizaciones",()->files(id),0,null,null);
 }
 static String json(String path)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL("https://huggingface.co/api/models"+path).openConnection();
  c.setConnectTimeout(15000);c.setReadTimeout(30000);c.setRequestProperty("User-Agent","DOC.AI/0.6 Android");
  try{
   if(c.getResponseCode()!=200)throw new IOException("Hugging Face · HTTP "+c.getResponseCode());
   try(InputStream in=c.getInputStream();ByteArrayOutputStream data=new ByteArrayOutputStream()){
    byte[] buf=new byte[32768];for(int n;(n=in.read(buf))!=-1;){if(data.size()+n>8388608)throw new IOException("Repositorio demasiado grande");data.write(buf,0,n);}
    return data.toString("UTF-8");
   }
  }finally{c.disconnect();}
 }
 void search(String search){fetch(null,"?search="+Uri.encode(search)+"&filter=gguf&sort=downloads&direction=-1&limit=35");}
 void files(String repo){if(repo.matches("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+")&&!repo.contains(".."))fetch(repo,"/"+repo+"?blobs=true");}
 void fetch(String repo,String path){
  int token=++request;
  a.page("hub",repo==null?"Resultados":repo,this::page);a.note("Consultando Hugging Face…");
  new Thread(()->{
   try{
    String data=json(path);JSONArray entries;String hash;
    if(repo==null){entries=new JSONArray(data);hash="";}
    else{JSONObject obj=new JSONObject(data);entries=obj.getJSONArray("siblings");hash=obj.getString("sha");if(!hash.matches("[a-f0-9]{40}"))throw new IOException("Revisión no válida");}
    timer.post(()->{
     if(token!=request||!a.screen.equals("hub")||a.isDestroyed())return;
     a.content.removeAllViews();
     if(repo!=null)a.note("Para 8 GB, empieza por E2B Q4_K_M si está disponible. El tamaño en disco no incluye la memoria de trabajo.");
     int shown=0;
     for(int i=0;i<entries.length()&&shown<150;i++){
      JSONObject x=entries.optJSONObject(i);if(x==null)continue;
      if(repo==null){String id=x.optString("id");if(id.isEmpty()||x.optBoolean("private"))continue;
       a.item(0xe0e0,id,x.optLong("downloads")+" descargas",()->files(id),0,null,null);shown++;continue;}
      String name=x.optString("rfilename"),lower=name.toLowerCase(Locale.ROOT);
      long size=x.optLong("size",0);JSONObject lfs=x.optJSONObject("lfs");String digest=lfs==null?"":lfs.optString("sha256","");
      if(!lower.endsWith(".gguf")||lower.contains("mtp-")||lower.matches(".*-\\d{5}-of-\\d{5}.*")||name.contains("..")||size<=0)continue;
      String url="https://huggingface.co/"+repo+"/resolve/"+hash+"/"+Uri.encode(name,"/");
      a.item(0xe2c4,name,(Local.accessory(name)?"Complemento · ":"")+mb(size),()->a.ask("Descargar GGUF",repo+"\n"+name+"\n"+mb(size)+" · Puede consumir datos móviles.",()->begin(url,name,size,digest)),0,null,null);shown++;
     }
     if(shown==0)a.note("No hay resultados compatibles. Prueba otro repositorio.");
    });
   }catch(Exception e){timer.post(()->{if(token==request&&a.screen.equals("hub")){a.content.removeAllViews();a.note("No se pudo consultar el catálogo. "+e.getMessage());}});}
  },"HF-catalog").start();
 }
 String mb(long size){return String.format(Locale.getDefault(),"%.1f MiB",size/1048576d);}
 void begin(String url,String name,long size,String digest){
  if(pending())return;
  try{
   File dir=a.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
   if(dir==null||size+134217728L>dir.getUsableSpace()){a.toast("Espacio insuficiente para el archivo");return;}
   String unique=UUID.randomUUID()+".gguf";
   DownloadManager.Request r=new DownloadManager.Request(Uri.parse(url)).setTitle(name).setDescription("DOC.AI · Hugging Face").setDestinationInExternalFilesDir(a,Environment.DIRECTORY_DOWNLOADS,unique).setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
   long job=dm.enqueue(r);
   p.edit().putString("name",name).putString("path",new File(dir,unique).getAbsolutePath()).putLong("size",size).putLong("job",job).putString("digest",digest).apply();
   page();
  }catch(Exception e){a.toast("Android no pudo iniciar la descarga");}
 }
 void check(){
  pause();if(!pending()||a.isDestroyed())return;
  long job=p.getLong("job",-1);String name=p.getString("name","");
  try(Cursor c=dm.query(new DownloadManager.Query().setFilterById(job))){
   if(c==null||!c.moveToFirst()){finish("Descarga retirada por Android");return;}
   int state=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
   long bytes=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
   if(state==DownloadManager.STATUS_FAILED){int err=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));dm.remove(job);finish("Error de descarga · "+err);return;}
   if(state==DownloadManager.STATUS_SUCCESSFUL){
    if(progress!=null)progress.setText("Verificando "+name+"…");
    if(!verifying){verifying=true;new Thread(()->verify(name,job),"GGUF-check").start();}
   }else if(progress!=null)progress.setText(name+"\n"+mb(bytes)+" / "+mb(p.getLong("size",0))+(state==DownloadManager.STATUS_PAUSED?" · En pausa":""));
   timer.postDelayed(poll,1500);
  }catch(Exception e){a.toast("No se pudo consultar el gestor de descargas");}
 }
 void verify(String name,long job){
  File f=new File(p.getString("path",""));String digest=p.getString("digest","");
  try{
   if(f.length()!=p.getLong("size",-1))throw new IOException();
   try(DataInputStream in=new DataInputStream(new BufferedInputStream(new FileInputStream(f)))){
    if(in.readInt()!=0x47475546)throw new IOException();int v=in.readInt();if(v!=0x03000000&&v!=0x02000000)throw new IOException();
   }
   if(!digest.isEmpty()){
    MessageDigest md=MessageDigest.getInstance("SHA-256");
    try(InputStream in=new FileInputStream(f)){byte[] b=new byte[1048576];for(int k;(k=in.read(b))!=-1;)md.update(b,0,k);}
    StringBuilder hex=new StringBuilder();for(byte b:md.digest())hex.append(String.format(Locale.ROOT,"%02x",b&255));
    if(!digest.equalsIgnoreCase(hex.toString()))throw new IOException();
   }
  }catch(Exception e){timer.post(()->{verifying=false;dm.remove(job);finish("Archivo incompleto o no válido");});return;}
  timer.post(()->{
   verifying=false;if(job!=p.getLong("job",-1))return;
   for(Ink.Row m:a.rows("SELECT source FROM models"))if(f.getAbsolutePath().equals(m.s("source"))){finish("Modelo disponible");return;}
   long id=a.add("models","name",name,"source",f.getAbsolutePath(),"size",f.length());
   if(!Local.accessory(name))a.db.execSQL("UPDATE agents SET mid=? WHERE mid=0",new Object[]{id});finish("Modelo verificado y añadido");
  });
 }
 void finish(String msg){
  pause();p.edit().clear().apply();a.toast(msg);
  if(!a.isDestroyed()&&(a.screen.equals("models")||a.screen.equals("hub")))a.models();
 }
}
