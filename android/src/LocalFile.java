package es.doca.ia;
import android.content.*;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.WebView;
import java.io.*;
import java.util.UUID;
import org.json.JSONObject;

// Binary and Base64 transfers are both gated by native confirmation.
final class LocalFile {
 boolean manual,binary,pick,publishing,artifact;
 int mode;
 String stage="Inicio";
 final java.util.concurrent.ArrayBlockingQueue<byte[]> packets=new java.util.concurrent.ArrayBlockingQueue<>(1);
 void phase(String next){stage=next;record(next);}
 final Main owner;
 final WebView view;
 final String name,mime,id="docai_"+UUID.randomUUID(),key="window['"+id+"']";
 final String page;
 LocalFile(Main a,WebView v,String file,String type){owner=a;view=v;name=file;mime=type;page=v.getUrl();}
 Transfers.Job job;
 boolean photo;
 FrameFile frame;
 String route="Web",dest,received;
 int status;
 void record(String event){owner.trace.add(page,dest,route,status,received,job.bytes,event);}
 void info(){
  try{
   org.json.JSONArray info=new org.json.JSONArray(evaluate(key+".info"));
   status=info.optInt(0);
   String via=info.optString(1);
   if(via.equals("fetch")||via.equals("XHR")||via.equals("Blob")||via.equals("Web GET"))route=(binary?"ArrayBuffer · ":"Base64 · ")+via;
  }catch(Exception ignored){}
 }
 void start(Main.Tab tab,String url,boolean image,String agent,Runnable finished){
  photo=image;artifact=DirectDownload.artifact(url);
  mode=owner.prefs.getInt("downloadMode",0);

  boolean http=owner.https(url),same=DownloadOrigin.same(page,url);
  dest=http?url:null;received=mime;route=http?"Web GET":url.startsWith("blob:")?"Blob":"Datos";
  android.webkit.CookieManager cookies=http?Profiles.cookies(view):null;
  String ua=agent!=null&&!agent.isEmpty()?agent:view.getSettings().getUserAgentString();
  job=owner.transfers.new Job(name,owner.transfers.repeat(tab,url,name,mime,image),tab);
  new Thread(()->{
   job.worker=Thread.currentThread();
   boolean ok=false;
   try{
    job.check();phase("Solicitud");
    if(frame!=null){
     route=url.startsWith("blob:null/")?"Marco aislado":"Marco externo";phase("Lectura directa del original");
     frame.reading=this;
     try(Chunks stream=new Chunks()){
      binary=true;stream.advance();
      deliver(owner,stream,name,mime,frame.size,manual);
     }finally{frame.reading=null;}
    }else if(http&&(!same||photo||artifact||DirectDownload.release(url))){
     try{owner.authenticated(this,url,ua,cookies,name,mime);}
     catch(IOException failure){
      job.check();
      if(publishing||!photo||job.bytes>0)throw failure;
      webRead(url,true);
     }
    }else{
     try{webRead(url,false);}
     catch(IOException failure){
      job.check();
      if(publishing||job.bytes>0||http&&(mode==1||status>=400||status==206))throw failure;
      if(photo)webRead(url,true);
      else if(http)owner.authenticated(this,url,ua,cookies,name,mime);
      else throw failure;
     }
    }
    try{owner.files.saveDialog.acquire();}
    catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException();}
    try{offer();ok=true;}finally{owner.files.saveDialog.release();}
   }catch(Exception e){
    if(!job.cancelled){
     String detail=e instanceof Problem?e.getMessage():photo?"No se pudo leer la imagen.":"No se pudo guardar. Comprueba la red y el espacio disponible.";
     owner.trace.failure(stage,route,status,job.bytes,detail);
     record(e instanceof Problem?detail:"Error de transferencia o almacenamiento");
     owner.runOnUiThread(()->{
      if(owner.isDestroyed()||owner.isFinishing())return;
      if(photo||!owner.foreground||tab!=owner.current||tab.w!=view||!page.equals(view.getUrl())||!DownloadOrigin.same(tab.s.url,page)){
       owner.toast(detail);return;
      }
      boolean direct=DirectDownload.completeLink(url);
      InkDialog.Builder alert=new InkDialog.Builder(owner).setTitle("Descarga fallida")
       .setMessage(detail+(direct?"\n\nEl navegador usará su propia sesión para descargar el archivo.":""));
      if(direct)alert.setNeutralButton("Descargar con el navegador",(d,i)->owner.downloadBrowser(url));
      else if(url.startsWith("blob:"))alert.setNeutralButton("Recuperar archivo original",(d,i)->owner.recover(tab,view));
      alert
       .setNegativeButton("Cerrar",null).setPositiveButton("Diagnóstico",(d,i)->owner.trace.show(owner)).show();
     });
    }
   }finally{
    if(frame!=null&&frame.reading==this)frame.reading=null;
    if(staged!=null&&!shared){staged.delete();staged.getParentFile().delete();}
    if(ok||job.cancelled)record(ok?"Completada":"Cancelada");
    owner.binaryPipe.release(this);
    job.finish(ok);
    owner.runOnUiThread(()->{
     finished.run();
     if(!owner.isDestroyed()&&tab.w==view&&page.equals(view.getUrl()))view.evaluateJavascript(key+"?.cancel?.();delete "+key,null);
    });
   }
  },"DOC.AI descarga").start();
 }
 void webRead(String url,boolean pixels)throws IOException{
  String js=owner.js("descarga.js");
  if(pixels)js="((readBlob)=>("+owner.js("image-copy.js")+"))("+js+")";
  binary=!pixels&&mode!=2&&BinaryPipe.supported()&&"true".equals(evaluate("typeof window.docaiBytes?.postMessage==='function'"));
  if(!pixels&&mode==1&&!binary)throw new Problem("ArrayBuffer no disponible aquí. Selecciona Automático o Base64.");
  if(binary)owner.binaryPipe.register(this);
  route=binary?"ArrayBuffer":"Base64";phase("Lectura web");
  if(url.startsWith("blob:")&&!DownloadOrigin.same(page,url.substring(5))){
   route=url.startsWith("blob:null/")?"Blob aislado":"Blob externo";dest=url.substring(5);
   throw new Problem("No se localizó el marco creador del archivo. Consulta el diagnóstico.");
  }
  evaluate(js+"("+JSONObject.quote(url)+","+JSONObject.quote(id)+(binary?",null,true":"")+")");
  try(Chunks stream=new Chunks()){
   try{stream.advance();}catch(IOException e){
    info();record(e instanceof Problem?e.getMessage():"Error de lectura");throw e;
   }
   info();phase("Recepción de datos");
   String file=name,type=mime;long expected=-1;
   try{
    org.json.JSONArray meta=new org.json.JSONArray(evaluate(key+".meta"));
    job.total=meta.optLong(3,0);
    if(meta.optLong(4)>0)expected=meta.optLong(4);
    received=meta.optString(1,mime);
    if(!manual&&!photo){
     file=DownloadName.choose(file,meta.optString(0),meta.optString(2));
     if(!meta.optString(1).isEmpty())type=meta.optString(1);
     file=FileIdentity.typed(file,type);
    }
   }catch(Exception ignored){}
   deliver(owner,stream,file,type,expected,manual);
  }
 }
 void message(String text){owner.runOnUiThread(()->owner.toast(text));}
 static class Problem extends IOException {Problem(String msg){super(msg);}}
 String evaluate(String js)throws IOException{
  job.check();
  java.util.concurrent.CompletableFuture<String> result=new java.util.concurrent.CompletableFuture<>();
  owner.runOnUiThread(()->{
   if(job.cancelled||owner.isDestroyed()||view.getParent()==null||page==null||!page.equals(view.getUrl())){
    result.complete(null);return;
   }
   try{view.evaluateJavascript(js,result::complete);}catch(RuntimeException e){result.complete(null);}
  });
  try{
   String x=result.get(15,java.util.concurrent.TimeUnit.SECONDS);
   if(x!=null)return x;
  }catch(Exception ignored){}
  throw new Problem("Descarga interrumpida. Mantén abierta la pestaña.");
 }
 // Only one decoded block is retained on the Android side. MediaStore remains pending until EOF.
 final class Chunks extends InputStream{
  byte[] block;int at,total,sequence;
  boolean request;
  boolean receive()throws IOException{
   job.check();
   if(frame!=null)frame.request(LocalFile.this,sequence);
   else if(request)evaluate("void "+key+"?.next?.()");
   byte[] packet;
   try{packet=packets.poll(mode==1?30:5,java.util.concurrent.TimeUnit.SECONDS);}
   catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException();}
   if(packet==null){
    if(frame!=null)throw new Problem("El marco de origen dejó de responder. Vuelve a solicitar el original.");
    if(mode==1)throw new Problem("Sin respuesta del canal binario. Prueba Automático.");
    binary=false;owner.binaryPipe.release(LocalFile.this);
    evaluate("void "+key+"?.legacy?.()");
    route="Base64";phase("Cambio a Base64");return false;
   }
   if(packet.length==0)throw new Problem("El archivo ya no está disponible en el marco original.");
   int header=frame==null?46:50;
   if(frame!=null){
    int size=java.nio.ByteBuffer.wrap(packet).getInt(46);
    if(size<1||size>33554432||(frame.size!=0&&frame.size!=size)||total+packet.length-header>size)
     throw new Problem("El tamaño del archivo del marco no es válido.");
    frame.size=size;job.total=size;
    if(packet.length==header&&total!=size)throw new Problem("Imagen incompleta en el marco original.");
   }
   if(java.nio.ByteBuffer.wrap(packet).getInt(42)!=sequence++)throw new Problem("Bloque binario fuera de orden.");
   if(packet.length==header){
    if(frame==null&&!"\"\"".equals(evaluate(key+".data")))return false;
    if(total==0)throw new Problem("El archivo está vacío.");
    block=null;return true;
   }
   total+=packet.length-header;
   if(total>268435456)throw new Problem("El archivo supera 256 MiB.");
   block=packet;at=header;request=true;return true;
  }
  void advance()throws IOException{
   if(binary&&receive())return;
   long end=android.os.SystemClock.elapsedRealtime()+90000;
   while(true){
    String raw=evaluate("(()=>{const s="+key+";if(!s)return '!lost';const part=s.data;if(part&&part[0]!=='!')s.next();return part})()");
    if("null".equals(raw)){
     if(android.os.SystemClock.elapsedRealtime()>=end)throw new Problem("El servidor tardó demasiado. Vuelve a solicitar el archivo.");
     android.os.SystemClock.sleep(65);continue;
    }
    String str;
    try{if(raw.length()>270000)throw new IOException();str=new org.json.JSONArray("["+raw+"]").getString(0);}
    catch(Exception e){throw new Problem("Error al leer el archivo de la web.");}
    if(str.equals("!large"))throw new Problem("El archivo generado supera 256 MiB.");
    if(str.equals("!lost"))throw new Problem("La página ha cambiado. Repite la descarga en la pestaña original.");
    if(str.equals("!empty"))throw new Problem("La web entregó un archivo vacío.");
    if(str.equals("!frame"))throw new Problem("El archivo pertenece a otro marco y no se recibió el original.");
    if(str.equals("!expired"))throw new Problem("El enlace temporal ya no está disponible en esta página.");
    if(str.equals("!blobread"))throw new Problem("Se encontró el archivo, pero falló la lectura de sus bytes.");
    if(str.equals("!network"))throw new Problem("No se pudo leer el original. Prueba ⋮ → Recuperar archivo original.");
    if(str.equals("!partial"))throw new Problem("El servidor solo entregó parte del archivo.");
    if(str.equals("!session"))throw new Problem("La web devolvió una página o datos de sesión.");
    if(str.matches("![1-5][0-9][0-9]"))throw new Problem("Error HTTP "+str.substring(1)+" al obtener el original.");
    if(str.startsWith("!"))throw new Problem("No se pudo leer el archivo de la web.");
    if(str.isEmpty()){
     if(total==0)throw new Problem("El archivo está vacío.");
     block=null;return;
    }
    block=Base64.decode(str,Base64.DEFAULT);at=0;total+=block.length;
    if(block.length==0||total>268435456)throw new Problem("Tamaño del archivo no válido.");
    return;
   }
  }
  public int read(byte[] b,int off,int len)throws IOException{
   if(len==0)return 0;
   if(block!=null&&at==block.length)advance();
   if(block==null)return -1;
   int size=Math.min(len,block.length-at);System.arraycopy(block,at,b,off,size);at+=size;return size;
  }
  public int read()throws IOException{byte[] b=new byte[1];return read(b,0,1)<0?-1:b[0]&255;}
 }
 File staged;
 String preparedName,preparedType;
 void deliver(Main owner,InputStream input,String file,String mime,long expected,boolean manual)throws IOException{
  if(expected>0)job.total=expected;
  job.check();
  File dir=MarkdownFile.newDirectory(owner);
  staged=new File(dir,"part.apk");
  long available=dir.getUsableSpace();
  if(expected>0&&available>0&&expected>available)throw new Problem("No hay espacio para preparar el archivo.");
  byte[] head=new byte[16384],buf=new byte[65536];int n=0,r;
  try(OutputStream out=new FileOutputStream(staged)){
   while((r=input.read(buf))!=-1){
    job.check();
    int take=Math.min(head.length-n,r);
    if(take>0){System.arraycopy(buf,0,head,n,take);n+=take;}
    out.write(buf,0,r);job.bytes+=r;
   }
  }
  long length=staged.length();
  if(length==0||expected>0&&expected!=length||frame!=null&&length!=frame.size)
   throw new Problem("El archivo está vacío o incompleto.");
  job.total=length;
  phase("Comprobación de contenido");
  if(artifact){
   try(java.util.zip.ZipFile archive=new java.util.zip.ZipFile(staged)){
    if(archive.size()==0)throw new IOException();
   }catch(IOException invalid){
    throw new Problem("GitHub no entregó el ZIP. Comprueba la sesión y si el artefacto ha caducado.");
   }
   String zipName=DownloadName.clean(file);
   if(!zipName.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"))
    zipName=FileIdentity.rename(zipName,"zip");
   ready(zipName,"application/zip");return;
  }
  try{file=DownloadFormat.suggest(file,mime,head,n,dest!=null&&dest.startsWith("https:")&&frame==null);}
  catch(IOException e){throw new Problem(e.getMessage());}
  String ext=FileIdentity.image(head);
  if((photo||this.mime!=null&&this.mime.matches("(?i)image/(png|jpeg|webp|gif|avif)(;.*)?"))&&ext.isEmpty())throw new Problem("El servidor no entregó una imagen.");
  boolean imageName=file.matches("(?i).*\\.(png|jpe?g|webp|gif|avif)");
  if(!ext.isEmpty()&&(imageName||FileIdentity.generic(file)||mime!=null&&mime.startsWith("image/"))){
   String base=FileIdentity.stem(file);
   if(!manual&&FileIdentity.opaque(file)&&FileIdentity.generic(file))base="Imagen-"+System.currentTimeMillis();
   if(!(ext.equals("jpg")&&file.toLowerCase(java.util.Locale.ROOT).endsWith(".jpeg"))&&(!file.toLowerCase(java.util.Locale.ROOT).endsWith("."+ext)||!base.equals(FileIdentity.stem(file))))
    file=DownloadName.clean(base+"."+ext);
   ready(file,"image/"+(ext.equals("jpg")?"jpeg":ext));return;
  }
  if(imageName||"image/png".equals(mime))throw new Problem("El archivo recibido no es una imagen compatible.");
  boolean wantApk=file.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")||DownloadAction.APK.equals(mime);
  boolean wantWav=file.toLowerCase(java.util.Locale.ROOT).endsWith(".wav");
  boolean zip=head[0]=='P'&&head[1]=='K'&&head[2]==3&&head[3]==4;
  boolean wave=FileIdentity.wave(head);
  if(wave){
   if(manual&&wantApk)throw new Problem("El archivo recibido es un WAV, no un APK.");
   if(!manual&&!wantWav)file=FileIdentity.rename(file,"wav");
   ready(file,"audio/wav");return;
  }
  if(zip&&(wantApk||FileIdentity.generic(file)||file.toLowerCase(java.util.Locale.ROOT).endsWith(".zip"))){
   File tmp=staged;
    phase("Validación de APK o ZIP");
    boolean apk=FileIdentity.apk(tmp);
    if(wantApk&&!apk)throw new Problem("El archivo recibido no es un APK válido.");
    if(apk&&(!manual||wantApk)&&(!file.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")||FileIdentity.opaque(file))){
     if((FileIdentity.opaque(file)&&!file.toLowerCase(java.util.Locale.ROOT).endsWith(".apk"))||file.equals("Aplicación.apk")||file.equalsIgnoreCase("archivo.apk")||file.equalsIgnoreCase("content.apk")){
      try{
       android.content.pm.PackageInfo info=owner.getPackageManager().getPackageArchiveInfo(tmp.getAbsolutePath(),0);
       if(info!=null)file=DownloadName.clean(info.packageName+(info.versionName==null?"":"-"+info.versionName)+".apk");
      }catch(RuntimeException ignored){}
     }
     file=FileIdentity.rename(file,"apk");mime=DownloadAction.APK;
    }else if(!apk&&!manual&&FileIdentity.generic(file)){
     String office=FileIdentity.office(tmp);
     file=DownloadName.clean((FileIdentity.opaque(file)?"Archivo":FileIdentity.stem(file))+"."+(office.isEmpty()?"zip":office));
     mime=office.isEmpty()?"application/zip":"application/octet-stream";
    }
   ready(file,mime);
   return;
  }
  if(wantApk||wantWav)throw new Problem("El contenido no coincide con el tipo de archivo. Revisa el enlace y la sesión.");
  if(!manual&&FileIdentity.generic(file)){
   String detected=FileIdentity.media(head);
   if(!detected.isEmpty())file=DownloadName.clean((FileIdentity.opaque(file)?"Archivo":FileIdentity.stem(file))+"."+detected);
  }
  if(FileIdentity.generic(file)&&mime!=null){
   String kind=mime.split(";",2)[0].trim().toLowerCase(java.util.Locale.ROOT);
   String suffix=android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(kind);
   if(suffix!=null&&suffix.matches("[a-zA-Z0-9]{1,12}")&&!suffix.matches("bin|apk|txt")&&!kind.equals("application/octet-stream"))
    file=DownloadName.clean((FileIdentity.opaque(file)?"Archivo":FileIdentity.stem(file))+"."+suffix);
  }
  ready(file,mime);
 }
 void ready(String file,String type){
  preparedName=DownloadName.clean(file);
  preparedType=type==null||!type.contains("/")?"application/octet-stream":type.split(";",2)[0].trim();
 }
 boolean shared;
 void offer()throws IOException{
  publishing=true;
  String warning="";
  while(true){
   job.check();job.name=preparedName;job.picking=true;
   phase("Confirmación");
   java.util.concurrent.CompletableFuture<Integer> answer=new java.util.concurrent.CompletableFuture<>();
   String error=warning;
   owner.runOnUiThread(()->{
    if(owner.isDestroyed()||owner.isFinishing()||job.cancelled){answer.complete(0);return;}
    if(owner.transfers.visible==job)owner.transfers.hide();
    android.widget.EditText field=owner.edit("Nombre con extensión");
    field.setSingleLine(true);field.setText(preparedName);
    field.setSelection(0,FileIdentity.stem(preparedName).length());
    String type=DownloadName.type(preparedName,preparedType);
    String from=Uri.parse(dest!=null&&dest.startsWith("https:")?dest:page).getHost();
    boolean choose=owner.prefs.getBoolean("pickFile",false);
    android.content.DialogInterface.OnClickListener action=(dialog,button)->{
     String clean=DownloadName.clean(field.getText().toString());
     if(!clean.isEmpty())preparedName=clean;
     boolean picker=(button==DialogInterface.BUTTON_POSITIVE)==choose;
     answer.complete(button==0?3:picker?2:1);
    };
    InkDialog popup=new InkDialog.Builder(owner).setTitle("Guardar archivo")
     .setMessage(error+job.site+" · "+from+" · "+route+"\n"+type+" · "+android.text.format.Formatter.formatShortFileSize(owner,staged.length()))
     .setInput(field).share(action)
     .setNeutralButton(choose?"Guardar en Descargas":"Guardar como…",action)
     .setNegativeButton("Cancelar",(d,i)->answer.complete(0))
     .setPositiveButton(choose?"Guardar como…":"Guardar",action)
     .setOnCancelListener(d->answer.complete(0)).show();
    answer.whenComplete((v,e)->owner.runOnUiThread(popup::dismiss));
   });
   int choice;
   try{choice=answer.get();}
   catch(Exception e){answer.complete(0);throw new InterruptedIOException();}
   finally{job.picking=false;}
   if(choice==0){job.cancelled=true;throw new InterruptedIOException();}
   job.check();job.name=preparedName;
   if(preparedName.toLowerCase(java.util.Locale.ROOT).endsWith(".apk")&&!FileIdentity.apk(staged)){
    warning="Este archivo no es un APK válido. Cambia la extensión.\n\n";continue;
   }
   try{
    if(choice==3){share();return;}
    pick=choice==2;
    try(InputStream in=new FileInputStream(staged)){publish(owner,in,preparedName,preparedType,staged.length());}
    return;
   }catch(IOException|RuntimeException e){
    job.committing=false;job.check();
    if(!staged.isFile())throw new Problem("La copia temporal ya no está disponible.");
    warning=choice==3?"No se pudo compartir. Puedes guardarlo.\n\n":"No se pudo guardar. Prueba otro destino.\n\n";
    record(warning.trim());
   }
  }
 }
 void share()throws IOException{
  File target=new File(staged.getParentFile(),preparedName);
  if(!target.equals(staged)&&!staged.renameTo(target))throw new IOException();
  staged=target;
  Uri uri=new Uri.Builder().scheme("content").authority(owner.getPackageName()+".markdown")
    .appendPath(target.getParentFile().getName()).appendPath(target.getName()).build();
  Intent send=new Intent(Intent.ACTION_SEND).setType(DownloadName.type(preparedName,preparedType))
   .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
  send.setClipData(ClipData.newUri(owner.getContentResolver(),preparedName,uri));
  java.util.concurrent.CompletableFuture<Boolean> opened=new java.util.concurrent.CompletableFuture<>();
  owner.runOnUiThread(()->{
   try{if(job.cancelled||owner.isDestroyed()){opened.complete(false);return;}
    owner.startActivity(Intent.createChooser(send,"Compartir archivo"));shared=true;opened.complete(true);
   }catch(RuntimeException e){opened.complete(false);}
  });
  try{if(!opened.get())throw new IOException();}catch(Exception e){throw new IOException(e);}
 }
 void publish(Main a,InputStream in,String name,String type,long expected)throws IOException{
  job.check();job.name=name;
  String mime=DownloadName.type(name,type);
  // A text/plain hint can cause a document provider to append .txt to code.
  if("text/plain".equals(mime)&&name.contains(".")&&!name.toLowerCase(java.util.Locale.ROOT).endsWith(".txt")&&DownloadName.type(name,null)==null)
   mime="application/octet-stream";
  publishing=true;
  Uri u;
  if(pick){
   phase("Elección de destino");
   job.picking=true;try{u=a.savePicker.choose(a,job,name,mime);}finally{job.picking=false;}
   phase("Escritura en destino");
   try{
    copy(a.getContentResolver(),u,in,expected);
    job.commit();
   }catch(IOException|RuntimeException e){
    try{android.provider.DocumentsContract.deleteDocument(a.getContentResolver(),u);}catch(Exception ignored){}
    if(e instanceof Problem)throw (Problem)e;
    throw new Problem("No se pudo completar la escritura. Prueba con la carpeta Descargas.");
   }
  }else{phase("Escritura en Descargas");u=save(a,in,name,mime,expected);}
  try(android.database.Cursor c=a.getContentResolver().query(u,new String[]{"_display_name"},null,null,null)){
   if(c!=null&&c.moveToFirst()&&!c.isNull(0))name=c.getString(0);
  }catch(Exception ignored){}
  job.name=name;a.finished.saved(u,name,mime);
 }
 void copy(ContentResolver cr,Uri u,InputStream in,long expected)throws IOException{
  try(OutputStream out=cr.openOutputStream(u)){
   if(out==null)throw new IOException();
   byte[] buf=new byte[65536];long written=0;int n;
   while((n=in.read(buf))!=-1){job.check();out.write(buf,0,n);written+=n;job.bytes=Math.max(job.bytes,written);}
   if(written==0||(expected>=0&&expected!=written))throw new Problem("El tamaño recibido no coincide con el esperado.");
  }
 }
 Uri save(Context c,InputStream in,String name,String mime,long expected)throws IOException{
  ContentResolver cr=c.getContentResolver();ContentValues v=new ContentValues();
  v.put("_display_name",name);v.put("mime_type",mime==null||mime.trim().isEmpty()?"application/octet-stream":mime.split(";",2)[0]);v.put("is_pending",1);
  Uri u=cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,v);if(u==null)throw new IOException();
  try{
   copy(cr,u,in,expected);
   job.commit();v.clear();v.put("is_pending",0);if(cr.update(u,v,null,null)!=1)throw new IOException();return u;
  }catch(Exception e){cr.delete(u,null,null);if(e instanceof Problem)throw (Problem)e;throw new IOException(e);}
 }
}
