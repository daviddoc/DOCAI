package es.doca.ia;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

final class SavePicker {
 private final Map<Integer,CompletableFuture<Uri>> pending=new HashMap<>();
 private int counter=4200;
 boolean result(int code,int result,Intent data){
  CompletableFuture<Uri> task=pending.remove(code);
  if(task==null)return false;
  task.complete(result==Activity.RESULT_OK&&data!=null?data.getData():null);
  return true;
 }
 void close(){for(CompletableFuture<Uri> t:pending.values())t.complete(null);pending.clear();}
 Uri choose(Main a,Transfers.Job job,String file,String mime)throws IOException{
  CompletableFuture<Uri> task=new CompletableFuture<>();
  a.runOnUiThread(()->{
   if(a.isDestroyed()||a.isFinishing()||job.cancelled){task.complete(null);return;}
   if(!pending.isEmpty()||!a.foreground){task.completeExceptionally(new IOException());return;}
   if(counter>=30000)counter=4200;
   int code=counter++;
   pending.put(code,task);
   if(a.transfers.visible==job)a.transfers.hide();
   try{
    Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
     .setType(mime==null||!mime.contains("/")?"application/octet-stream":mime.split(";",2)[0])
     .putExtra(Intent.EXTRA_TITLE,file);
    a.startActivityForResult(intent,code);
   }catch(RuntimeException failure){pending.remove(code);task.completeExceptionally(failure);}
  });
  Uri uri;
  try{uri=task.get();}
  catch(InterruptedException e){Thread.currentThread().interrupt();throw new InterruptedIOException();}
  catch(ExecutionException e){throw new LocalFile.Problem("No se pudo abrir el selector. Vuelve a DOC.AI y cierra otros selectores.");}
  if(uri==null){job.cancelled=true;throw new InterruptedIOException();}
  if(!"content".equals(uri.getScheme()))throw new LocalFile.Problem("Destino no compatible.");
  return uri;
 }
}
